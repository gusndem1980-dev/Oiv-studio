package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.IssueSeverity
import com.example.data.OivArchiveEntry
import com.example.data.OivBuildHistoryEntity
import com.example.data.OivBuildOutcome
import com.example.data.OivPresets
import com.example.data.OivProjectEntity
import com.example.data.OivValidationIssue
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SurfaceLevel1
import com.example.ui.theme.SurfaceLevel2
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ExportTab(
    project: OivProjectEntity,
    archiveTree: List<OivArchiveEntry>,
    issues: List<OivValidationIssue>,
    buildHistory: List<OivBuildHistoryEntity>,
    isBuilding: Boolean,
    lastOutcome: OivBuildOutcome?,
    buildError: String?,
    onBuildClick: () -> Unit,
    onCreateShareIntent: (String, String) -> Intent?,
    onSaveBuiltFileToUri: (String, Uri) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var pendingSavePath by remember { mutableStateOf<String?>(null) }

    val saveOivLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val path = pendingSavePath
        pendingSavePath = null
        if (uri != null && path != null) {
            onSaveBuiltFileToUri(path, uri)
        }
    }

    val errorCount = issues.count { it.severity == IssueSeverity.ERROR }
    val warnCount = issues.count { it.severity == IssueSeverity.WARNING }
    val totalEstBytes = archiveTree.sumOf { it.sizeBytes }
    val suggestedName = "${OivPresets.sanitizeFileName(project.name)}_v${project.versionMajor}.${project.versionMinor}.oiv"

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Primary Build Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = SurfaceLevel1,
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(EmeraldContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Inventory2,
                                    contentDescription = null,
                                    tint = EmeraldAccent,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = suggestedName,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily
                                    ),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${archiveTree.size} entri • ~${OivPresets.formatBytes(totalEstBytes)} sebelum kompresi",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }

                        Button(
                            onClick = onBuildClick,
                            enabled = !isBuilding,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("build_oiv_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldAccent,
                                contentColor = Color(0xFF032112)
                            )
                        ) {
                            if (isBuilding) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.5.dp,
                                    color = Color(0xFF032112)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(stringResource(R.string.export_building))
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Archive,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.export_build_btn),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }

                        if (!buildError.isNullOrBlank()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CrimsonContainer)
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = CrimsonDanger,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(buildError, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                        }
                    }
                }
            }

            // Build Result Card
            if (lastOutcome != null) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = EmeraldContainer.copy(alpha = 0.38f),
                        border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.65f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Paket .OIV Siap Digunakan",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "${lastOutcome.fileName} • ${OivPresets.formatBytes(lastOutcome.sizeBytes)} • ${lastOutcome.entryCount} file",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                            Text(
                                text = "SHA-256: ${lastOutcome.sha256.take(24)}…",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldAccent
                            )
                            if (lastOutcome.missingContentCount > 0) {
                                Text(
                                    text = "Catatan: ${lastOutcome.missingContentCount} entri ADD belum memiliki file fisik sehingga tidak ikut dikemas.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AmberGold
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        pendingSavePath = lastOutcome.outputPath
                                        saveOivLauncher.launch(lastOutcome.fileName)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("save_oiv_button"),
                                    shape = RoundedCornerShape(11.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldAccent,
                                        contentColor = Color(0xFF032112)
                                    )
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Simpan", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val share = onCreateShareIntent(lastOutcome.outputPath, lastOutcome.fileName)
                                        if (share != null) {
                                            context.startActivity(Intent.createChooser(share, "Bagikan ${lastOutcome.fileName}"))
                                        } else {
                                            onNotify("File hasil build tidak ditemukan")
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("share_oiv_button"),
                                    shape = RoundedCornerShape(11.dp),
                                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan)
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.action_share))
                                }
                            }
                        }
                    }
                }
            }

            // Pre-flight Checklist
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceLevel1,
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SectionHeader(title = stringResource(R.string.export_checklist))
                        CheckRow("Nama paket terisi", project.name.isNotBlank())
                        CheckRow("Format GUID valid", project.guid.startsWith("{") && project.guid.endsWith("}"))
                        CheckRow("Ikon paket (icon.png) disertakan", archiveTree.any { it.kind == OivArchiveEntry.EntryKind.ICON }, optional = true)
                        CheckRow(
                            "Validasi assembly.xml ($errorCount error, $warnCount info)",
                            errorCount == 0
                        )
                    }
                }
            }

            // Archive Tree Preview
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceLevel1,
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SectionHeader(
                            title = stringResource(R.string.export_tree_title),
                            subtitle = "Isi nyata yang akan ditulis ke arsip ZIP"
                        )
                        archiveTree.forEach { entry ->
                            ArchiveEntryRow(entry)
                        }
                    }
                }
            }

            // Build History
            if (buildHistory.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = stringResource(R.string.export_history_title),
                        subtitle = "${buildHistory.size} build terakhir tersimpan lokal"
                    )
                }
                items(buildHistory, key = { it.id }) { record ->
                    BuildHistoryRow(
                        record = record,
                        onSave = {
                            pendingSavePath = record.filePath
                            saveOivLauncher.launch(record.fileName)
                        },
                        onShare = {
                            val share = onCreateShareIntent(record.filePath, record.fileName)
                            if (share != null) {
                                context.startActivity(Intent.createChooser(share, "Bagikan ${record.fileName}"))
                            } else {
                                onNotify("File build lama tidak ditemukan")
                            }
                        }
                    )
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun CheckRow(
    label: String,
    ok: Boolean,
    optional: Boolean = false
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = when {
                ok -> Icons.Rounded.CheckCircle
                optional -> Icons.Rounded.WarningAmber
                else -> Icons.Rounded.ErrorOutline
            },
            contentDescription = null,
            tint = when {
                ok -> EmeraldAccent
                optional -> TextTertiary
                else -> CrimsonDanger
            },
            modifier = Modifier.size(17.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (ok) TextPrimary else TextSecondary
        )
    }
}

@Composable
private fun ArchiveEntryRow(entry: OivArchiveEntry) {
    val (icon, tint) = when (entry.kind) {
        OivArchiveEntry.EntryKind.ASSEMBLY -> Icons.Rounded.Code to ElectricCyan
        OivArchiveEntry.EntryKind.ICON -> Icons.Rounded.Image to AmberGold
        OivArchiveEntry.EntryKind.CONTENT -> {
            if (entry.isMissing) Icons.Rounded.WarningAmber to AmberGold
            else Icons.Rounded.InsertDriveFile to EmeraldAccent
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(SurfaceLevel2)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(17.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = entry.path,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
            color = if (entry.isMissing) AmberGold else TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = if (entry.isMissing) "Kosong" else OivPresets.formatBytes(entry.sizeBytes),
            style = MaterialTheme.typography.labelSmall,
            color = if (entry.isMissing) AmberGold else TextSecondary
        )
    }
}

@Composable
private fun BuildHistoryRow(
    record: OivBuildHistoryEntity,
    onSave: () -> Unit,
    onShare: () -> Unit
) {
    val timeLabel = remember(record.builtAt) {
        SimpleDateFormat("dd MMM, HH:mm", Locale("id", "ID")).format(Date(record.builtAt))
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = SurfaceLevel1,
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CyanContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Archive,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = record.fileName,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Medium
                    ),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${OivPresets.formatBytes(record.sizeBytes)} • ${record.entryCount} file • $timeLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            IconButton(onClick = onSave) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = "Simpan ${record.fileName}",
                    tint = EmeraldAccent,
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(onClick = onShare) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = "Bagikan ${record.fileName}",
                    tint = ElectricCyan,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}
