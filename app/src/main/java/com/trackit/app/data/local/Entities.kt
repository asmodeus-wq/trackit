package com.trackit.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "entries")
data class EntryEntity(
    @PrimaryKey val id: String,
    val projectId: String?,
    val title: String,
    val notes: String,
    val minutes: Int,
    val startedAt: Long,
    val createdAt: Long,
    val tagsCsv: String
)

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val area: String,
    val goalMinutes: Int,
    val isArchived: Boolean,
    val createdAt: Long
)

@Entity(tableName = "reflections")
data class ReflectionEntity(
    @PrimaryKey val id: String,
    val body: String,
    val area: String,
    val createdAt: Long
)
