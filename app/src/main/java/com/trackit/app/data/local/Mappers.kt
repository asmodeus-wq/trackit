package com.trackit.app.data.local

import com.trackit.app.domain.model.TrackitEntry
import com.trackit.app.domain.model.TrackitProject
import com.trackit.app.domain.model.TrackitReflection

fun EntryEntity.toDomain() = TrackitEntry(
    id = id,
    projectId = projectId,
    title = title,
    notes = notes,
    minutes = minutes,
    startedAt = startedAt,
    createdAt = createdAt,
    tags = tagsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
)

fun TrackitEntry.toEntity() = EntryEntity(
    id = id,
    projectId = projectId,
    title = title,
    notes = notes,
    minutes = minutes.coerceAtLeast(0),
    startedAt = startedAt,
    createdAt = createdAt,
    tagsCsv = tags.joinToString(",")
)

fun ProjectEntity.toDomain() = TrackitProject(id, name, area, goalMinutes, isArchived, createdAt)

fun TrackitProject.toEntity() = ProjectEntity(id, name, area, goalMinutes.coerceAtLeast(0), isArchived, createdAt)

fun ReflectionEntity.toDomain() = TrackitReflection(id, body, area, createdAt)

fun TrackitReflection.toEntity() = ReflectionEntity(id, body, area, createdAt)
