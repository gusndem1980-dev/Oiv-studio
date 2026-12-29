package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ImportedContentFile
import com.example.data.OivActionEntity
import com.example.data.OivArchiveEntry
import com.example.data.OivBuildHistoryEntity
import com.example.data.OivBuildOutcome
import com.example.data.OivDatabase
import com.example.data.OivFileStorage
import com.example.data.OivPackager
import com.example.data.OivPresets
import com.example.data.OivProjectEntity
import com.example.data.OivProjectSummary
import com.example.data.OivRepository
import com.example.data.OivTemplate
import com.example.data.OivValidationIssue
import com.example.data.OivXmlGenerator
import com.example.rpf.RpfTargetBrowseResult
import com.example.rpf.RpfTargetExplorerEngine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class EditorTab(val label: String) {
    INFO("Info"),
    CONTENT("Konten"),
    XML("XML"),
    EXPORT("Ekspor")
}

data class HomeUiState(
    val projects: List<OivProjectSummary> = emptyList(),
    val searchQuery: String = "",
    val totalProjects: Int = 0,
    val totalActions: Int = 0,
    val totalBuilds: Int = 0
)

data class EditorUiState(
    val project: OivProjectEntity? = null,
    val actions: List<OivActionEntity> = emptyList(),
    val buildHistory: List<OivBuildHistoryEntity> = emptyList(),
    val generatedXml: String = "",
    val validationIssues: List<OivValidationIssue> = emptyList(),
    val archiveTree: List<OivArchiveEntry> = emptyList(),
    val isBuilding: Boolean = false,
    val isImportingFile: Boolean = false,
    val lastBuildOutcome: OivBuildOutcome? = null,
    val buildError: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class OivViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = OivDatabase.getInstance(application).oivDao()
    private val fileStorage = OivFileStorage(application)
    private val packager = OivPackager(application, fileStorage)
    private val rpfTargetExplorer = RpfTargetExplorerEngine(application.contentResolver, application.cacheDir)
    private val repository = OivRepository(dao, fileStorage, packager)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeProjectId = MutableStateFlow<Long?>(null)
    val activeProjectId: StateFlow<Long?> = _activeProjectId.asStateFlow()

    private val _activeTab = MutableStateFlow(EditorTab.INFO)
    val activeTab: StateFlow<EditorTab> = _activeTab.asStateFlow()

    private val _draftProject = MutableStateFlow<OivProjectEntity?>(null)
    private val _isBuilding = MutableStateFlow(false)
    private val _isImportingFile = MutableStateFlow(false)
    private val _lastBuildOutcome = MutableStateFlow<OivBuildOutcome?>(null)
    private val _buildError = MutableStateFlow<String?>(null)

    private val _events = MutableSharedFlow<String>()
    val events: SharedFlow<String> = _events.asSharedFlow()

    private var saveDraftJob: Job? = null

    val homeState: StateFlow<HomeUiState> = combine(
        repository.projectSummaries,
        _searchQuery,
        repository.totalActions,
        repository.totalBuilds
    ) { summaries, query, totalActions, totalBuilds ->
        val filtered = if (query.isBlank()) {
            summaries
        } else {
            val q = query.trim().lowercase()
            summaries.filter {
                it.name.lowercase().contains(q) || it.authorName.lowercase().contains(q)
            }
        }
        HomeUiState(
            projects = filtered,
            searchQuery = query,
            totalProjects = summaries.size,
            totalActions = totalActions,
            totalBuilds = totalBuilds
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    private val observedDbProject = _activeProjectId.flatMapLatest { id ->
        if (id == null) flowOf(null) else repository.observeProject(id)
    }

    private val observedActions = _activeProjectId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repository.observeActions(id)
    }

    private val observedHistory = _activeProjectId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repository.observeBuildHistory(id)
    }

    val editorState: StateFlow<EditorUiState> = combine(
        combine(_draftProject, observedDbProject) { draft, db ->
            if (draft != null && db != null && draft.id == db.id) {
                draft.copy(iconPath = db.iconPath)
            } else {
                db
            }
        },
        observedActions,
        observedHistory,
        _isBuilding,
        _isImportingFile
    ) { project, actions, history, building, importing ->
        val xml = if (project != null) {
            OivXmlGenerator.generateAssemblyXml(project, actions)
        } else ""
        val issues = if (project != null) {
            OivXmlGenerator.validate(project, actions) { fileStorage.fileExists(it) }
        } else emptyList()
        val tree = if (project != null) {
            OivXmlGenerator.buildArchiveTree(
                project = project,
                actions = actions,
                fileExists = { fileStorage.fileExists(it) },
                fileSize = { fileStorage.fileSize(it) }
            )
        } else emptyList()
        EditorUiState(
            project = project,
            actions = actions,
            buildHistory = history,
            generatedXml = xml,
            validationIssues = issues,
            archiveTree = tree,
            isBuilding = building,
            isImportingFile = importing,
            lastBuildOutcome = _lastBuildOutcome.value,
            buildError = _buildError.value
        )
    }.combine(combine(_lastBuildOutcome, _buildError) { o, e -> o to e }) { state, (outcome, error) ->
        state.copy(lastBuildOutcome = outcome, buildError = error)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = EditorUiState()
    )

    init {
        viewModelScope.launch {
            observedDbProject.collect { db ->
                val current = _draftProject.value
                if (db != null && (current == null || current.id != db.id)) {
                    _draftProject.value = db
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun openProject(projectId: Long, initialTab: EditorTab = EditorTab.INFO) {
        flushDraftNow()
        _draftProject.value = null
        _lastBuildOutcome.value = null
        _buildError.value = null
        _activeTab.value = initialTab
        _activeProjectId.value = projectId
    }

    fun closeProject() {
        flushDraftNow()
        _activeProjectId.value = null
        _draftProject.value = null
        _lastBuildOutcome.value = null
        _buildError.value = null
    }

    fun selectTab(tab: EditorTab) {
        if (_activeTab.value == EditorTab.INFO && tab != EditorTab.INFO) {
            flushDraftNow()
        }
        _activeTab.value = tab
    }

    fun createProject(template: OivTemplate) {
        viewModelScope.launch {
            val newId = repository.createProjectFromTemplate(template)
            openProject(newId, if (template == OivTemplate.BLANK) EditorTab.INFO else EditorTab.CONTENT)
            _events.emit("Proyek dibuat dari templat ${template.title}")
        }
    }

    fun duplicateProject(projectId: Long) {
        viewModelScope.launch {
            val duplicated = repository.duplicateProject(projectId)
            if (duplicated != null) {
                _events.emit("Proyek berhasil diduplikasi")
            }
        }
    }

    fun deleteProject(projectId: Long) {
        viewModelScope.launch {
            repository.deleteProject(projectId)
            if (_activeProjectId.value == projectId) {
                closeProject()
            }
            _events.emit("Proyek dihapus")
        }
    }

    fun updateProjectDraft(transform: (OivProjectEntity) -> OivProjectEntity) {
        val current = _draftProject.value ?: editorState.value.project ?: return
        val updated = transform(current)
        _draftProject.value = updated
        saveDraftJob?.cancel()
        saveDraftJob = viewModelScope.launch {
            delay(350)
            repository.saveProject(updated)
        }
    }

    fun randomizeGuid() {
        updateProjectDraft { it.copy(guid = OivPresets.randomGuid()) }
        viewModelScope.launch { _events.emit("GUID paket baru dibuat") }
    }

    private fun flushDraftNow() {
        val pending = _draftProject.value ?: return
        saveDraftJob?.cancel()
        viewModelScope.launch {
            repository.saveProject(pending)
        }
    }

    fun importProjectIcon(uri: Uri) {
        val projectId = _activeProjectId.value ?: return
        viewModelScope.launch {
            val path = repository.importProjectIcon(projectId, uri)
            if (path != null) {
                _draftProject.value = _draftProject.value?.copy(iconPath = path)
                _events.emit("Ikon paket (128×128 PNG) disimpan")
            } else {
                _events.emit("Gagal membaca gambar ikon")
            }
        }
    }

    fun clearProjectIcon() {
        val projectId = _activeProjectId.value ?: return
        viewModelScope.launch {
            repository.clearProjectIcon(projectId)
            _draftProject.value = _draftProject.value?.copy(iconPath = null)
            _events.emit("Ikon paket dihapus")
        }
    }

    suspend fun importContentFileForSheet(uri: Uri): ImportedContentFile? {
        val projectId = _activeProjectId.value ?: return null
        _isImportingFile.value = true
        return try {
            val imported = repository.importContentFile(projectId, uri)
            if (imported == null) {
                _events.emit("Gagal menyalin file dari perangkat")
            }
            imported
        } finally {
            _isImportingFile.value = false
        }
    }

    suspend fun browseRpfTarget(
        uri: Uri,
        nestedArchivePaths: List<String>,
        directoryPath: String
    ): Result<RpfTargetBrowseResult> = rpfTargetExplorer.browse(uri, nestedArchivePaths, directoryPath)

    private val actionSaveMutex = kotlinx.coroutines.sync.Mutex()

    fun saveAction(actions: List<OivActionEntity>) {
        val projectId = _activeProjectId.value ?: return
        viewModelScope.launch {
            actionSaveMutex.lock()
            try {
                actions.forEach { repository.saveAction(projectId, it) }
            } finally {
                actionSaveMutex.unlock()
            }
            _events.emit(if (actions.size == 1 && actions.first().id != 0L) "Aksi diperbarui" else "${actions.size} aksi ditambahkan")
        }
    }

    fun deleteAction(action: OivActionEntity) {
        val projectId = _activeProjectId.value ?: return
        viewModelScope.launch {
            repository.deleteAction(projectId, action)
            _events.emit("Aksi dihapus")
        }
    }

    fun moveAction(actionId: Long, moveUp: Boolean) {
        val projectId = _activeProjectId.value ?: return
        viewModelScope.launch {
            repository.moveAction(projectId, actionId, moveUp)
        }
    }

    fun buildOivPackage() {
        val projectId = _activeProjectId.value ?: return
        viewModelScope.launch {
            val pending = _draftProject.value
            if (pending != null) {
                saveDraftJob?.cancel()
                repository.saveProject(pending)
            }
            _isBuilding.value = true
            _buildError.value = null
            val result = repository.buildOivPackage(projectId)
            _isBuilding.value = false
            result.onSuccess { outcome ->
                _lastBuildOutcome.value = outcome
                _events.emit("Berhasil membangun ${outcome.fileName}")
            }.onFailure { err ->
                _buildError.value = err.message ?: "Terjadi kesalahan saat mengemas file .OIV"
                _events.emit("Gagal membangun paket .OIV")
            }
        }
    }

    fun createShareIntent(filePath: String, fileName: String): Intent? =
        repository.createShareIntent(filePath, fileName)

    fun exportBuiltFileToUri(localPath: String, destUri: Uri) {
        viewModelScope.launch {
            val ok = repository.exportFileToUri(localPath, destUri)
            _events.emit(
                if (ok) "File .OIV berhasil disimpan ke penyimpanan"
                else "Gagal menyimpan file .OIV"
            )
        }
    }

    fun exportXmlToUri(destUri: Uri) {
        val state = editorState.value
        val project = state.project ?: return
        viewModelScope.launch {
            val ok = repository.exportXmlToUri(project, state.actions, destUri)
            _events.emit(
                if (ok) "assembly.xml berhasil disimpan"
                else "Gagal menyimpan assembly.xml"
            )
        }
    }

    fun notifyMessage(msg: String) {
        viewModelScope.launch { _events.emit(msg) }
    }
}
