package com.trackit.app.core.sync

import android.accounts.Account
import android.content.Context
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.http.ByteArrayContent
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.drive.Drive
import com.google.api.services.drive.DriveScopes
import com.google.api.services.drive.model.File
import com.trackit.app.core.security.BackupCipher
import com.trackit.app.core.security.SecureKeyStore
import com.trackit.app.data.repository.PreferencesRepository
import com.trackit.app.data.repository.TrackitRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

sealed interface SyncResult {
    data class Success(val message: String) : SyncResult
    data class Failure(val message: String, val cause: Throwable? = null) : SyncResult
}

@Singleton
class DriveSyncManager @Inject constructor(
    @ApplicationContext
    private val context: Context,
    private val repository: TrackitRepository,
    private val backupCipher: BackupCipher,
    private val secureKeyStore: SecureKeyStore,
    private val preferencesRepository: PreferencesRepository
) {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    suspend fun backupToDrive(email: String): SyncResult = runCatching {
        val drive = driveService(email)
        val backup = repository.exportBackup()
        val encrypted = backupCipher.encrypt(json.encodeToString(backup))
        val existing = findBackupFile(drive)
        val metadata = File().setName(BACKUP_FILE).setParents(listOf("appDataFolder"))
        val media = ByteArrayContent("application/octet-stream", encrypted)

        if (existing == null) {
            drive.files().create(metadata, media)
                .setFields("id,name,modifiedTime")
                .execute()
        } else {
            drive.files().update(existing.id, File().setName(BACKUP_FILE), media)
                .setFields("id,name,modifiedTime")
                .execute()
        }
        secureKeyStore.setSignedInEmail(email)
        preferencesRepository.update {
            it.copy(driveSyncEnabled = true, signedInEmail = email, lastBackupAt = System.currentTimeMillis())
        }
        SyncResult.Success("Backup encrypted and saved to Google Drive.")
    }.getOrElse {
        SyncResult.Failure("Drive backup failed. Check account access and network.", it)
    }

    suspend fun restoreFromDrive(email: String, replace: Boolean): SyncResult = runCatching {
        val drive = driveService(email)
        val file = findBackupFile(drive) ?: return SyncResult.Failure("No Trackit backup found in Drive.")
        val output = java.io.ByteArrayOutputStream()
        drive.files().get(file.id).executeMediaAndDownloadTo(output)
        val decrypted = backupCipher.decrypt(output.toByteArray())
        val backup = json.decodeFromString<com.trackit.app.domain.model.TrackitBackup>(decrypted)
        repository.restoreBackup(backup, replace = replace)
        preferencesRepository.update { it.copy(driveSyncEnabled = true, signedInEmail = email) }
        SyncResult.Success("Drive backup restored.")
    }.getOrElse {
        SyncResult.Failure("Drive restore failed. The backup may be unavailable or from another device key.", it)
    }

    fun disconnect() {
        secureKeyStore.setSignedInEmail(null)
        preferencesRepository.update { it.copy(driveSyncEnabled = false, signedInEmail = null) }
    }

    private fun driveService(email: String): Drive {
        val credential = GoogleAccountCredential.usingOAuth2(context, listOf(DriveScopes.DRIVE_APPDATA))
        credential.selectedAccount = Account(email, "com.google")
        return Drive.Builder(NetHttpTransport(), GsonFactory.getDefaultInstance(), credential)
            .setApplicationName("Trackit")
            .build()
    }

    private fun findBackupFile(drive: Drive): File? {
        val result = drive.files().list()
            .setSpaces("appDataFolder")
            .setQ("name='$BACKUP_FILE' and trashed=false")
            .setFields("files(id,name,modifiedTime)")
            .execute()
        return result.files.firstOrNull()
    }

    companion object {
        private const val BACKUP_FILE = "trackit-backup.enc"
    }
}
