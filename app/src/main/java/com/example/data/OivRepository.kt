package com.example.data

import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.flow.Flow

class OivRepository(
    private val dao: OivDao,
    val fileStorage: OivFileStorage,
    private val packager: OivPackager
) {
    val projectSummaries: Flow<List<OivProjectSummary>> = dao.observeProjectSummaries()
    val totalActions: Flow<Int> = dao.observeTotalActions()
    val totalBuilds: Flow<Int> = dao.observeTotalBuilds()

    fun observeProject(projectId: Long): Flow<OivProjectEntity?> = dao.observeProject(projectId)
    fun observeActions(projectId: Long): Flow<List<OivActionEntity>> = dao.observeActions(projectId)
    fun observeBuildHistory(projectId: Long): Flow<List<OivBuildHistoryEntity>> =
        dao.observeBuildHistory(projectId)

    suspend fun createProjectFromTemplate(template: OivTemplate): Long {
        val now = System.currentTimeMillis()
        val project = when (template) {
            OivTemplate.ADDON_VEHICLE -> OivProjectEntity(
                name = "Add-on Kendaraan Baru",
                versionMajor = 1,
                versionMinor = 0,
                versionTag = "Stable",
                authorName = "Creator GTA5",
                description = "Paket installer otomatis untuk menambahkan kendaraan Add-on ke folder dlcpacks dan mendaftarkannya di dlclist.xml.",
                largeDescription = "Cara pemasangan:\n1. Pastikan OpenIV ASI Loader dan OpenIV.asi aktif.\n2. Pilih folder 'mods' saat diminta.\n3. Restart GTA V dan spawn kendaraan lewat trainer.",
                headerBgHex = "#0D2B1D",
                iconBgHex = "#10D876",
                createdAt = now,
                updatedAt = now
            )

            OivTemplate.REPLACE_RPF -> OivProjectEntity(
                name = "Mod Tekstur & Model RPF",
                versionMajor = 1,
                versionMinor = 0,
                versionTag = "Stable",
                authorName = "Creator GTA5",
                description = "Mengganti file model (.yft), tekstur (.ytd), atau handling (.meta) langsung di dalam mods\\update\\update.rpf.",
                headerBgHex = "#0F1E3A",
                iconBgHex = "#38BDF8",
                createdAt = now,
                updatedAt = now
            )

            OivTemplate.DLCLIST_MOD -> OivProjectEntity(
                name = "Injeksi Entri DLCList",
                versionMajor = 1,
                versionMinor = 0,
                versionTag = "Stable",
                authorName = "Creator GTA5",
                description = "Menambahkan baris item DLC baru ke common\\data\\dlclist.xml secara aman melalui OpenIV Package Installer.",
                headerBgHex = "#33220A",
                iconBgHex = "#FFB020",
                createdAt = now,
                updatedAt = now
            )

            OivTemplate.BLANK -> OivProjectEntity(
                name = "Paket OIV Baru",
                versionMajor = 1,
                versionMinor = 0,
                versionTag = "Stable",
                authorName = "Modder",
                description = "Deskripsi singkat mod GTA V Anda.",
                headerBgHex = "#141A22",
                iconBgHex = "#10D876",
                createdAt = now,
                updatedAt = now
            )
        }

        val projectId = dao.insertProject(project)

        val starterActions = when (template) {
            OivTemplate.ADDON_VEHICLE -> listOf(
                OivActionEntity(
                    projectId = projectId,
                    sortOrder = 0,
                    actionType = OivActionType.ADD_FILE.name,
                    archivePath = "",
                    sourceZipPath = "dlcpacks\\my_addon\\dlc.rpf",
                    targetPath = "mods\\update\\x64\\dlcpacks\\my_addon\\dlc.rpf",
                    note = "Pilih file dlc.rpf dari perangkat Anda"
                ),
                OivActionEntity(
                    projectId = projectId,
                    sortOrder = 1,
                    actionType = OivActionType.XML_EDIT.name,
                    archivePath = "mods\\update\\update.rpf",
                    createArchiveIfNotExist = true,
                    targetPath = "common\\data\\dlclist.xml",
                    xmlOperation = XmlEditOperation.ADD.xmlName,
                    xmlXPath = "/SMandatoryPacksData/Paths",
                    xmlAppend = "Last",
                    payload = "<Item>dlcpacks:/my_addon/</Item>",
                    note = "Daftarkan DLC ke dlclist.xml"
                )
            )

            OivTemplate.REPLACE_RPF -> listOf(
                OivActionEntity(
                    projectId = projectId,
                    sortOrder = 0,
                    actionType = OivActionType.ADD_FILE.name,
                    archivePath = "mods\\update\\update.rpf",
                    createArchiveIfNotExist = true,
                    sourceZipPath = "handling.meta",
                    targetPath = "common\\data\\handling.meta",
                    note = "Pilih file handling.meta pengganti"
                )
            )

            OivTemplate.DLCLIST_MOD -> listOf(
                OivActionEntity(
                    projectId = projectId,
                    sortOrder = 0,
                    actionType = OivActionType.XML_EDIT.name,
                    archivePath = "mods\\update\\update.rpf",
                    createArchiveIfNotExist = true,
                    targetPath = "common\\data\\dlclist.xml",
                    xmlOperation = XmlEditOperation.ADD.xmlName,
                    xmlXPath = "/SMandatoryPacksData/Paths",
                    xmlAppend = "Last",
                    payload = "<Item>dlcpacks:/nama_mod/</Item>",
                    note = "Ubah nama_mod sesuai folder dlcpacks"
                )
            )

            OivTemplate.BLANK -> emptyList()
        }

        if (starterActions.isNotEmpty()) {
            dao.insertActions(starterActions)
        }
        return projectId
    }

    suspend fun saveProject(project: OivProjectEntity) {
        dao.updateProject(project.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteProject(projectId: Long) {
        dao.deleteProjectById(projectId)
        fileStorage.deleteProjectFiles(projectId)
    }

    suspend fun duplicateProject(projectId: Long): Long? {
        val original = dao.getProject(projectId) ?: return null
        val actions = dao.getActions(projectId)
        val now = System.currentTimeMillis()
        val newId = dao.insertProject(
            original.copy(
                id = 0,
                guid = OivPresets.randomGuid(),
                name = "${original.name} (Salinan)",
                iconPath = null,
                createdAt = now,
                updatedAt = now
            )
        )
        val copiedIcon = fileStorage.duplicateProjectAssets(projectId, newId, original.iconPath)
        if (copiedIcon != null) {
            dao.getProject(newId)?.let { dao.updateProject(it.copy(iconPath = copiedIcon)) }
        }
        if (actions.isNotEmpty()) {
            val copiedActions = actions.map { action ->
                action.copy(
                    id = 0,
                    projectId = newId,
                    localFilePath = fileStorage.copyLocalContentFileForDuplicate(newId, action.localFilePath)
                )
            }
            dao.insertActions(copiedActions)
        }
        return newId
    }

    suspend fun saveAction(projectId: Long, action: OivActionEntity): Long {
        val id = if (action.id == 0L) {
            val nextOrder = dao.getMaxSortOrder(projectId) + 1
            dao.insertAction(action.copy(projectId = projectId, sortOrder = nextOrder))
        } else {
            dao.updateAction(action.copy(projectId = projectId))
            action.id
        }
        dao.touchProject(projectId)
        return id
    }

    suspend fun deleteAction(projectId: Long, action: OivActionEntity) {
        dao.deleteActionById(action.id)
        if (!action.localFilePath.isNullOrBlank()) {
            fileStorage.deleteFileQuietly(action.localFilePath)
        }
        dao.touchProject(projectId)
    }

    suspend fun moveAction(projectId: Long, actionId: Long, moveUp: Boolean) {
        val list = dao.getActions(projectId).toMutableList()
        val idx = list.indexOfFirst { it.id == actionId }
        if (idx == -1) return
        val swapIdx = if (moveUp) idx - 1 else idx + 1
        if (swapIdx !in list.indices) return
        val temp = list[idx]
        list[idx] = list[swapIdx]
        list[swapIdx] = temp
        list.forEachIndexed { index, item ->
            dao.updateAction(item.copy(sortOrder = index))
        }
        dao.touchProject(projectId)
    }

    suspend fun importProjectIcon(projectId: Long, uri: Uri): String? {
        val path = fileStorage.importAndScaleIcon(projectId, uri) ?: return null
        val current = dao.getProject(projectId) ?: return path
        dao.updateProject(current.copy(iconPath = path, updatedAt = System.currentTimeMillis()))
        return path
    }

    suspend fun clearProjectIcon(projectId: Long) {
        val current = dao.getProject(projectId) ?: return
        fileStorage.deleteFileQuietly(current.iconPath)
        dao.updateProject(current.copy(iconPath = null, updatedAt = System.currentTimeMillis()))
    }

    suspend fun importContentFile(projectId: Long, uri: Uri): ImportedContentFile? =
        fileStorage.importContentFile(projectId, uri)

    suspend fun buildOivPackage(projectId: Long): Result<OivBuildOutcome> {
        val project = dao.getProject(projectId)
            ?: return Result.failure(IllegalStateException("Proyek tidak ditemukan."))
        val actions = dao.getActions(projectId)
        val result = packager.buildPackage(project, actions)
        result.onSuccess { outcome ->
            dao.insertBuildHistory(
                OivBuildHistoryEntity(
                    projectId = projectId,
                    fileName = outcome.fileName,
                    filePath = outcome.outputPath,
                    sizeBytes = outcome.sizeBytes,
                    entryCount = outcome.entryCount,
                    sha256 = outcome.sha256
                )
            )
            dao.touchProject(projectId)
        }
        return result
    }

    fun createShareIntent(filePath: String, fileName: String): Intent? =
        packager.createShareIntent(filePath, fileName)

    suspend fun exportFileToUri(localPath: String, uri: Uri): Boolean =
        fileStorage.copyFileToUri(localPath, uri)

    suspend fun exportXmlToUri(project: OivProjectEntity, actions: List<OivActionEntity>, uri: Uri): Boolean {
        val xml = OivXmlGenerator.generateAssemblyXml(project, actions)
        return fileStorage.writeTextToUri(xml, uri)
    }
}
