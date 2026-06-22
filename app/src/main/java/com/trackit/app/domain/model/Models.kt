package com.trackit.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class TrackitEntry(
    val id: String,
    val projectId: String?,
    val title: String,
    val notes: String,
    val minutes: Int,
    val startedAt: Long,
    val createdAt: Long,
    val tags: List<String> = emptyList()
)

@Serializable
data class TrackitProject(
    val id: String,
    val name: String,
    val area: String,
    val goalMinutes: Int,
    val isArchived: Boolean,
    val createdAt: Long
)

@Serializable
data class TrackitReflection(
    val id: String,
    val body: String,
    val area: String,
    val createdAt: Long
)

@Serializable
data class TrackitBackup(
    val schemaVersion: Int = 1,
    val exportedAt: Long,
    val entries: List<TrackitEntry>,
    val projects: List<TrackitProject>,
    val reflections: List<TrackitReflection>,
    val preferences: TrackitPreferences
)

@Serializable
data class TrackitPreferences(
    val themeMode: ThemeMode = ThemeMode.System,
    val notificationsEnabled: Boolean = true,
    val reminderHour: Int = 19,
    val biometricEnabled: Boolean = false,
    val driveSyncEnabled: Boolean = false,
    val lastBackupAt: Long? = null,
    val signedInEmail: String? = null
)

enum class ThemeMode {
    System,
    Light,
    Dark
}

data class InsightSummary(
    val totalMinutes: Int,
    val todayMinutes: Int,
    val entryCount: Int,
    val activeProjects: Int,
    val currentStreak: Int,
    val bestArea: String?,
    val averageSessionMinutes: Int
)
