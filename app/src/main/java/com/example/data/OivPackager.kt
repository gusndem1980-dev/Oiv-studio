package com.example.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class OivBuildOutcome(
    val fileName: String,
    val outputPath: String,
    val sizeBytes: Long,
    val entryCount: Int,
    val sha256: String,
    val missingContentCount: Int
)

class OivPackager(
    private val context: Context,
    private val fileStorage: OivFileStorage
) {

    suspend fun buildPackage(
        project: OivProjectEntity,
        actions: List<OivActionEntity>
    ): Result<OivBuildOutcome> = withContext(Dispatchers.IO) {
        runCatching {
            val safeBase = OivPresets.sanitizeFileName(project.name)
            val fileName = "${safeBase}_v${project.versionMajor}.${project.versionMinor}.oiv"
            val outputFile = File(fileStorage.exportsRoot, fileName)

            val xmlBytes = OivXmlGenerator.generateAssemblyXml(project, actions)
                .toByteArray(Charsets.UTF_8)

            var entryCount = 0
            var missingCount = 0

            ZipOutputStream(BufferedOutputStream(FileOutputStream(outputFile))).use { zip ->
                zip.setLevel(Deflater.DEFAULT_COMPRESSION)

                // 1. assembly.xml
                zip.putNextEntry(ZipEntry("assembly.xml"))
                zip.write(xmlBytes)
                zip.closeEntry()
                entryCount++

                // 2. icon.png (optional)
                if (!project.iconPath.isNullOrBlank() && fileStorage.fileExists(project.iconPath)) {
                    val iconFile = File(project.iconPath)
                    zip.putNextEntry(ZipEntry("icon.png"))
                    iconFile.inputStream().use { input -> input.copyTo(zip) }
                    zip.closeEntry()
                    entryCount++
                }

                // 3. content/ assets
                val addedZipPaths = mutableSetOf<String>()
                for (action in OivXmlGenerator.resolveSources(actions)) {
                    if (action.typeEnum != OivActionType.ADD_FILE) continue
                    val relZipPath = OivXmlGenerator.normalizeZipPath(action.sourceZipPath)
                    if (relZipPath.isBlank() || !addedZipPaths.add(relZipPath)) continue

                    if (!action.localFilePath.isNullOrBlank() && fileStorage.fileExists(action.localFilePath)) {
                        val contentFile = File(action.localFilePath)
                        zip.putNextEntry(ZipEntry("content/$relZipPath"))
                        contentFile.inputStream().use { input -> input.copyTo(zip) }
                        zip.closeEntry()
                        entryCount++
                    } else {
                        missingCount++
                    }
                }
            }

            val sha256 = computeSha256(outputFile)
            OivBuildOutcome(
                fileName = fileName,
                outputPath = outputFile.absolutePath,
                sizeBytes = outputFile.length(),
                entryCount = entryCount,
                sha256 = sha256,
                missingContentCount = missingCount
            )
        }
    }

    fun createShareIntent(filePath: String, fileName: String): Intent? {
        val file = File(filePath)
        if (!file.exists()) return null
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/octet-stream"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TITLE, fileName)
            putExtra(Intent.EXTRA_SUBJECT, "Paket Installer GTA 5: $fileName")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(16 * 1024)
            var read = input.read(buf)
            while (read > 0) {
                digest.update(buf, 0, read)
                read = input.read(buf)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
