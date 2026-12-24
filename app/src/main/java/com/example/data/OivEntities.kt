package com.example.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "oiv_projects")
data class OivProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val guid: String = OivPresets.randomGuid(),
    val name: String,
    val versionMajor: Int = 1,
    val versionMinor: Int = 0,
    val versionTag: String = "Stable",
    val target: String = "Five",
    @ColumnInfo(defaultValue = "'2.2'") val packageVersion: String = "2.2",
    val authorName: String = "Modder",
    val authorWeb: String = "",
    val authorActionLink: String = "",
    val authorYouTube: String = "",
    val description: String = "",
    val largeDescription: String = "",
    val licence: String = "",
    val headerBgHex: String = "#141A22",
    val iconBgHex: String = "#10D876",
    val useBlackText: Boolean = false,
    val iconPath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "oiv_actions",
    foreignKeys = [
        ForeignKey(
            entity = OivProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class OivActionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val sortOrder: Int = 0,
    val actionType: String = OivActionType.ADD_FILE.name,
    /** Empty string means GTA V root directory; otherwise RPF path e.g. mods\update\update.rpf */
    val archivePath: String = "",
    val createArchiveIfNotExist: Boolean = true,
    /** Relative path inside the .oiv content/ folder for ADD_FILE */
    val sourceZipPath: String = "",
    /** Local internal app file path copied from SAF document picker */
    val localFilePath: String? = null,
    val fileSizeBytes: Long = 0L,
    /** Destination path inside GTA V or target RPF archive */
    val targetPath: String = "",
    /** XML operation (add/replace/remove), XPath, XML/text snippet */
    val xmlOperation: String = XmlEditOperation.ADD.xmlName,
    val xmlXPath: String = "/SMandatoryPacksData/Paths",
    val xmlAppend: String = "Last",
    val textWhere: String = "Before",
    val textAnchorLine: String = "</Paths>",
    val textCondition: String = "Mask",
    val payload: String = "",
    val note: String = ""
) {
    val typeEnum: OivActionType
        get() = runCatching { OivActionType.valueOf(actionType) }.getOrDefault(OivActionType.ADD_FILE)
}

@Entity(
    tableName = "oiv_build_history",
    foreignKeys = [
        ForeignKey(
            entity = OivProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class OivBuildHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val fileName: String,
    val filePath: String,
    val sizeBytes: Long,
    val entryCount: Int,
    val sha256: String,
    val builtAt: Long = System.currentTimeMillis()
)

data class OivProjectSummary(
    val id: Long,
    val guid: String,
    val name: String,
    val versionMajor: Int,
    val versionMinor: Int,
    val versionTag: String,
    val target: String,
    val authorName: String,
    val headerBgHex: String,
    val iconBgHex: String,
    val iconPath: String?,
    val updatedAt: Long,
    @ColumnInfo(name = "action_count") val actionCount: Int,
    @ColumnInfo(name = "build_count") val buildCount: Int
)
