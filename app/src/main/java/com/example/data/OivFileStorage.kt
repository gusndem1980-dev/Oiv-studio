package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class ImportedContentFile(
    val displayName: String,
    val localPath: String,
    val sizeBytes: Long
)

class OivFileStorage(private val context: Context) {

    private val projectsRoot: File
        get() = File(context.filesDir, "oiv_projects").apply { mkdirs() }

    val exportsRoot: File
        get() = File(context.filesDir, "exports").apply { mkdirs() }

    fun projectDir(projectId: Long): File =
        File(projectsRoot, "project_$projectId").apply { mkdirs() }

    fun projectContentDir(projectId: Long): File =
        File(projectDir(projectId), "content").apply { mkdirs() }

    fun fileExists(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        val f = File(path)
        return f.exists() && f.isFile
    }

    fun fileSize(path: String?): Long {
        if (path.isNullOrBlank()) return 0L
        val f = File(path)
        return if (f.exists() && f.isFile) f.length() else 0L
    }

    suspend fun importContentFile(projectId: Long, uri: Uri): ImportedContentFile? =
        withContext(Dispatchers.IO) {
            runCatching {
                val displayName = resolveDisplayName(uri) ?: "mod_file_${System.currentTimeMillis()}.bin"
                val safeName = sanitizeStoredName(displayName)
                val destDir = projectContentDir(projectId)
                var destFile = File(destDir, safeName)
                if (destFile.exists()) {
                    val base = safeName.substringBeforeLast('.', safeName)
                    val ext = safeName.substringAfterLast('.', "")
                    val suffix = System.currentTimeMillis() % 10000
                    destFile = File(destDir, if (ext.isNotEmpty()) "${base}_$suffix.$ext" else "${base}_$suffix")
                }

                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output, bufferSize = 64 * 1024)
                    }
                } ?: return@withContext null

                ImportedContentFile(
                    displayName = displayName,
                    localPath = destFile.absolutePath,
                    sizeBytes = destFile.length()
                )
            }.getOrNull()
        }

    suspend fun importAndScaleIcon(projectId: Long, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val rawBitmap = context.contentResolver.openInputStream(uri)?.use { input ->
                    BitmapFactory.decodeStream(input)
                } ?: return@withContext null

                val targetSize = 128
                val scaled = Bitmap.createScaledBitmap(
                    centerCropSquare(rawBitmap),
                    targetSize,
                    targetSize,
                    true
                )
                val iconFile = File(projectDir(projectId), "icon.png")
                FileOutputStream(iconFile).use { out ->
                    scaled.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                if (scaled !== rawBitmap) scaled.recycle()
                rawBitmap.recycle()
                iconFile.absolutePath
            }.getOrNull()
        }

    fun deleteFileQuietly(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val f = File(path)
            if (f.exists()) f.delete()
        }
    }

    fun deleteProjectFiles(projectId: Long) {
        runCatching {
            val dir = File(projectsRoot, "project_$projectId")
            if (dir.exists()) dir.deleteRecursively()
        }
    }

    fun duplicateProjectAssets(sourceProjectId: Long, targetProjectId: Long, iconPath: String?): String? {
        if (iconPath.isNullOrBlank()) return null
        val src = File(iconPath)
        if (!src.exists()) return null
        val dst = File(projectDir(targetProjectId), "icon.png")
        return runCatching {
            src.copyTo(dst, overwrite = true)
            dst.absolutePath
        }.getOrNull()
    }

    fun copyLocalContentFileForDuplicate(targetProjectId: Long, sourceLocalPath: String?): String? {
        if (sourceLocalPath.isNullOrBlank()) return null
        val src = File(sourceLocalPath)
        if (!src.exists()) return null
        val dst = File(projectContentDir(targetProjectId), src.name)
        return runCatching {
            src.copyTo(dst, overwrite = true)
            dst.absolutePath
        }.getOrNull()
    }

    suspend fun copyFileToUri(localPath: String, destUri: Uri): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val src = File(localPath)
                if (!src.exists()) return@withContext false
                context.contentResolver.openOutputStream(destUri)?.use { out ->
                    src.inputStream().use { input ->
                        input.copyTo(out, bufferSize = 64 * 1024)
                    }
                } ?: return@withContext false
                true
            }.getOrDefault(false)
        }

    suspend fun writeTextToUri(text: String, destUri: Uri): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openOutputStream(destUri)?.use { out ->
                    out.write(text.toByteArray(Charsets.UTF_8))
                } ?: return@withContext false
                true
            }.getOrDefault(false)
        }

    private fun resolveDisplayName(uri: Uri): String? {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return cursor.getString(idx)
                }
            }
        return uri.lastPathSegment?.substringAfterLast('/')
    }

    private fun sanitizeStoredName(name: String): String {
        val cleaned = name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return cleaned.ifBlank { "file.bin" }
    }

    private fun centerCropSquare(src: Bitmap): Bitmap {
        val size = minOf(src.width, src.height)
        val x = (src.width - size) / 2
        val y = (src.height - size) / 2
        return Bitmap.createBitmap(src, x, y, size, size)
    }
}
