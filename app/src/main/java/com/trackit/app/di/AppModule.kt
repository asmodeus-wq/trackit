package com.trackit.app.di

import android.content.Context
import androidx.room.Room
import com.trackit.app.core.security.SecureKeyStore
import com.trackit.app.data.local.TrackitDao
import com.trackit.app.data.local.TrackitDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import net.sqlcipher.database.SupportFactory

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
        secureKeyStore: SecureKeyStore
    ): TrackitDatabase {
        val factory = SupportFactory(secureKeyStore.databasePassphrase())
        return Room.databaseBuilder(context, TrackitDatabase::class.java, "trackit.db")
            .openHelperFactory(factory)
            .fallbackToDestructiveMigration(false)
            .build()
    }

    @Provides
    fun provideDao(database: TrackitDatabase): TrackitDao = database.dao()
}
