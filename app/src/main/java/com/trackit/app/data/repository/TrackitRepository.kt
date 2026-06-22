package com.trackit.app.data.repository

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.trackit.app.data.local.TrackitDao
import com.trackit.app.data.local.toDomain
import com.trackit.app.data.local.toEntity
import com.trackit.app.domain.model.InsightSummary
import com.trackit.app.domain.model.TrackitBackup
import com.trackit.app.domain.model.TrackitEntry
import com.trackit.app.domain.model.TrackitPreferences
import com.trackit.app.domain.model.TrackitProject
import com.trackit.app.domain.model.TrackitReflection
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

@Singleton
class TrackitRepository @Inject constructor(
    private val dao: TrackitDao,
    private val preferencesRepository: PreferencesRepository
) {
    val entries: Flow<List<TrackitEntry>> = dao.observeEntries().map { items -> items.map { it.toDomain() } }
    val projects: Flow<List<TrackitProject>> = dao.observeProjects().map { items -> items.map { it.toDomain() } }
    val reflections: Flow<List<TrackitReflection>> = dao.observeReflections().map { items -> items.map { it.toDomain() } }

    val insights: Flow<InsightSummary> = combine(entries, projects) { entries, projects ->
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val todayMinutes = entries
            .filter { Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDate() == today }
            .sumOf { it.minutes }
        val total = entries.sumOf { it.minutes }
        val activeProjects = projects.count { !it.isArchived }
        val streak = calculateStreak(entries)
        val bestArea = projects
            .associate { project ->
                project.area to entries.filter { it.projectId == project.id }.sumOf { it.minutes }
            }
            .maxByOrNull { it.value }
            ?.takeIf { it.value > 0 }
            ?.key
        InsightSummary(
            totalMinutes = total,
            todayMinutes = todayMinutes,
            entryCount = entries.size,
            activeProjects = activeProjects,
            currentStreak = streak,
            bestArea = bestArea,
            averageSessionMinutes = if (entries.isEmpty()) 0 else total / entries.size
        )
    }

    suspend fun addQuickEntry(minutes: Int, projectId: String?, title: String = "Focus session") {
        val now = System.currentTimeMillis()
        dao.upsertEntry(
            TrackitEntry(
                id = UUID.randomUUID().toString(),
                projectId = projectId,
                title = title.trim().ifBlank { "Focus session" },
                notes = "",
                minutes = minutes.coerceIn(1, 24 * 60),
                startedAt = now - minutes.coerceAtLeast(1) * 60_000L,
                createdAt = now
            ).toEntity()
        )
    }

    suspend fun saveProject(name: String, area: String, goalMinutes: Int) {
        val cleanName = name.trim()
        require(cleanName.length in 1..120) { "Project name must be 1-120 characters." }
        dao.upsertProject(
            TrackitProject(
                id = UUID.randomUUID().toString(),
                name = cleanName,
                area = area.trim().ifBlank { "Personal" }.take(80),
                goalMinutes = goalMinutes.coerceIn(0, 100_000),
                isArchived = false,
                createdAt = System.currentTimeMillis()
            ).toEntity()
        )
    }

    suspend fun saveReflection(body: String, area: String) {
        val cleanBody = body.trim()
        require(cleanBody.length in 1..4_000) { "Reflection must be 1-4000 characters." }
        dao.upsertReflection(
            TrackitReflection(
                id = UUID.randomUUID().toString(),
                body = cleanBody,
                area = area.trim().ifBlank { "General" }.take(80),
                createdAt = System.currentTimeMillis()
            ).toEntity()
        )
    }

    suspend fun exportBackup(): TrackitBackup = TrackitBackup(
        exportedAt = System.currentTimeMillis(),
        entries = dao.getEntries().map { it.toDomain() },
        projects = dao.getProjects().map { it.toDomain() },
        reflections = dao.getReflections().map { it.toDomain() },
        preferences = preferencesRepository.snapshot()
    )

    suspend fun restoreBackup(backup: TrackitBackup, replace: Boolean) {
        if (replace) {
            dao.clearEntries()
            dao.clearProjects()
            dao.clearReflections()
        }
        dao.upsertProjects(backup.projects.map { it.toEntity() })
        dao.upsertEntries(backup.entries.map { it.toEntity() })
        dao.upsertReflections(backup.reflections.map { it.toEntity() })
        preferencesRepository.update { current ->
            backup.preferences.copy(
                signedInEmail = current.signedInEmail,
                driveSyncEnabled = current.driveSyncEnabled
            )
        }
    }

    private fun calculateStreak(entries: List<TrackitEntry>): Int {
        val zone = ZoneId.systemDefault()
        val entryDays = entries.map { Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDate() }.toSet()
        var streak = 0
        var cursor = LocalDate.now(zone)
        while (entryDays.contains(cursor)) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }
}

@Singleton
class PreferencesRepository @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: Context
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val prefs by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "trackit_preferences",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun snapshot(): TrackitPreferences {
        val raw = prefs.getString(PREFERENCES_KEY, null) ?: return TrackitPreferences()
        return runCatching { json.decodeFromString<TrackitPreferences>(raw) }.getOrDefault(TrackitPreferences())
    }

    fun update(transform: (TrackitPreferences) -> TrackitPreferences) {
        prefs.edit()
            .putString(PREFERENCES_KEY, json.encodeToString(transform(snapshot())))
            .apply()
    }

    companion object {
        private const val PREFERENCES_KEY = "preferences"
    }
}
