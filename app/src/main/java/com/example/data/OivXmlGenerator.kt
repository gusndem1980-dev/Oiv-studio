package com.example.data

object OivXmlGenerator {

    fun resolveSources(actions: List<OivActionEntity>): List<OivActionEntity> {
        val used = mutableSetOf<String>()
        return actions.map { action ->
            if (action.typeEnum != OivActionType.ADD_FILE || action.sourceZipPath.isBlank()) action
            else {
                val original = normalizeZipPath(action.sourceZipPath)
                val name = original.substringAfterLast('/')
                var candidate = original
                var n = 2
                while (!used.add(candidate.lowercase())) {
                    candidate = "mods${n++}/$name"
                }
                action.copy(sourceZipPath = candidate)
            }
        }
    }

    private val guidRegex = Regex("^\\{[0-9A-Fa-f]{8}-[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}-[0-9A-Fa-f]{12}\\}$")

    fun generateAssemblyXml(
        project: OivProjectEntity,
        inputActions: List<OivActionEntity>
    ): String {
        val actions = resolveSources(inputActions)
        val sb = StringBuilder()
        val safeGuid = if (guidRegex.matches(project.guid.trim())) {
            project.guid.trim().uppercase()
        } else {
            project.guid.trim()
        }

        sb.appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
        sb.appendLine("""<package version="${project.packageVersion.takeIf { it in listOf("2.0", "2.1", "2.2") } ?: "2.2"}" id="${escapeAttr(safeGuid)}" target="${escapeAttr(project.target.ifBlank { "Five" })}">""")

        // Metadata
        sb.appendLine("  <metadata>")
        sb.appendLine("    <name>${escapeText(project.name.trim().ifBlank { "Paket Mod GTA V" })}</name>")
        sb.appendLine("    <version>")
        sb.appendLine("      <major>${project.versionMajor.coerceAtLeast(0)}</major>")
        sb.appendLine("      <minor>${project.versionMinor.coerceAtLeast(0)}</minor>")
        sb.appendLine("      <tag>${escapeText(project.versionTag.ifBlank { "Stable" })}</tag>")
        sb.appendLine("    </version>")
        sb.appendLine("    <author>")
        sb.appendLine("      <displayName>${escapeText(project.authorName.trim().ifBlank { "Modder" })}</displayName>")
        if (project.authorActionLink.isNotBlank()) {
            sb.appendLine("      <actionLink>${escapeText(project.authorActionLink.trim())}</actionLink>")
        }
        if (project.authorWeb.isNotBlank()) {
            sb.appendLine("      <web>${escapeText(project.authorWeb.trim())}</web>")
        }
        if (project.authorYouTube.isNotBlank()) {
            sb.appendLine("      <youtube>${escapeText(project.authorYouTube.trim())}</youtube>")
        }
        sb.appendLine("    </author>")
        sb.appendLine("    <description footerLink=\"${escapeAttr(project.authorWeb.trim())}\" footerLinkTitle=\"${escapeAttr(if (project.authorWeb.isNotBlank()) "Kunjungi Halaman Mod" else "")}\">")
        sb.appendLine("      <![CDATA[${escapeCdata(project.description.ifBlank { "Installer mod GTA V dibuat dengan OIV Studio." })}]]>")
        sb.appendLine("    </description>")
        if (project.largeDescription.isNotBlank()) {
            sb.appendLine("    <largeDescription displayName=\"Informasi Lengkap\" footerLink=\"\" footerLinkTitle=\"\">")
            sb.appendLine("      <![CDATA[${escapeCdata(project.largeDescription)}]]>")
            sb.appendLine("    </largeDescription>")
        }
        if (project.licence.isNotBlank()) {
            sb.appendLine("    <licence footerLink=\"\" footerLinkTitle=\"\">")
            sb.appendLine("      <![CDATA[${escapeCdata(project.licence)}]]>")
            sb.appendLine("    </licence>")
        }
        sb.appendLine("  </metadata>")

        // Colors
        sb.appendLine("  <colors>")
        sb.appendLine(
            "    <headerBackground useBlackTextColor=\"${if (project.useBlackText) "True" else "False"}\">${
                OivPresets.hexToOpenIvColor(project.headerBgHex)
            }</headerBackground>"
        )
        sb.appendLine("    <iconBackground>${OivPresets.hexToOpenIvColor(project.iconBgHex)}</iconBackground>")
        sb.appendLine("  </colors>")

        // Content
        sb.appendLine("  <content>")
        if (actions.isEmpty()) {
            sb.appendLine("    <!-- Tambahkan aksi di tab Konten -->")
        } else {
            // Preserve ordering while cleanly grouping consecutive actions with the same RPF archivePath
            var index = 0
            while (index < actions.size) {
                val current = actions[index]
                val archive = normalizeWinPath(current.archivePath)
                if (current.typeEnum == OivActionType.RPF_ARCHIVE) {
                    val path = normalizeWinPath(current.targetPath.ifBlank { archive })
                    if (path.isNotBlank()) {
                        val createFlag = if (current.createArchiveIfNotExist) "True" else "False"
                        sb.appendLine("    <archive path=\"${escapeAttr(path)}\" createIfNotExist=\"$createFlag\" type=\"RPF7\" />")
                    }
                    index++
                } else if (archive.isBlank()) {
                    appendActionXml(sb, current, indent = "    ")
                    index++
                } else {
                    val createFlag = if (current.createArchiveIfNotExist) "True" else "False"
                    val chain = archive.split('|').map { normalizeWinPath(it) }.filter { it.isNotBlank() }
                    var indent = "    "
                    chain.forEach { part ->
                        sb.appendLine("$indent<archive path=\"${escapeAttr(part)}\" createIfNotExist=\"$createFlag\" type=\"RPF7\">")
                        indent += "  "
                    }
                    while (index < actions.size) {
                        val next = actions[index]
                        if (next.typeEnum == OivActionType.RPF_ARCHIVE) break
                        if (normalizeWinPath(next.archivePath) != archive) break
                        if (next.createArchiveIfNotExist != current.createArchiveIfNotExist) break
                        appendActionXml(sb, next, indent)
                        index++
                    }
                    chain.asReversed().forEach { _ ->
                        indent = indent.dropLast(2)
                        sb.appendLine("$indent</archive>")
                    }
                }
            }
        }
        sb.appendLine("  </content>")
        sb.append("</package>")
        return sb.toString()
    }

    private fun appendActionXml(sb: StringBuilder, action: OivActionEntity, indent: String) {
        when (action.typeEnum) {
            OivActionType.ADD_FILE -> {
                val src = normalizeZipPath(action.sourceZipPath).ifBlank { "file.bin" }
                val relative = normalizeWinPath(action.targetPath).ifBlank { src }
                val dst = if (action.archivePath.isNotBlank()) "\\$relative" else relative
                sb.appendLine("$indent<add source=\"${escapeAttr(src)}\">${escapeText(dst)}</add>")
            }

            OivActionType.DELETE_FILE -> {
                val dst = normalizeWinPath(action.targetPath)
                if (dst.isNotBlank()) {
                    sb.appendLine("$indent<delete>${escapeText(dst)}</delete>")
                }
            }

            OivActionType.XML_EDIT -> {
                val xmlTarget = normalizeWinPath(action.targetPath).ifBlank { "common\\data\\dlclist.xml" }
                sb.appendLine("$indent<xml path=\"${escapeAttr(xmlTarget)}\">")
                val xpath = action.xmlXPath.trim().ifBlank { "/SMandatoryPacksData/Paths" }
                val op = action.xmlOperation.lowercase()
                when (op) {
                    "remove" -> {
                        sb.appendLine("$indent  <remove xpath=\"${escapeAttr(xpath)}\" />")
                    }
                    "replace" -> {
                        sb.appendLine("$indent  <replace xpath=\"${escapeAttr(xpath)}\">")
                        appendIndentedPayload(sb, action.payload, "$indent    ")
                        sb.appendLine("$indent  </replace>")
                    }
                    else -> {
                        val append = action.xmlAppend.trim().ifBlank { "Last" }
                        sb.appendLine("$indent  <add xpath=\"${escapeAttr(xpath)}\" append=\"${escapeAttr(append)}\">")
                        appendIndentedPayload(sb, action.payload.ifBlank { "<Item>dlcpacks:/my_addon/</Item>" }, "$indent    ")
                        sb.appendLine("$indent  </add>")
                    }
                }
                sb.appendLine("$indent</xml>")
            }

            OivActionType.TEXT_INSERT -> {
                val textTarget = normalizeWinPath(action.targetPath).ifBlank { "common\\data\\dlclist.xml" }
                val createFlag = if (action.createArchiveIfNotExist) "True" else "False"
                sb.appendLine("$indent<text path=\"${escapeAttr(textTarget)}\" createIfNotExist=\"$createFlag\">")
                val where = action.textWhere.ifBlank { "Before" }
                val condition = action.textCondition.ifBlank { "Mask" }
                val anchor = action.textAnchorLine.ifBlank { "</Paths>" }
                sb.appendLine(
                    "$indent  <insert where=\"${escapeAttr(where)}\" line=\"${escapeAttr(anchor)}\" condition=\"${escapeAttr(condition)}\">"
                )
                appendIndentedPayload(sb, action.payload.ifBlank { "<Item>dlcpacks:/my_addon/</Item>" }, "$indent    ")
                sb.appendLine("$indent  </insert>")
                sb.appendLine("$indent</text>")
            }

            OivActionType.RPF_ARCHIVE -> Unit
        }
    }

    private fun appendIndentedPayload(sb: StringBuilder, payload: String, indent: String) {
        payload.trim().lines().forEach { line ->
            sb.appendLine("$indent$line")
        }
    }

    fun validate(
        project: OivProjectEntity,
        actions: List<OivActionEntity>,
        fileExists: (String?) -> Boolean
    ): List<OivValidationIssue> {
        val issues = mutableListOf<OivValidationIssue>()

        if (project.name.isBlank()) {
            issues += OivValidationIssue(IssueSeverity.ERROR, "Nama paket wajib diisi di tab Info.")
        }
        if (!guidRegex.matches(project.guid.trim())) {
            issues += OivValidationIssue(IssueSeverity.ERROR, "Format GUID tidak valid. Gunakan tombol Acak GUID.")
        }
        if (project.authorName.isBlank()) {
            issues += OivValidationIssue(IssueSeverity.WARNING, "Nama penulis kosong — OpenIV menyarankan mengisi nama pembuat.")
        }
        if (project.description.isBlank()) {
            issues += OivValidationIssue(IssueSeverity.WARNING, "Deskripsi paket masih kosong.")
        }
        if (actions.isEmpty()) {
            issues += OivValidationIssue(IssueSeverity.ERROR, "Belum ada aksi konten. Tambahkan minimal satu aksi di tab Konten.")
        }

        val seenTargets = mutableSetOf<String>()
        actions.forEachIndexed { idx, action ->
            val num = idx + 1
            when (action.typeEnum) {
                OivActionType.ADD_FILE -> {
                    if (action.sourceZipPath.isBlank()) {
                        issues += OivValidationIssue(IssueSeverity.ERROR, "Aksi #$num: jalur sumber (source) kosong.")
                    }
                    if (action.targetPath.isBlank()) {
                        issues += OivValidationIssue(IssueSeverity.ERROR, "Aksi #$num: jalur tujuan GTA V kosong.")
                    }
                    if (!fileExists(action.localFilePath)) {
                        issues += OivValidationIssue(
                            IssueSeverity.WARNING,
                            "Aksi #$num (${action.sourceZipPath.ifBlank { "file" }}): file fisik belum dipilih dari perangkat. File hanya akan ditulis di assembly.xml."
                        )
                    }
                    val targetKey = "${normalizeWinPath(action.archivePath).lowercase()}|${normalizeWinPath(action.targetPath).lowercase()}"
                    if (action.targetPath.isNotBlank() && !seenTargets.add(targetKey)) {
                        issues += OivValidationIssue(
                            IssueSeverity.WARNING,
                            "Aksi #$num: jalur tujuan duplikat (${action.targetPath})."
                        )
                    }
                }
                OivActionType.DELETE_FILE -> {
                    if (action.targetPath.isBlank()) {
                        issues += OivValidationIssue(IssueSeverity.ERROR, "Aksi #$num: jalur file yang akan dihapus kosong.")
                    }
                }
                OivActionType.XML_EDIT -> {
                    if (action.targetPath.isBlank()) {
                        issues += OivValidationIssue(IssueSeverity.ERROR, "Aksi #$num: jalur file XML tujuan kosong.")
                    }
                    if (action.xmlXPath.isBlank()) {
                        issues += OivValidationIssue(IssueSeverity.ERROR, "Aksi #$num: XPath tidak boleh kosong.")
                    }
                    if (action.xmlOperation.lowercase() != "remove" && action.payload.isBlank()) {
                        issues += OivValidationIssue(IssueSeverity.WARNING, "Aksi #$num: potongan kode XML kosong.")
                    }
                }
                OivActionType.TEXT_INSERT -> {
                    if (action.targetPath.isBlank()) {
                        issues += OivValidationIssue(IssueSeverity.ERROR, "Aksi #$num: jalur file teks tujuan kosong.")
                    }
                    if (action.textAnchorLine.isBlank()) {
                        issues += OivValidationIssue(IssueSeverity.ERROR, "Aksi #$num: baris jangkar (line) kosong.")
                    }
                }
                OivActionType.RPF_ARCHIVE -> {
                    if (action.targetPath.isBlank() && action.archivePath.isBlank()) {
                        issues += OivValidationIssue(IssueSeverity.ERROR, "Aksi #$num: jalur arsip RPF kosong.")
                    }
                }
            }
        }
        return issues
    }

    fun buildArchiveTree(
        project: OivProjectEntity,
        actions: List<OivActionEntity>,
        fileExists: (String?) -> Boolean,
        fileSize: (String?) -> Long
    ): List<OivArchiveEntry> {
        val xmlBytes = generateAssemblyXml(project, actions).toByteArray(Charsets.UTF_8).size.toLong()
        val entries = mutableListOf(
            OivArchiveEntry(
                path = "assembly.xml",
                sizeBytes = xmlBytes,
                isGenerated = true,
                kind = OivArchiveEntry.EntryKind.ASSEMBLY
            )
        )
        if (!project.iconPath.isNullOrBlank() && fileExists(project.iconPath)) {
            entries += OivArchiveEntry(
                path = "icon.png",
                sizeBytes = fileSize(project.iconPath),
                isGenerated = false,
                kind = OivArchiveEntry.EntryKind.ICON
            )
        }
        val addedZipPaths = mutableSetOf<String>()
        resolveSources(actions).filter { it.typeEnum == OivActionType.ADD_FILE }.forEach { action ->
            val rel = normalizeZipPath(action.sourceZipPath)
            if (rel.isNotBlank() && addedZipPaths.add(rel)) {
                val exists = fileExists(action.localFilePath)
                entries += OivArchiveEntry(
                    path = "content/$rel",
                    sizeBytes = if (exists) fileSize(action.localFilePath) else 0L,
                    isMissing = !exists,
                    kind = OivArchiveEntry.EntryKind.CONTENT
                )
            }
        }
        return entries
    }

    fun normalizeWinPath(path: String): String =
        path.trim()
            .replace('/', '\\')
            .trimStart('\\')
            .trimEnd('\\')

    fun normalizeZipPath(path: String): String =
        path.trim()
            .replace('\\', '/')
            .trimStart('/')
            .trimEnd('/')

    private fun escapeText(raw: String): String =
        raw.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")

    private fun escapeAttr(raw: String): String =
        raw.replace("&", "&amp;")
            .replace("\"", "&quot;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")

    private fun escapeCdata(raw: String): String =
        raw.replace("]]>", "]]]]><![CDATA[>")
}
