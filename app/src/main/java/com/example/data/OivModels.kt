package com.example.data

import java.util.UUID

enum class OivActionType(val labelId: String, val xmlTag: String) {
    ADD_FILE("Tambah / Ganti File", "add"),
    DELETE_FILE("Hapus File", "delete"),
    XML_EDIT("Edit XML / DLCList", "xml"),
    TEXT_INSERT("Sisipkan Teks", "text"),
    RPF_ARCHIVE("Buat / Buka Arsip RPF", "archive")
}

enum class XmlEditOperation(val xmlName: String, val label: String) {
    ADD("add", "Tambah Node"),
    REPLACE("replace", "Ganti Node"),
    REMOVE("remove", "Hapus Node")
}

enum class OivTemplate(
    val title: String,
    val subtitle: String,
    val tag: String
) {
    ADDON_VEHICLE(
        title = "Add-on Kendaraan",
        subtitle = "Slot dlc.rpf + entri dlclist.xml otomatis",
        tag = "POPULER"
    ),
    REPLACE_RPF(
        title = "Ganti File RPF",
        subtitle = "Timpa .ytd/.yft/.meta di update.rpf",
        tag = "RPF7"
    ),
    DLCLIST_MOD(
        title = "Injeksi DLCList",
        subtitle = "Tambah item ke dlclist.xml tanpa file besar",
        tag = "XML"
    ),
    BLANK(
        title = "Proyek Kosong",
        subtitle = "Rakit struktur OpenIV 2.2 dari nol",
        tag = "KUSTOM"
    )
}

enum class IssueSeverity { ERROR, WARNING }

data class OivValidationIssue(
    val severity: IssueSeverity,
    val message: String,
    val fieldHint: String? = null
)

data class OivArchiveEntry(
    val path: String,
    val sizeBytes: Long,
    val isMissing: Boolean = false,
    val isGenerated: Boolean = false,
    val kind: EntryKind = EntryKind.CONTENT
) {
    enum class EntryKind { ASSEMBLY, ICON, CONTENT }
}

data class ColorSwatch(
    val label: String,
    val hex: String
)

object OivPresets {
    val versionTags = listOf("Stable", "Beta", "Release", "Alpha")

    val headerColors = listOf(
        ColorSwatch("Obsidian", "#141A22"),
        ColorSwatch("Los Santos", "#0D2B1D"),
        ColorSwatch("Midnight", "#0F1E3A"),
        ColorSwatch("Graphite", "#21262D"),
        ColorSwatch("Burgundy", "#3B1219"),
        ColorSwatch("Bronze", "#33220A"),
        ColorSwatch("Emerald", "#10D876"),
        ColorSwatch("Platinum", "#E2E8F0")
    )

    val iconColors = listOf(
        ColorSwatch("Mint", "#10D876"),
        ColorSwatch("Amber", "#FFB020"),
        ColorSwatch("Cyan", "#38BDF8"),
        ColorSwatch("Crimson", "#EF4444"),
        ColorSwatch("Violet", "#8B5CF6"),
        ColorSwatch("Slate", "#334155"),
        ColorSwatch("Obsidian", "#111827"),
        ColorSwatch("Ice", "#F1F5F9")
    )

    val commonArchives = listOf(
        "" to "Folder Utama GTA V",
        "mods\\update\\update.rpf" to "update.rpf (mods)",
        "mods\\x64e.rpf" to "x64e.rpf (mods)",
        "mods\\update\\x64\\dlcpacks\\patchday22ng\\dlc.rpf" to "patchday22ng",
        "mods\\update\\x64\\dlcpacks\\mpheist\\dlc.rpf" to "mpheist"
    )

    val commonDestinations = listOf(
        "common\\data\\dlclist.xml",
        "common\\data\\handling.meta",
        "common\\data\\vehicles.meta",
        "mods\\update\\x64\\dlcpacks\\my_addon\\dlc.rpf",
        "x64\\levels\\gta5\\vehicles.rpf\\adder.yft",
        "x64\\levels\\gta5\\vehicles.rpf\\adder.ytd",
        "common\\data\\gameconfig.xml"
    )

    fun randomGuid(): String = "{${UUID.randomUUID().toString().uppercase()}}"

    fun hexToOpenIvColor(hex: String): String {
        val clean = hex.trim().removePrefix("#").removePrefix("$")
        return when (clean.length) {
            6 -> "\$FF${clean.uppercase()}"
            8 -> "\$${clean.uppercase()}"
            else -> "\$FF141A22"
        }
    }

    fun hexToArgbLong(hex: String, fallback: Long = 0xFF141A22L): Long {
        return try {
            val clean = hex.trim().removePrefix("#").removePrefix("$")
            when (clean.length) {
                6 -> "FF$clean".toLong(16)
                8 -> clean.toLong(16)
                else -> fallback
            }
        } catch (_: NumberFormatException) {
            fallback
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(java.util.Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(java.util.Locale.US, "%.2f MB", bytes / mb)
            bytes >= kb -> String.format(java.util.Locale.US, "%.1f KB", bytes / kb)
            else -> "$bytes B"
        }
    }

    fun sanitizeFileName(name: String): String {
        val cleaned = name.trim()
            .replace(Regex("[^a-zA-Z0-9._-]+"), "_")
            .trim('_')
        return if (cleaned.isBlank()) "paket_oiv" else cleaned
    }
}
