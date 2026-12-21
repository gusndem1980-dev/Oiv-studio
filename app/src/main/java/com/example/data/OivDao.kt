package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface OivDao {

    @Query(
        """
        SELECT p.id, p.guid, p.name, p.versionMajor, p.versionMinor, p.versionTag,
               p.target, p.authorName, p.headerBgHex, p.iconBgHex, p.iconPath, p.updatedAt,
               (SELECT COUNT(*) FROM oiv_actions a WHERE a.projectId = p.id) AS action_count,
               (SELECT COUNT(*) FROM oiv_build_history b WHERE b.projectId = p.id) AS build_count
        FROM oiv_projects p
        ORDER BY p.updatedAt DESC
        """
    )
    fun observeProjectSummaries(): Flow<List<OivProjectSummary>>

    @Query("SELECT * FROM oiv_projects WHERE id = :projectId LIMIT 1")
    fun observeProject(projectId: Long): Flow<OivProjectEntity?>

    @Query("SELECT * FROM oiv_projects WHERE id = :projectId LIMIT 1")
    suspend fun getProject(projectId: Long): OivProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: OivProjectEntity): Long

    @Update
    suspend fun updateProject(project: OivProjectEntity)

    @Query("UPDATE oiv_projects SET updatedAt = :timestamp WHERE id = :projectId")
    suspend fun touchProject(projectId: Long, timestamp: Long = System.currentTimeMillis())

    @Query("DELETE FROM oiv_projects WHERE id = :projectId")
    suspend fun deleteProjectById(projectId: Long)

    @Query("SELECT * FROM oiv_actions WHERE projectId = :projectId ORDER BY sortOrder ASC, id ASC")
    fun observeActions(projectId: Long): Flow<List<OivActionEntity>>

    @Query("SELECT * FROM oiv_actions WHERE projectId = :projectId ORDER BY sortOrder ASC, id ASC")
    suspend fun getActions(projectId: Long): List<OivActionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAction(action: OivActionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActions(actions: List<OivActionEntity>)

    @Update
    suspend fun updateAction(action: OivActionEntity)

    @Query("DELETE FROM oiv_actions WHERE id = :actionId")
    suspend fun deleteActionById(actionId: Long)

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM oiv_actions WHERE projectId = :projectId")
    suspend fun getMaxSortOrder(projectId: Long): Int

    @Query("SELECT * FROM oiv_build_history WHERE projectId = :projectId ORDER BY builtAt DESC LIMIT 15")
    fun observeBuildHistory(projectId: Long): Flow<List<OivBuildHistoryEntity>>

    @Query("SELECT COUNT(*) FROM oiv_build_history")
    fun observeTotalBuilds(): Flow<Int>

    @Query("SELECT COUNT(*) FROM oiv_actions")
    fun observeTotalActions(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBuildHistory(record: OivBuildHistoryEntity): Long
}
