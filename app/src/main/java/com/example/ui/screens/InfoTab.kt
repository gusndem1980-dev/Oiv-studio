package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ColorSwatch
import com.example.data.OivPresets
import com.example.data.OivProjectEntity
import com.example.ui.components.OpenIvHeaderPreview
import com.example.ui.components.ProjectIconBox
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SurfaceLevel1
import com.example.ui.theme.SurfaceLevel2
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun InfoTab(
    project: OivProjectEntity,
    onUpdate: ((OivProjectEntity) -> OivProjectEntity) -> Unit,
    onRandomizeGuid: () -> Unit,
    onPickIconUri: (android.net.Uri) -> Unit,
    onClearIcon: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickIconUri(uri)
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Format Package OIV", color = TextPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("2.0", "2.1", "2.2").forEach { version ->
                            FilterChip(
                                selected = project.packageVersion == version,
                                onClick = { onUpdate { it.copy(packageVersion = version) } },
                                label = { Text(version) }
                            )
                        }
                    }
                }
            }
            // Live OpenIV Header Preview
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(
                        title = stringResource(R.string.info_preview_title),
                        subtitle = "Tampilan langsung header saat dibuka di OpenIV PC"
                    )
                    OpenIvHeaderPreview(project = project)
                }
            }

            // Package Icon Picker Card
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceLevel1,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProjectIconBox(
                            iconPath = project.iconPath,
                            iconBgHex = project.iconBgHex,
                            projectName = project.name,
                            sizeDp = 60
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ikon Paket (icon.png)",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = if (project.iconPath != null) {
                                    "Otomatis diubah ke 128×128 PNG"
                                } else {
                                    "Opsional • disimpan di root arsip .OIV"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        iconPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.testTag("pick_icon_button"),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.6f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldAccent),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Image,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (project.iconPath != null) {
                                            stringResource(R.string.info_change_icon)
                                        } else {
                                            stringResource(R.string.info_pick_icon)
                                        },
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                                if (project.iconPath != null) {
                                    IconButton(
                                        onClick = onClearIcon,
                                        modifier = Modifier.testTag("clear_icon_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = stringResource(R.string.info_clear_icon),
                                            tint = CrimsonDanger
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Identity Section
            item {
                FormCard(title = stringResource(R.string.info_section_identity)) {
                    StyledTextField(
                        value = project.name,
                        onValueChange = { v -> onUpdate { it.copy(name = v) } },
                        label = "Nama Paket Mod",
                        placeholder = "Contoh: Lamborghini Aventador Add-on",
                        modifier = Modifier.testTag("package_name_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StyledTextField(
                            value = project.guid,
                            onValueChange = { v -> onUpdate { it.copy(guid = v) } },
                            label = "GUID Paket",
                            placeholder = "{XXXXXXXX-XXXX-XXXX-XXXX-XXXXXXXXXXXX}",
                            isMono = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("package_guid_input")
                        )
                        IconButton(
                            onClick = onRandomizeGuid,
                            modifier = Modifier.testTag("randomize_guid_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = stringResource(R.string.info_random_guid),
                                tint = EmeraldAccent
                            )
                        }
                    }

                    // Version Major / Minor Steppers
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VersionStepper(
                            label = "Versi Mayor",
                            value = project.versionMajor,
                            onDecrement = {
                                if (project.versionMajor > 0) {
                                    onUpdate { it.copy(versionMajor = it.versionMajor - 1) }
                                }
                            },
                            onIncrement = {
                                onUpdate { it.copy(versionMajor = it.versionMajor + 1) }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        VersionStepper(
                            label = "Versi Minor",
                            value = project.versionMinor,
                            onDecrement = {
                                if (project.versionMinor > 0) {
                                    onUpdate { it.copy(versionMinor = it.versionMinor - 1) }
                                }
                            },
                            onIncrement = {
                                onUpdate { it.copy(versionMinor = it.versionMinor + 1) }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Version Tag Chips
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Tag Rilis",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OivPresets.versionTags.forEach { tag ->
                                val selected = project.versionTag.equals(tag, ignoreCase = true)
                                FilterChip(
                                    selected = selected,
                                    onClick = { onUpdate { it.copy(versionTag = tag) } },
                                    label = { Text(tag) },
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
                }
            }

            // Author & Links Section
            item {
                FormCard(title = stringResource(R.string.info_section_author)) {
                    StyledTextField(
                        value = project.authorName,
                        onValueChange = { v -> onUpdate { it.copy(authorName = v) } },
                        label = "Nama Penulis / Kreator",
                        placeholder = "Contoh: NusantaraMods",
                        modifier = Modifier.testTag("author_name_input")
                    )
                    StyledTextField(
                        value = project.authorWeb,
                        onValueChange = { v -> onUpdate { it.copy(authorWeb = v) } },
                        label = "Tautan Website (opsional)",
                        placeholder = "https://www.gta5-mods.com/...",
                        keyboardType = KeyboardType.Uri
                    )
                    StyledTextField(
                        value = project.authorActionLink,
                        onValueChange = { v -> onUpdate { it.copy(authorActionLink = v) } },
                        label = "Action Link / Discord (opsional)",
                        placeholder = "https://discord.gg/...",
                        keyboardType = KeyboardType.Uri
                    )
                    StyledTextField(
                        value = project.authorYouTube,
                        onValueChange = { v -> onUpdate { it.copy(authorYouTube = v) } },
                        label = "Kanal YouTube (opsional)",
                        placeholder = "https://youtube.com/@...",
                        keyboardType = KeyboardType.Uri
                    )
                }
            }

            // Descriptions & Licence Section
            item {
                FormCard(title = stringResource(R.string.info_section_desc)) {
                    StyledTextField(
                        value = project.description,
                        onValueChange = { v -> onUpdate { it.copy(description = v) } },
                        label = "Deskripsi Singkat",
                        placeholder = "Jelaskan fitur utama mod Anda…",
                        singleLine = false,
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.testTag("description_input")
                    )
                    StyledTextField(
                        value = project.largeDescription,
                        onValueChange = { v -> onUpdate { it.copy(largeDescription = v) } },
                        label = "Deskripsi Lengkap / Petunjuk (opsional)",
                        placeholder = "Instruksi instalasi, daftar fitur, atau changelog…",
                        singleLine = false,
                        minLines = 3,
                        maxLines = 6
                    )
                    StyledTextField(
                        value = project.licence,
                        onValueChange = { v -> onUpdate { it.copy(licence = v) } },
                        label = "Teks Lisensi (opsional)",
                        placeholder = "Dilarang mengunggah ulang tanpa izin kreator.",
                        singleLine = false,
                        minLines = 2,
                        maxLines = 4
                    )
                }
            }

            // Color Theme Section
            item {
                FormCard(title = stringResource(R.string.info_section_colors)) {
                    SwatchRow(
                        label = "Warna Header (${OivPresets.hexToOpenIvColor(project.headerBgHex)})",
                        swatches = OivPresets.headerColors,
                        selectedHex = project.headerBgHex,
                        onSelect = { hex -> onUpdate { it.copy(headerBgHex = hex) } }
                    )
                    SwatchRow(
                        label = "Warna Latar Ikon (${OivPresets.hexToOpenIvColor(project.iconBgHex)})",
                        swatches = OivPresets.iconColors,
                        selectedHex = project.iconBgHex,
                        onSelect = { hex -> onUpdate { it.copy(iconBgHex = hex) } }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Gunakan Teks Header Hitam",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Aktifkan bila warna header terang",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Switch(
                            checked = project.useBlackText,
                            onCheckedChange = { checked -> onUpdate { it.copy(useBlackText = checked) } },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF032112),
                                checkedTrackColor = EmeraldAccent,
                                uncheckedThumbColor = TextSecondary,
                                uncheckedTrackColor = SurfaceLevel2
                            )
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun FormCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceLevel1,
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = EmeraldAccent
            )
            content()
        }
    }
}

@Composable
fun StyledTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String = "",
    modifier: Modifier = Modifier,
    isMono: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = if (placeholder.isNotBlank()) {
            { Text(placeholder, color = TextTertiary) }
        } else null,
        modifier = modifier.fillMaxWidth(),
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        textStyle = if (isMono) {
            MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily)
        } else {
            MaterialTheme.typography.bodyMedium
        },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = SurfaceLevel2,
            unfocusedContainerColor = SurfaceLevel2,
            focusedBorderColor = EmeraldAccent,
            unfocusedBorderColor = HairlineBorder,
            focusedLabelColor = EmeraldAccent,
            unfocusedLabelColor = TextSecondary,
            cursorColor = EmeraldAccent
        )
    )
}

@Composable
private fun VersionStepper(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = SurfaceLevel2,
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onDecrement) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Kurangi $label",
                        tint = TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = value.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = EmeraldAccent
                )
                IconButton(onClick = onIncrement) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Tambah $label",
                        tint = TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SwatchRow(
    label: String,
    swatches: List<ColorSwatch>,
    selectedHex: String,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            swatches.forEach { swatch ->
                val color = Color(OivPresets.hexToArgbLong(swatch.hex))
                val isSelected = selectedHex.equals(swatch.hex, ignoreCase = true)
                val lum = 0.299f * color.red + 0.587f * color.green + 0.114f * color.blue
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) EmeraldAccent else HairlineBorder,
                            shape = CircleShape
                        )
                        .clickable { onSelect(swatch.hex) },
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Warna ${swatch.label} dipilih",
                            tint = if (lum > 0.6f) Color.Black else Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
