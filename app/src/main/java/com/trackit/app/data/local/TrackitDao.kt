package com.trackit.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackitDao {
    @Query("SELECT * FROM entries ORDER BY startedAt DESC")
    fun observeEntries(): Flow<List<EntryEntity>>

    @Query("SELECT * FROM projects ORDER BY isArchived ASC, createdAt DESC")
    fun observeProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM reflections ORDER BY createdAt DESC")
    fun observeReflections(): Flow<List<ReflectionEntity>>

    @Query("SELECT * FROM entries ORDER BY startedAt DESC")
    suspend fun getEntries(): List<EntryEntity>

    @Query("SELECT * FROM projects ORDER BY createdAt DESC")
    suspend fun getProjects(): List<ProjectEntity>

    @Query("SELECT * FROM reflections ORDER BY createdAt DESC")
    suspend fun getReflections(): List<ReflectionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entry: EntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(project: ProjectEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReflection(reflection: ReflectionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntries(entries: List<EntryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProjects(projects: List<ProjectEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReflections(reflections: List<ReflectionEntity>)

    @Query("DELETE FROM entries")
    suspend fun clearEntries()

    @Query("DELETE FROM projects")
    suspend fun clearProjects()

    @Query("DELETE FROM reflections")
    suspend fun clearReflections()
}
