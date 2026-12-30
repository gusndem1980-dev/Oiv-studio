package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.rpf.RpfTargetBrowseResult
import com.example.rpf.RpfTargetEntry
import com.example.rpf.RpfTargetPath
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.SurfaceLevel1
import com.example.ui.theme.SurfaceLevel2
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun RpfTargetExplorerDialog(
    initialArchivePath: String,
    onBrowse: suspend (Uri, List<String>, String) -> Result<RpfTargetBrowseResult>,
    onSelect: (archivePath: String, targetPath: String) -> Unit,
    onDismiss: () -> Unit,
    selectDirectory: Boolean = false
) {
    val context = LocalContext.current
    var rootUri by remember { mutableStateOf<Uri?>(null) }
    var rootTargetPath by remember {
        mutableStateOf(initialArchivePath.substringBefore('|').trim())
    }
    var nestedArchives by remember { mutableStateOf(emptyList<String>()) }
    var currentDirectory by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<RpfTargetBrowseResult?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var selectedPath by remember { mutableStateOf<String?>(null) }
    var selectionError by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            if (rootUri != null && rootUri != uri) rootTargetPath = ""
            rootUri = uri
            selectedPath = null
            selectionError = null
            nestedArchives = emptyList()
            currentDirectory = ""
            result = null
            error = null
        }
    }

    LaunchedEffect(rootUri, nestedArchives, currentDirectory) {
        val uri = rootUri ?: return@LaunchedEffect
        loading = true
        result = null
        selectedPath = null
        selectionError = null
        error = null
        val response = onBrowse(uri, nestedArchives, currentDirectory)
        response.onSuccess {
            result = it
            if (rootTargetPath.isBlank()) {
                rootTargetPath = RpfTargetPath.suggestRootArchivePath(it.rootName)
            }
        }
            .onFailure { error = it.message ?: "Tidak dapat membaca arsip RPF." }
        loading = false
    }

    val canGoUp = currentDirectory.isNotBlank() || nestedArchives.isNotEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceLevel1,
        title = { Text("RPF Target Explorer", color = TextPrimary) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { picker.launch(arrayOf("*/*")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (rootUri == null) "Pilih file RPF dari perangkat" else "Ganti file RPF")
                }

                OutlinedTextField(
                    value = rootTargetPath,
                    onValueChange = { rootTargetPath = it; selectionError = null },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Lokasi arsip di GTA V") },
                    placeholder = { Text("Contoh: update\\update.rpf") }
                )
                Text(
                    "Periksa jalur arsip di game sebelum konfirmasi. Nama otomatis hanya saran.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                if (rootUri != null) {
                    val current = result
                    Text(
                        text = buildString {
                            append(current?.rootName ?: "Membuka RPF…")
                            if (nestedArchives.isNotEmpty()) {
                                append("  ›  ")
                                append(nestedArchives.joinToString(" › ") { it.substringAfterLast('/') })
                            }
                            if (currentDirectory.isNotBlank()) {
                                append("  ›  ")
                                append(currentDirectory.substringAfterLast('/'))
                            }
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldAccent
                    )
                    current?.let {
                        Text(
                            "Format RPF7 • TOC: ${it.encryptionName} • ${it.totalEntries} entry",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                if (loading) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    }
                } else if (error != null) {
                    Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
                } else if (result != null) {
                    if (canGoUp) {
                        TextButton(onClick = {
                            if (currentDirectory.isNotBlank()) {
                                currentDirectory = currentDirectory.substringBeforeLast('/', "")
                            } else {
                                currentDirectory = nestedArchives.last().substringBeforeLast('/', "")
                                nestedArchives = nestedArchives.dropLast(1)
                            }
                        }) { Text("‹ Kembali") }
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = 340.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        items(result!!.entries, key = { "${it.path}:${it.kind}" }) { entry ->
                            RpfTargetEntryRow(
                                entry = entry,
                                onOpen = {
                                    if (entry.isNestedArchive) {
                                        nestedArchives = nestedArchives + entry.path
                                        currentDirectory = ""
                                    } else if (entry.isDirectory) {
                                        currentDirectory = entry.path
                                    }
                                },
                                onSelect = { selectedPath = entry.path; selectionError = null },
                                canSelect = !selectDirectory,
                                selected = selectedPath == entry.path
                            )
                        }
                    }
                    if (selectDirectory) {
                        Text("Folder tujuan: " + currentDirectory.ifBlank { "(root arsip)" }, color = EmeraldAccent)
                    } else if (selectedPath != null) {
                        Text("Target: " + selectedPath.orEmpty(), color = EmeraldAccent)
                    }
                    selectionError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                } else {
                    Text(
                        "Pilih file RPF untuk menampilkan folder dan file di dalamnya.",
                        color = TextSecondary
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !loading && error == null && result != null && (selectDirectory || selectedPath != null),
                onClick = {
                    val target = if (selectDirectory) currentDirectory else selectedPath.orEmpty()
                    val paths = runCatching {
                        RpfTargetPath.buildOivArchivePath(rootTargetPath, nestedArchives) to
                            RpfTargetPath.buildTargetPath(target)
                    }
                    paths.onSuccess { (archive, path) -> onSelect(archive, path) }
                        .onFailure { selectionError = it.message ?: "Jalur target tidak valid." }
                }
            ) { Text(if (selectDirectory) "Pilih folder ini" else "Gunakan target") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
    )
}

@Composable
private fun RpfTargetEntryRow(
    entry: RpfTargetEntry,
    onOpen: () -> Unit,
    onSelect: () -> Unit,
    canSelect: Boolean,
    selected: Boolean
) {
    Surface(
        color = SurfaceLevel2,
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, if (selected) EmeraldAccent else HairlineBorder)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    entry.name,
                    color = TextPrimary,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1
                )
                val type = when {
                    entry.isEncrypted -> "Terenkripsi • hanya jalur target"
                    entry.isNestedArchive -> "Nested RPF"
                    entry.isDirectory -> "Folder"
                    else -> "${entry.kind.name} • ${formatSize(entry.sizeBytes)}"
                }
                Text(type, color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                else -> Unit
            }
            when {
                entry.isDirectory -> TextButton(onClick = onOpen) { Text("Buka") }
                entry.isNestedArchive && !entry.isEncrypted -> {
                    TextButton(onClick = onOpen) { Text("Buka RPF") }
                    if (canSelect) TextButton(onClick = onSelect) { Text(if (selected) "Dipilih" else "Pilih") }
                }
                canSelect -> TextButton(onClick = onSelect) { Text(if (selected) "Dipilih" else "Pilih") }
                entry.isEncrypted -> Text("Terkunci", color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

private fun formatSize(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> "${"%.1f".format(bytes / (1024.0 * 1024.0))} MB"
    bytes >= 1024L -> "${"%.1f".format(bytes / 1024.0)} KB"
    else -> "$bytes B"
}
