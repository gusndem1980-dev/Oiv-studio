package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.OivViewModel
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OivStudioTheme

class MainActivity : ComponentActivity() {

    private val viewModel: OivViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OivStudioTheme {
                val activeProjectId by viewModel.activeProjectId.collectAsStateWithLifecycle()
                val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
                val homeState by viewModel.homeState.collectAsStateWithLifecycle()
                val editorState by viewModel.editorState.collectAsStateWithLifecycle()

                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(Unit) {
                    viewModel.events.collect { message ->
                        snackbarHostState.showSnackbar(message)
                    }
                }

                Crossfade(targetState = activeProjectId != null, label = "root_screen") { inEditor ->
                    if (!inEditor) {
                        Scaffold(
                            modifier = Modifier.fillMaxSize(),
                            containerColor = ObsidianBg,
                            snackbarHost = { SnackbarHost(snackbarHostState) }
                        ) { innerPadding ->
                            HomeScreen(
                                state = homeState,
                                onSearchChange = viewModel::updateSearchQuery,
                                onCreateFromTemplate = viewModel::createProject,
                                onOpenProject = { id -> viewModel.openProject(id) },
                                onDuplicateProject = viewModel::duplicateProject,
                                onDeleteProject = viewModel::deleteProject,
                                contentPadding = innerPadding
                            )
                        }
                    } else {
                        EditorScreen(
                            state = editorState,
                            activeTab = activeTab,
                            snackbarHostState = snackbarHostState,
                            onBack = viewModel::closeProject,
                            onSelectTab = viewModel::selectTab,
                            onUpdateProject = viewModel::updateProjectDraft,
                            onRandomizeGuid = viewModel::randomizeGuid,
                            onPickIconUri = viewModel::importProjectIcon,
                            onClearIcon = viewModel::clearProjectIcon,
                            onImportContentFile = viewModel::importContentFileForSheet,
                            onBrowseRpfTarget = viewModel::browseRpfTarget,
                            onSaveAction = viewModel::saveAction,
                            onDeleteAction = viewModel::deleteAction,
                            onMoveAction = viewModel::moveAction,
                            onBuildOiv = viewModel::buildOivPackage,
                            onCreateShareIntent = viewModel::createShareIntent,
                            onSaveBuiltFileToUri = viewModel::exportBuiltFileToUri,
                            onExportXmlToUri = viewModel::exportXmlToUri,
                            onNotify = viewModel::notifyMessage
                        )
                    }
                }
            }
        }
    }
}
