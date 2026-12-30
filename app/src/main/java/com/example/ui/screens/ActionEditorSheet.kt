package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ImportedContentFile
import com.example.data.OivActionEntity
import com.example.data.OivActionType
import com.example.data.OivPresets
import com.example.data.XmlEditOperation
import com.example.rpf.RpfTargetBrowseResult
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.SurfaceLevel1
import com.example.ui.theme.SurfaceLevel2
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActionEditorSheet(
    projectId: Long,
    initialAction: OivActionEntity?,
    isImportingFile: Boolean,
    onImportFile: suspend (Uri) -> ImportedContentFile?,
    onBrowseRpf: suspend (Uri, List<String>, String) -> Result<RpfTargetBrowseResult>,
    onSave: (List<OivActionEntity>) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var showRpfExplorer by remember { mutableStateOf(false) }
    var actionType by remember {
        mutableStateOf(initialAction?.typeEnum ?: OivActionType.ADD_FILE)
    }
    var archivePath by remember { mutableStateOf(initialAction?.archivePath ?: "") }
    var createIfNotExist by remember { mutableStateOf(initialAction?.createArchiveIfNotExist ?: false) }
    var sourceZipPath by remember { mutableStateOf(initialAction?.sourceZipPath ?: "") }
    var localFilePath by remember { mutableStateOf(initialAction?.localFilePath) }
    var fileSizeBytes by remember { mutableLongStateOf(initialAction?.fileSizeBytes ?: 0L) }
    var targetPath by remember { mutableStateOf(initialAction?.targetPath ?: "") }
    var xmlOperation by remember { mutableStateOf(initialAction?.xmlOperation ?: XmlEditOperation.ADD.xmlName) }
    var xmlXPath by remember { mutableStateOf(initialAction?.xmlXPath ?: "/SMandatoryPacksData/Paths") }
    var xmlAppend by remember { mutableStateOf(initialAction?.xmlAppend ?: "Last") }
    var textWhere by remember { mutableStateOf(initialAction?.textWhere ?: "Before") }
    var textAnchorLine by remember { mutableStateOf(initialAction?.textAnchorLine ?: "</Paths>") }
    var payload by remember {
        mutableStateOf(initialAction?.payload?.ifBlank { "<Item>dlcpacks:/my_addon/</Item>" } ?: "<Item>dlcpacks:/my_addon/</Item>")
    }
    var note by remember { mutableStateOf(initialAction?.note ?: "") }

    val context = androidx.compose.ui.platform.LocalContext.current
    var importMessage by remember { mutableStateOf("") }
    var folderRelativePaths by remember { mutableStateOf(emptyMap<String, String>()) }
    var autoSource by remember { mutableStateOf(initialAction == null) }
    var batchFiles by remember { mutableStateOf(emptyList<ImportedContentFile>()) }
    var batchDirectory by remember { mutableStateOf("") }
    var importingBatch by remember { mutableStateOf(false) }
    val directoryBatch = batchFiles.size > 1 || (batchFiles.isNotEmpty() && folderRelativePaths.isNotEmpty())
    val selectDirectory = actionType == OivActionType.ADD_FILE && directoryBatch
    val batchPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        scope.launch {
            importingBatch = true
            try {
                folderRelativePaths = emptyMap()
                batchFiles = uris.mapNotNull { onImportFile(it) }
                importMessage = "${batchFiles.size}/${uris.size} file berhasil diimpor"
            } finally { importingBatch = false }
        }
    }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) scope.launch {
            importingBatch = true
            try {
                val files = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    val resolver = context.contentResolver
                    val root = android.provider.DocumentsContract.getTreeDocumentId(uri)
                    val pending = java.util.ArrayDeque<Pair<String, String>>()
                    val found = mutableListOf<Pair<Uri, String>>()
                    val visited = mutableSetOf<String>()
                    pending.add(root to "")
                    while (pending.isNotEmpty()) {
                        val (id, prefix) = pending.removeFirst()
                        if (!visited.add(id)) continue
                        val children = android.provider.DocumentsContract.buildChildDocumentsUriUsingTree(uri, id)
                        val columns = arrayOf("document_id", "_display_name", "mime_type")
                        resolver.query(children, columns, null, null, null)?.use { cursor ->
                            while (cursor.moveToNext()) {
                                val child = cursor.getString(0)
                                val name = cursor.getString(1)
                                require(name.isNotBlank() && name != "." && name != ".." && !name.contains('/') && !name.contains('\\'))
                                val relative = if (prefix.isBlank()) name else "$prefix/$name"
                                if (cursor.getString(2) == android.provider.DocumentsContract.Document.MIME_TYPE_DIR) {
                                    pending.add(child to relative)
                                } else {
                                    found.add(android.provider.DocumentsContract.buildDocumentUriUsingTree(uri, child) to relative)
                                }
                            }
                        } ?: error("Folder tidak dapat dibaca")
                    }
                    found
                }
                val imported = mutableListOf<ImportedContentFile>()
                val paths = mutableMapOf<String, String>()
                for ((fileUri, relative) in files) {
                    onImportFile(fileUri)?.let {
                        imported.add(it)
                        paths[it.localPath] = relative
                    }
                }
                batchFiles = imported
                folderRelativePaths = paths
                importMessage = "${imported.size}/${files.size} file berhasil diimpor dari folder"
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                importMessage = "Gagal membaca folder: ${e.message ?: "akses ditolak"}"
            } finally { importingBatch = false }
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val imported = onImportFile(uri)
                if (imported != null) {
                    batchFiles = emptyList()
                    localFilePath = imported.localPath
                    fileSizeBytes = imported.sizeBytes
                    if (sourceZipPath.isBlank()) {
                        sourceZipPath = imported.displayName
                    }
                    if (targetPath.isBlank()) {
                        targetPath = imported.displayName
                    }
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceLevel1,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (initialAction == null) "Tambah Aksi Paket" else "Ubah Aksi Paket",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )

            // Action type selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Jenis Aksi OpenIV",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OivActionType.entries.forEach { type ->
                        val selected = type == actionType
                        FilterChip(
                            selected = selected,
                            onClick = { actionType = type },
                            label = { Text(type.labelId) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldContainer,
                                selectedLabelColor = EmeraldAccent,
                                containerColor = SurfaceLevel2,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = HairlineBorder,
                                selectedBorderColor = EmeraldAccent
                            )
                        )
                    }
                }
            }

            // Target RPF Archive (except when action itself creates archive)
            if (actionType != OivActionType.RPF_ARCHIVE) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StyledTextField(
                        value = archivePath,
                        onValueChange = { archivePath = it },
                        label = "Arsip RPF Induk (kosongkan untuk folder utama GTA V)",
                        placeholder = "Contoh: update\\update.rpf",
                        isMono = true
                    )
                    Text("Nested RPF: pisahkan arsip induk dan arsip dalam dengan |", color = TextSecondary)
                    OutlinedButton(onClick = { showRpfExplorer = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Jelajahi isi RPF")
                    }
                    var menuOpen by remember { mutableStateOf(false) }
                    Box {
                        OutlinedButton(onClick = { menuOpen = true }) {
                            Text(if (archivePath.isBlank()) "Pilih Archive RPF (wajib untuk isi RPF)" else archivePath)
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            OivPresets.commonArchives.forEach { (path, label) ->
                                DropdownMenuItem(text = { Text(label) }, onClick = {
                                    archivePath = path
                                    menuOpen = false
                                })
                            }
                        }
                    }
                }
            }

            // File Picker for ADD_FILE
            if (actionType == OivActionType.ADD_FILE) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceLevel2,
                    border = BorderStroke(
                        1.dp,
                        if (localFilePath != null) EmeraldAccent.copy(alpha = 0.6f) else HairlineBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (localFilePath != null) Icons.Rounded.CheckCircle else Icons.Rounded.FileUpload,
                                contentDescription = null,
                                tint = if (localFilePath != null) EmeraldAccent else ElectricCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (localFilePath != null) "File Terlampir" else "Lampirkan File Mod Asli",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = if (localFilePath != null) {
                                        "${localFilePath!!.substringAfterLast('/')} (${OivPresets.formatBytes(fileSizeBytes)})"
                                    } else {
                                        "Pilih .rpf, .ytd, .yft, .meta, .xml dari perangkat"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { if (initialAction == null) batchPicker.launch(arrayOf("*/*")) else filePicker.launch(arrayOf("*/*")) },
                            enabled = !isImportingFile,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pick_content_file_button"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan)
                        ) {
                            if (isImportingFile) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = ElectricCyan
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Menyalin file…")
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.FileUpload,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(if (initialAction == null) "Pilih Satu / Banyak File" else stringResource(R.string.content_pick_file))
                            }
                        }
                    }
                }

                if (initialAction == null) {
                    OutlinedButton(onClick = { folderPicker.launch(null) }, enabled = !isImportingFile && !importingBatch) { Text("Import Folder") }
                    if (importMessage.isNotBlank()) Text(importMessage)
                    if (batchFiles.isNotEmpty()) {
                        Text("${batchFiles.size} file siap ditambahkan")
                        if (directoryBatch) {
                            StyledTextField(value = batchDirectory, onValueChange = { batchDirectory = it },
                                label = "Folder tujuan dalam RPF (opsional)", isMono = true)
                            Text("Kosongkan untuk root arsip. Nama file dan subfolder ditambahkan otomatis.", color = TextSecondary)
                        }
                        TextButton(onClick = { batchFiles = emptyList() }) { Text("Batalkan batch") }
                    }
                }
                if (batchFiles.isEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = autoSource, onCheckedChange = { autoSource = it })
                    Text("Source otomatis: content/mods")
                }
                if (!autoSource) StyledTextField(
                    value = sourceZipPath,
                    onValueChange = { sourceZipPath = it },
                    label = "Jalur Sumber di dalam folder content/",
                    placeholder = "Contoh: dlcpacks\\my_addon\\dlc.rpf",
                    isMono = true
                )
                }
            }

            if (archivePath.isNotBlank()) Text("Target hanya jalur internal arsip terakhir, tanpa mengulang nama RPF.", color = TextSecondary)
            if (actionType == OivActionType.ADD_FILE && batchFiles.isEmpty()) Text("Kosongkan target untuk menggunakan nama file asli. Isi jalur file lengkap jika ingin menentukan target manual.", color = TextSecondary)
            val archiveLeaf = archivePath.substringAfterLast('|').trim().replace('/', '\\').substringAfterLast('\\')
            val enteredTarget = (if (selectDirectory) batchDirectory else targetPath).trim().replace('/', '\\').trim('\\')
            val repeatedArchive = archiveLeaf.isNotBlank() && enteredTarget.substringBefore('\\').equals(archiveLeaf, ignoreCase = true)
            if (repeatedArchive) {
                Text("Nama RPF induk terulang pada target.", color = MaterialTheme.colorScheme.error)
                TextButton(onClick = {
                    val corrected = enteredTarget.substringAfter('\\', "")
                    if (selectDirectory) batchDirectory = corrected else targetPath = corrected
                }) { Text("Koreksi target otomatis") }
            }
            // Destination Path
            if (!selectDirectory) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StyledTextField(
                    value = targetPath,
                    onValueChange = { targetPath = it },
                    label = when (actionType) {
                        OivActionType.RPF_ARCHIVE -> "Jalur Arsip RPF yang Dibuat"
                        OivActionType.DELETE_FILE -> "Jalur File yang Akan Dihapus"
                        OivActionType.XML_EDIT -> "Jalur File XML Tujuan"
                        OivActionType.TEXT_INSERT -> "Jalur File Teks Tujuan"
                        OivActionType.ADD_FILE -> "Jalur Tujuan di GTA V / RPF"
                    },
                    placeholder = "Contoh: common\\data\\dlclist.xml",
                    isMono = true,
                    modifier = Modifier.testTag("action_target_input")
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OivPresets.commonDestinations.take(5).forEach { dest ->
                        FilterChip(
                            selected = targetPath.trim().equals(dest, ignoreCase = true),
                            onClick = { targetPath = dest },
                            label = {
                                Text(
                                    dest.substringAfterLast('\\'),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldContainer,
                                selectedLabelColor = EmeraldAccent,
                                containerColor = SurfaceLevel2,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }
            }

            if (actionType == OivActionType.ADD_FILE && batchFiles.isEmpty()) {
                TextButton(onClick = {
                    val archiveName = archivePath.substringAfterLast('|').trim().replace('/', '\\').substringAfterLast('\\')
                    sourceZipPath = "mods/" + targetPath.trim().replace('\\', '/').substringAfterLast('/')
                }) { Text("Buat source dari target") }
            }

            // XML Edit Specific Controls
            if (actionType == OivActionType.XML_EDIT) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Operasi XML",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    TextButton(
                        onClick = {
                            archivePath = "update\\update.rpf"
                            targetPath = "common\\data\\dlclist.xml"
                            xmlOperation = XmlEditOperation.ADD.xmlName
                            xmlXPath = "/SMandatoryPacksData/Paths"
                            xmlAppend = "Last"
                            payload = "<Item>dlcpacks:/my_addon/</Item>"
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = EmeraldAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Templat DLCList", color = EmeraldAccent)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    XmlEditOperation.entries.forEach { op ->
                        val selected = xmlOperation.equals(op.xmlName, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { xmlOperation = op.xmlName },
                            label = { Text(op.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldContainer,
                                selectedLabelColor = EmeraldAccent,
                                containerColor = SurfaceLevel2,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }
                StyledTextField(
                    value = xmlXPath,
                    onValueChange = { xmlXPath = it },
                    label = "XPath Target",
                    placeholder = "/SMandatoryPacksData/Paths",
                    isMono = true
                )
                if (xmlOperation.equals("add", ignoreCase = true)) {
                    StyledTextField(
                        value = xmlAppend,
                        onValueChange = { xmlAppend = it },
                        label = "Posisi Append (First / Last)",
                        placeholder = "Last",
                        isMono = true
                    )
                }
                if (!xmlOperation.equals("remove", ignoreCase = true)) {
                    StyledTextField(
                        value = payload,
                        onValueChange = { payload = it },
                        label = "Potongan Node XML",
                        placeholder = "<Item>dlcpacks:/my_addon/</Item>",
                        isMono = true,
                        singleLine = false,
                        minLines = 2,
                        maxLines = 5
                    )
                }
            }

            // Text Insert Specific Controls
            if (actionType == OivActionType.TEXT_INSERT) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Before" to "Sebelum Baris", "After" to "Sesudah Baris").forEach { (key, label) ->
                        val selected = textWhere.equals(key, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { textWhere = key },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldContainer,
                                selectedLabelColor = EmeraldAccent,
                                containerColor = SurfaceLevel2,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }
                StyledTextField(
                    value = textAnchorLine,
                    onValueChange = { textAnchorLine = it },
                    label = "Baris Jangkar (Anchor Line)",
                    placeholder = "</Paths>",
                    isMono = true
                )
                StyledTextField(
                    value = payload,
                    onValueChange = { payload = it },
                    label = "Teks yang Disisipkan",
                    placeholder = "<Item>dlcpacks:/my_addon/</Item>",
                    isMono = true,
                    singleLine = false,
                    minLines = 2,
                    maxLines = 5
                )
            }

            // Archive createIfNotExist toggle
            if (actionType == OivActionType.RPF_ARCHIVE || archivePath.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Buat Arsip Jika Belum Ada",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "createIfNotExist=\"True\" di assembly.xml",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = createIfNotExist,
                        onCheckedChange = { createIfNotExist = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF032112),
                            checkedTrackColor = EmeraldAccent,
                            uncheckedTrackColor = SurfaceLevel2
                        )
                    )
                }
            }

            StyledTextField(
                value = note,
                onValueChange = { note = it },
                label = "Catatan Internal (opsional)",
                placeholder = "Misal: Ganti tekstur bodi mobil utama"
            )

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                    contentPadding = PaddingValues(vertical = 13.dp)
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
                Button(
                    onClick = {
                        val saved = (initialAction ?: OivActionEntity(projectId = projectId)).copy(
                            projectId = projectId,
                            actionType = actionType.name,
                            archivePath = archivePath.trim(),
                            createArchiveIfNotExist = createIfNotExist,
                            sourceZipPath = sourceZipPath.trim(),
                            localFilePath = localFilePath,
                            fileSizeBytes = fileSizeBytes,
                            targetPath = targetPath.trim().ifBlank {
                                if (actionType == OivActionType.ADD_FILE) sourceZipPath.replace('\\', '/').substringAfterLast('/') else ""
                            },
                            xmlOperation = xmlOperation,
                            xmlXPath = xmlXPath.trim(),
                            xmlAppend = xmlAppend.trim().ifBlank { "Last" },
                            textWhere = textWhere,
                            textAnchorLine = textAnchorLine,
                            payload = payload,
                            note = note.trim()
                        )
                        if (actionType == OivActionType.ADD_FILE && batchFiles.isNotEmpty()) {
                            val dir = batchDirectory.trim().replace('/', '\\').trim('\\')
                            val archiveName = archivePath.substringAfterLast('|').trim().replace('/', '\\').substringAfterLast('\\')
                            val actions = batchFiles.map { file ->
                                val relative = (folderRelativePaths[file.localPath] ?: file.displayName).replace('/', '\\')
                                val target = com.example.rpf.RpfTargetPath.resolveImportedTarget(
                                    relative, dir, targetPath, directoryBatch
                                )
                                val source = "mods/" + file.displayName
                                saved.copy(id = 0, sourceZipPath = source, targetPath = target,
                                    localFilePath = file.localPath, fileSizeBytes = file.sizeBytes)
                            }
                            onSave(actions)
                        } else if (actionType == OivActionType.ADD_FILE && autoSource) {
                            val archiveName = archivePath.substringAfterLast('|').trim().replace('/', '\\').substringAfterLast('\\')
                            val target = saved.targetPath.trim().replace('/', '\\').trim('\\')
                            onSave(listOf(saved.copy(sourceZipPath = "mods/" + target.substringAfterLast('\\'))))
                        } else onSave(listOf(saved))
                    },
                    enabled = !isImportingFile && !importingBatch && !repeatedArchive,
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("save_action_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldAccent,
                        contentColor = Color(0xFF032112)
                    ),
                    contentPadding = PaddingValues(vertical = 13.dp)
                ) {
                    Text("Simpan Aksi")
                }
            }
        }
    }
    if (showRpfExplorer) {
        RpfTargetExplorerDialog(
            initialArchivePath = archivePath,
            onBrowse = onBrowseRpf,
            onSelect = { selectedArchive, selectedTarget ->
                archivePath = selectedArchive
                if (selectDirectory) batchDirectory = selectedTarget else targetPath = selectedTarget
                showRpfExplorer = false
            },
            onDismiss = { showRpfExplorer = false },
            selectDirectory = selectDirectory
        )
    }
}
