package com.example.rpf

/**
 * Canonical path helpers shared by the RPF browser and OIV action editor.
 * RPF-internal paths are stored with '/', while OpenIV archive paths use '\\'.
 */
object RpfTargetPath {
    fun normalizeRelativePath(value: String): String {
        val raw = value.trim().replace('\\', '/')
        if (raw.isEmpty()) return ""
        require(!raw.startsWith('/')) { "Path internal tidak boleh diawali separator." }
        val segments = raw.split('/').filter { it.isNotEmpty() }
        require(segments.isNotEmpty()) { "Path internal kosong." }
        require(segments.none { it == "." || it == ".." }) { "Path traversal tidak diizinkan." }
        require(segments.none { segment -> segment.any { it == '|' || it.isISOControl() } }) {
            "Path mengandung karakter yang tidak didukung."
        }
        return segments.joinToString("/")
    }

    fun normalizeArchivePath(value: String): String =
        normalizeRelativePath(value).replace('/', '\\')

    fun buildOivArchivePath(rootArchive: String, nestedArchives: List<String>): String {
        val root = normalizeArchivePath(rootArchive)
        require(root.isNotBlank()) { "Arsip induk wajib dipilih." }
        val chain = nestedArchives.map { normalizeArchivePath(it) }
        return (listOf(root) + chain).joinToString("|")
    }

    // A suggestion, never proof of the archive location in the game.
    fun suggestRootArchivePath(rootName: String): String {
        val name = rootName.replace('\\', '/').substringAfterLast('/')
        return if (name.equals("update.rpf", ignoreCase = true)) "update\\$name" else name
    }

    fun resolveImportedTarget(relativeName: String, directory: String, explicitTarget: String, directoryBatch: Boolean): String {
        if (!directoryBatch && explicitTarget.isNotBlank()) return explicitTarget.trim()
        return listOf(directory.takeIf { directoryBatch }.orEmpty(), relativeName)
            .filter { it.isNotBlank() }.joinToString("\\")
    }

    fun buildTargetPath(entryPath: String): String =
        normalizeRelativePath(entryPath).replace('/', '\\')
}
