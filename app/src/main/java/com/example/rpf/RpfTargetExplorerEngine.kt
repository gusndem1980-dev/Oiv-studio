package com.example.rpf

import android.content.ContentResolver
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.system.Os
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class RpfTargetEntry(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val isNestedArchive: Boolean,
    val isEncrypted: Boolean,
    val sizeBytes: Long,
    val kind: RpfEntryKind
)

data class RpfTargetBrowseResult(
    val rootName: String,
    val nestedArchivePaths: List<String>,
    val currentDirectory: String,
    val encryptionName: String,
    val totalEntries: Int,
    val entries: List<RpfTargetEntry>
)

/**
 * Read-only RPF7 browser. It never writes to the source URI.
 * Nested uncompressed RPFs use positional slices; compressed nested RPFs
 * are streamed to a bounded temporary file and removed after the scan.
 */
class RpfTargetExplorerEngine(
    private val resolver: ContentResolver,
    private val cacheDir: File
) {
    suspend fun browse(
        uri: Uri,
        nestedArchivePaths: List<String> = emptyList(),
        directoryPath: String = ""
    ): Result<RpfTargetBrowseResult> = withContext(Dispatchers.IO) {
        runCatching {
            val rootPfd = resolver.openFileDescriptor(uri, "r")
                ?: error("Android tidak dapat membuka file RPF yang dipilih.")
            val openedDescriptors = mutableListOf<ParcelFileDescriptor>()
            val temporaryFiles = mutableListOf<File>()
            openedDescriptors += rootPfd
            try {
                var currentPfd = rootPfd
                var physicalLength = Os.fstat(currentPfd.fileDescriptor).st_size
                require(physicalLength >= 16L) { "File terlalu kecil untuk menjadi arsip RPF." }
                var baseOffset = 0L
                var archiveLength = physicalLength
                var archive = Rpf7Archive.parse(currentPfd, archiveLength)

                for (nestedPathRaw in nestedArchivePaths) {
                    val nestedPath = RpfTargetPath.normalizeRelativePath(nestedPathRaw)
                    val nested = findUniqueEntry(archive.entries, nestedPath)
                    require(nested.kind == RpfEntryKind.BINARY &&
                        nested.name.endsWith(".rpf", ignoreCase = true)) {
                        "Target nested bukan file RPF7: $nestedPath"
                    }
                    require(!nested.encrypted) {
                        "Nested RPF terenkripsi tidak dapat dibuka pada tahap ini."
                    }
                    require(nested.uncompressedSize >= 16L) {
                        "Ukuran nested RPF tidak valid: $nestedPath"
                    }

                    if (nested.storedSize == 0L) {
                        baseOffset += nested.dataOffset
                        archiveLength = nested.uncompressedSize
                        archive = Rpf7Archive.parseSlice(
                            currentPfd, baseOffset, archiveLength, physicalLength
                        )
                    } else {
                        require(nested.uncompressedSize <= MAX_NESTED_ARCHIVE_BYTES) {
                            "Nested RPF terkompresi melebihi batas ekstraksi sementara."
                        }
                        val temp = File.createTempFile("oiv-rpf-nested-", ".rpf", cacheDir)
                        temporaryFiles += temp
                        FileOutputStream(temp).use { output ->
                            Rpf7Archive.extractBinary(
                                currentPfd,
                                nested.copy(dataOffset = baseOffset + nested.dataOffset),
                                output
                            )
                            output.fd.sync()
                        }
                        require(temp.length() == nested.uncompressedSize) {
                            "Ukuran hasil ekstraksi nested RPF tidak cocok."
                        }
                        currentPfd = ParcelFileDescriptor.open(
                            temp, ParcelFileDescriptor.MODE_READ_ONLY
                        )
                        openedDescriptors += currentPfd
                        physicalLength = temp.length()
                        baseOffset = 0L
                        archiveLength = physicalLength
                        archive = Rpf7Archive.parse(currentPfd, archiveLength)
                    }
                }

                val normalizedDirectory = RpfTargetPath.normalizeRelativePath(directoryPath)
                val rows = archive.entries.asSequence()
                    .filter { it.index != 0 }
                    .filter {
                        RpfTargetPath.normalizeRelativePath(it.path) == normalizedDirectory
                    }
                    .map { entry ->
                        RpfTargetEntry(
                            name = entry.name,
                            path = entry.displayPath,
                            isDirectory = entry.kind == RpfEntryKind.DIRECTORY,
                            isNestedArchive = entry.kind == RpfEntryKind.BINARY &&
                                entry.name.endsWith(".rpf", ignoreCase = true),
                            isEncrypted = entry.encrypted,
                            sizeBytes = entry.displaySize,
                            kind = entry.kind
                        )
                    }
                    .sortedWith(
                        compareBy<RpfTargetEntry> { !it.isDirectory }
                            .thenBy { it.name.lowercase() }
                    )
                    .toList()

                RpfTargetBrowseResult(
                    rootName = resolveDisplayName(uri),
                    nestedArchivePaths = nestedArchivePaths.map {
                        RpfTargetPath.normalizeRelativePath(it)
                    },
                    currentDirectory = normalizedDirectory,
                    encryptionName = archive.encryptionName,
                    totalEntries = archive.entries.size,
                    entries = rows
                )
            } finally {
                openedDescriptors.asReversed().forEach { runCatching { it.close() } }
                temporaryFiles.forEach { runCatching { it.delete() } }
            }
        }
    }

    private fun findUniqueEntry(entries: List<Rpf7Entry>, path: String): Rpf7Entry {
        val matches = entries.filter {
            it.index != 0 && it.displayPath.equals(path, ignoreCase = true)
        }
        require(matches.size == 1) {
            if (matches.isEmpty()) "Entry tidak ditemukan: $path"
            else "Path entry ambigu: $path"
        }
        return matches.single()
    }

    private fun resolveDisplayName(uri: Uri): String {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index)?.takeIf { it.isNotBlank() }?.let { return it }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "archive.rpf"
    }

    companion object {
        const val MAX_NESTED_ARCHIVE_BYTES = 256L * 1024L * 1024L
    }
}
