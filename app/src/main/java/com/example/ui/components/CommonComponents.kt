package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.OivActionType
import com.example.data.OivPresets
import com.example.data.OivProjectEntity
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CodeBackground
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SurfaceLevel2
import com.example.ui.theme.SyntaxAttr
import com.example.ui.theme.SyntaxComment
import com.example.ui.theme.SyntaxKeyword
import com.example.ui.theme.SyntaxPunctuation
import com.example.ui.theme.SyntaxString
import com.example.ui.theme.SyntaxTag
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletContainer
import com.example.ui.theme.VioletTag
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun rememberLocalBitmap(path: String?): Bitmap? {
    var bitmap by remember(path) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(path) {
        bitmap = withContext(Dispatchers.IO) {
            if (path.isNullOrBlank()) return@withContext null
            val file = File(path)
            if (!file.exists()) return@withContext null
            runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
        }
    }
    return bitmap
}

@Composable
fun ProjectIconBox(
    iconPath: String?,
    iconBgHex: String,
    projectName: String,
    sizeDp: Int = 52,
    modifier: Modifier = Modifier
) {
    val bmp = rememberLocalBitmap(iconPath)
    val bgColor = remember(iconBgHex) { Color(OivPresets.hexToArgbLong(iconBgHex, 0xFF10D876L)) }
    val isLightBg = remember(bgColor) {
        val luminance = (0.299f * bgColor.red + 0.587f * bgColor.green + 0.114f * bgColor.blue)
        luminance > 0.62f
    }

    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Ikon paket $projectName",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(sizeDp.dp)
            )
        } else {
            val initials = projectName.trim()
                .split(Regex("\\s+"))
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.take(1).uppercase() }
                .ifBlank { "V" }
            Text(
                text = initials,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (isLightBg) Color(0xFF0D1117) else Color.White
            )
        }
    }
}

@Composable
fun OpenIvHeaderPreview(
    project: OivProjectEntity,
    modifier: Modifier = Modifier
) {
    val headerBg = remember(project.headerBgHex) {
        Color(OivPresets.hexToArgbLong(project.headerBgHex, 0xFF141A22L))
    }
    val headerTextColor = if (project.useBlackText) Color(0xFF111827) else Color(0xFFF8FAFC)
    val headerSubText = headerTextColor.copy(alpha = 0.72f)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, HairlineBorder),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column {
            // Mock OpenIV Window Title Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0B0F15))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Inventory2,
                        contentDescription = null,
                        tint = EmeraldAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "OpenIV — Package Installer",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                Text(
                    text = "v2.2 • ${project.target.ifBlank { "Five" }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldAccent
                )
            }

            // Live OpenIV Banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerBg)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProjectIconBox(
                    iconPath = project.iconPath,
                    iconBgHex = project.iconBgHex,
                    projectName = project.name,
                    sizeDp = 56
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = project.name.ifBlank { "Nama Paket Mod" },
                        style = MaterialTheme.typography.titleMedium,
                        color = headerTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "v${project.versionMajor}.${project.versionMinor} ${project.versionTag} • oleh ${project.authorName.ifBlank { "Modder" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = headerSubText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = project.description.ifBlank { "Deskripsi installer akan tampil di sini…" },
                        style = MaterialTheme.typography.bodySmall,
                        color = headerSubText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun ActionTypeBadge(
    type: OivActionType,
    modifier: Modifier = Modifier
) {
    val (bg, fg, icon, shortLabel) = when (type) {
        OivActionType.ADD_FILE -> Quad(EmeraldContainer, EmeraldAccent, Icons.Rounded.NoteAdd, "ADD")
        OivActionType.DELETE_FILE -> Quad(CrimsonContainer, CrimsonDanger, Icons.Rounded.DeleteOutline, "DEL")
        OivActionType.XML_EDIT -> Quad(CyanContainer, ElectricCyan, Icons.Rounded.Code, "XML")
        OivActionType.TEXT_INSERT -> Quad(VioletContainer, VioletTag, Icons.Rounded.Description, "TXT")
        OivActionType.RPF_ARCHIVE -> Quad(AmberContainer, AmberGold, Icons.Rounded.Archive, "RPF")
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(13.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = shortLabel,
            style = MaterialTheme.typography.labelSmall,
            color = fg
        )
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun StatusPill(
    text: String,
    isError: Boolean = false,
    isWarning: Boolean = false,
    modifier: Modifier = Modifier
) {
    val (bg, fg, icon) = when {
        isError -> Triple(CrimsonContainer, CrimsonDanger, Icons.Rounded.ErrorOutline)
        isWarning -> Triple(AmberContainer, AmberGold, Icons.Rounded.WarningAmber)
        else -> Triple(EmeraldContainer, EmeraldAccent, Icons.Rounded.CheckCircle)
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = fg
        )
    }
}

@Composable
fun StatTile(
    value: String,
    label: String,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = SurfaceLevel2.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, HairlineBorder.copy(alpha = 0.8f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

fun highlightXml(xml: String): AnnotatedString = buildAnnotatedString {
    append(xml)
    addStyle(SpanStyle(color = TextPrimary, fontFamily = JetBrainsMonoFontFamily), 0, xml.length)

    // XML comments
    Regex("<!--[\\s\\S]*?-->").findAll(xml).forEach { m ->
        addStyle(SpanStyle(color = SyntaxComment), m.range.first, m.range.last + 1)
    }

    // CDATA blocks
    Regex("<!\\[CDATA\\[[\\s\\S]*?\\]\\]>").findAll(xml).forEach { m ->
        addStyle(SpanStyle(color = SyntaxKeyword), m.range.first, m.range.first + 9)
        addStyle(SpanStyle(color = SyntaxString), m.range.first + 9, m.range.last - 2)
        addStyle(SpanStyle(color = SyntaxKeyword), m.range.last - 2, m.range.last + 1)
    }

    // Processing instruction
    Regex("<\\?[\\s\\S]*?\\?>").findAll(xml).forEach { m ->
        addStyle(SpanStyle(color = SyntaxKeyword), m.range.first, m.range.last + 1)
    }

    // Tag names
    Regex("</?([A-Za-z0-9_:-]+)").findAll(xml).forEach { m ->
        addStyle(SpanStyle(color = SyntaxPunctuation), m.range.first, m.groups[1]!!.range.first)
        addStyle(SpanStyle(color = SyntaxTag, fontWeight = FontWeight.Medium), m.groups[1]!!.range.first, m.groups[1]!!.range.last + 1)
    }

    // Closing brackets
    Regex("/?>").findAll(xml).forEach { m ->
        addStyle(SpanStyle(color = SyntaxPunctuation), m.range.first, m.range.last + 1)
    }

    // Attributes & quoted values
    Regex("\\s([A-Za-z0-9_:-]+)=\"([^\"]*)\"").findAll(xml).forEach { m ->
        val attr = m.groups[1]
        val value = m.groups[2]
        if (attr != null) {
            addStyle(SpanStyle(color = SyntaxAttr), attr.range.first, attr.range.last + 1)
        }
        if (value != null) {
            addStyle(SpanStyle(color = SyntaxString), value.range.first - 1, value.range.last + 2)
        }
    }
}

@Composable
fun CodeContainer(
    xml: String,
    modifier: Modifier = Modifier
) {
    val highlighted = remember(xml) { highlightXml(xml) }
    val lines = remember(xml) { xml.lines() }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = CodeBackground,
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Row(modifier = Modifier.padding(vertical = 12.dp)) {
            Column(
                modifier = Modifier
                    .padding(start = 12.dp, end = 10.dp),
                horizontalAlignment = Alignment.End
            ) {
                lines.indices.forEach { idx ->
                    Text(
                        text = (idx + 1).toString(),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            color = SyntaxComment
                        )
                    )
                }
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height((lines.size * 16).dp)
                    .background(HairlineBorder.copy(alpha = 0.6f))
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = highlighted,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = JetBrainsMonoFontFamily
                ),
                softWrap = false,
                modifier = Modifier.padding(end = 16.dp)
            )
        }
    }
}
