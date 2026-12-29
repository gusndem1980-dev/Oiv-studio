package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ImportedContentFile
import com.example.data.OivActionEntity
import com.example.data.OivProjectEntity
import com.example.rpf.RpfTargetBrowseResult
import com.example.ui.EditorTab
import com.example.ui.EditorUiState
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceLevel1
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    state: EditorUiState,
    activeTab: EditorTab,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onSelectTab: (EditorTab) -> Unit,
    onUpdateProject: ((OivProjectEntity) -> OivProjectEntity) -> Unit,
    onRandomizeGuid: () -> Unit,
    onPickIconUri: (Uri) -> Unit,
    onClearIcon: () -> Unit,
    onImportContentFile: suspend (Uri) -> ImportedContentFile?,
    onBrowseRpfTarget: suspend (Uri, List<String>, String) -> Result<RpfTargetBrowseResult>,
    onSaveAction: (List<OivActionEntity>) -> Unit,
    onDeleteAction: (OivActionEntity) -> Unit,
    onMoveAction: (Long, Boolean) -> Unit,
    onBuildOiv: () -> Unit,
    onCreateShareIntent: (String, String) -> Intent?,
    onSaveBuiltFileToUri: (String, Uri) -> Unit,
    onExportXmlToUri: (Uri) -> Unit,
    onNotify: (String) -> Unit
) {
    BackHandler { onBack() }

    var showActionSheet by remember { mutableStateOf(false) }
    var editingAction by remember { mutableStateOf<OivActionEntity?>(null) }

    val project = state.project

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        containerColor = ObsidianBg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = SurfaceLevel1,
                        titleContentColor = TextPrimary,
                        navigationIconContentColor = TextPrimary
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("editor_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.action_back)
                            )
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = project?.name?.ifBlank { "Paket OIV" } ?: "Memuat…",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (project != null) {
                                Text(
                                    text = "v${project.versionMajor}.${project.versionMinor} ${project.versionTag} • ${state.actions.size} aksi",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldAccent
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { onSelectTab(EditorTab.EXPORT) },
                            modifier = Modifier.testTag("quick_export_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Archive,
                                contentDescription = "Buka tab Ekspor",
                                tint = EmeraldAccent
                            )
                        }
                    }
                )
                HorizontalDivider(color = HairlineBorder, thickness = 1.dp)
            }
        },
        floatingActionButton = {
            if (activeTab == EditorTab.CONTENT && project != null) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingAction = null
                        showActionSheet = true
                    },
                    modifier = Modifier.testTag("add_action_fab"),
                    shape = RoundedCornerShape(16.dp),
                    containerColor = EmeraldAccent,
                    contentColor = Color(0xFF032112),
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.content_add_action)) }
                )
            }
        },
        bottomBar = {
            Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
                HorizontalDivider(color = HairlineBorder, thickness = 1.dp)
                NavigationBar(
                    containerColor = SurfaceLevel1,
                    contentColor = TextPrimary,
                    windowInsets = WindowInsets(0, 0, 0, 0)
                ) {
                    EditorTab.entries.forEach { tab ->
                        val selected = tab == activeTab
                        val icon = when (tab) {
                            EditorTab.INFO -> if (selected) Icons.Rounded.Tune else Icons.Outlined.Tune
                            EditorTab.CONTENT -> if (selected) Icons.Rounded.Layers else Icons.Outlined.Layers
                            EditorTab.XML -> if (selected) Icons.Rounded.Code else Icons.Outlined.Code
                            EditorTab.EXPORT -> if (selected) Icons.Rounded.Archive else Icons.Outlined.Archive
                        }
                        NavigationBarItem(
                            selected = selected,
                            onClick = { onSelectTab(tab) },
                            modifier = Modifier.testTag("tab_${tab.name.lowercase()}"),
                            icon = { Icon(imageVector = icon, contentDescription = tab.label) },
                            label = { Text(tab.label, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = EmeraldAccent,
                                selectedTextColor = EmeraldAccent,
                                indicatorColor = EmeraldContainer,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (project != null) {
                Crossfade(targetState = activeTab, label = "editor_tab") { tab ->
                    when (tab) {
                        EditorTab.INFO -> InfoTab(
                            project = project,
                            onUpdate = onUpdateProject,
                            onRandomizeGuid = onRandomizeGuid,
                            onPickIconUri = onPickIconUri,
                            onClearIcon = onClearIcon
                        )
                        EditorTab.CONTENT -> ContentTab(
                            actions = state.actions,
                            onAddClick = {
                                editingAction = null
                                showActionSheet = true
                            },
                            onEditClick = { action ->
                                editingAction = action
                                showActionSheet = true
                            },
                            onDeleteClick = onDeleteAction,
                            onMoveUp = { onMoveAction(it.id, true) },
                            onMoveDown = { onMoveAction(it.id, false) }
                        )
                        EditorTab.XML -> XmlTab(
                            xml = state.generatedXml,
                            issues = state.validationIssues,
                            onCopySuccess = { onNotify("assembly.xml disalin ke papan klip") },
                            onExportXmlToUri = onExportXmlToUri
                        )
                        EditorTab.EXPORT -> ExportTab(
                            project = project,
                            archiveTree = state.archiveTree,
                            issues = state.validationIssues,
                            buildHistory = state.buildHistory,
                            isBuilding = state.isBuilding,
                            lastOutcome = state.lastBuildOutcome,
                            buildError = state.buildError,
                            onBuildClick = onBuildOiv,
                            onCreateShareIntent = onCreateShareIntent,
                            onSaveBuiltFileToUri = onSaveBuiltFileToUri,
                            onNotify = onNotify
                        )
                    }
                }
            }
        }
    }

    if (showActionSheet && project != null) {
        ActionEditorSheet(
            projectId = project.id,
            initialAction = editingAction,
            isImportingFile = state.isImportingFile,
            onImportFile = onImportContentFile,
            onBrowseRpf = onBrowseRpfTarget,
            onSave = { action ->
                onSaveAction(action)
                showActionSheet = false
                editingAction = null
            },
            onDismiss = {
                showActionSheet = false
                editingAction = null
            }
        )
    }
}
