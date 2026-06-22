package com.trackit.app.domain.usecase

import com.trackit.app.domain.model.TrackitBackup
import com.trackit.app.domain.model.TrackitEntry
import com.trackit.app.domain.model.TrackitPreferences
import com.trackit.app.domain.model.TrackitProject
import com.trackit.app.domain.model.TrackitReflection
import java.util.UUID
import javax.inject.Inject
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

class WebMigrationUseCase @Inject constructor() {
    private val json = Json { ignoreUnknownKeys = true }

    fun parseLegacyWebExport(rawJson: String): TrackitBackup {
        val root = json.parseToJsonElement(rawJson).jsonObject
        val projects = mutableListOf<TrackitProject>()
        val entries = mutableListOf<TrackitEntry>()
        val reflections = mutableListOf<TrackitReflection>()

        root["interests"]?.jsonArrayOrNull()?.forEach { interestElement ->
            val interest = interestElement.jsonObject
            val area = interest["name"]?.jsonPrimitive?.contentOrNull ?: "Imported"
            interest["projects"]?.jsonArrayOrNull()?.forEach { projectElement ->
                val project = projectElement.jsonObject
                val projectId = project["id"]?.jsonPrimitive?.contentOrNull ?: UUID.randomUUID().toString()
                projects += TrackitProject(
                    id = projectId,
                    name = project["name"]?.jsonPrimitive?.contentOrNull ?: "Imported project",
                    area = area,
                    goalMinutes = 0,
                    isArchived = project["status"]?.jsonPrimitive?.contentOrNull == "completed",
                    createdAt = project["startDate"]?.jsonPrimitive?.longOrNull ?: System.currentTimeMillis()
                )
                project["bursts"]?.jsonArrayOrNull()?.forEach { burstElement ->
                    val burst = burstElement.jsonObject
                    val minutes = burst["duration"]?.jsonPrimitive?.intOrNull ?: 0
                    if (minutes > 0) {
                        entries += TrackitEntry(
                            id = burst["id"]?.jsonPrimitive?.contentOrNull ?: UUID.randomUUID().toString(),
                            projectId = projectId,
                            title = project["name"]?.jsonPrimitive?.contentOrNull ?: "Imported session",
                            notes = burst["notes"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                            minutes = minutes,
                            startedAt = burst["startTime"]?.jsonPrimitive?.longOrNull ?: System.currentTimeMillis(),
                            createdAt = System.currentTimeMillis()
                        )
                    }
                }
            }
        }

        root["reflections"]?.jsonArrayOrNull()?.forEach { item ->
            val ref = item.jsonObject
            reflections += TrackitReflection(
                id = ref["id"]?.jsonPrimitive?.contentOrNull ?: UUID.randomUUID().toString(),
                body = ref["text"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                area = ref["interest"]?.jsonPrimitive?.contentOrNull ?: "Imported",
                createdAt = ref["timestamp"]?.jsonPrimitive?.longOrNull ?: System.currentTimeMillis()
            )
        }

        return TrackitBackup(
            exportedAt = System.currentTimeMillis(),
            entries = entries,
            projects = projects,
            reflections = reflections,
            preferences = TrackitPreferences()
        )
    }

    private fun kotlinx.serialization.json.JsonElement.jsonArrayOrNull(): JsonArray? = this as? JsonArray
}
