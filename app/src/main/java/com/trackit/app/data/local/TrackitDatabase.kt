package com.trackit.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [EntryEntity::class, ProjectEntity::class, ReflectionEntity::class],
    version = 1,
    exportSchema = true
)
abstract class TrackitDatabase : RoomDatabase() {
    abstract fun dao(): TrackitDao
}
