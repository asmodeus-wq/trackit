package com.trackit.app.core.security

import android.content.Context
import android.util.Base64
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.text.Charsets.UTF_8

@Singleton
class SecureKeyStore @Inject constructor(
    @ApplicationContext
    private val context: Context
) {
    private val masterKey by lazy {
        MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
    }

    private val prefs by lazy {
        EncryptedSharedPreferences.create(
            context,
            "trackit_secure",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun databasePassphrase(): ByteArray {
        val existing = prefs.getString(DB_KEY, null)
        if (existing != null) return Base64.decode(existing, Base64.NO_WRAP)

        val random = ByteArray(32)
        SecureRandom().nextBytes(random)
        prefs.edit().putString(DB_KEY, Base64.encodeToString(random, Base64.NO_WRAP)).apply()
        return random
    }

    fun setSignedInEmail(email: String?) {
        prefs.edit().putString(SIGNED_IN_EMAIL, email).apply()
    }

    fun signedInEmail(): String? = prefs.getString(SIGNED_IN_EMAIL, null)

    companion object {
        private const val DB_KEY = "database_passphrase"
        private const val SIGNED_IN_EMAIL = "signed_in_email"
    }
}

@Singleton
class BackupCipher @Inject constructor() {
    private val key: SecretKey
        get() = loadOrCreateKey()

    fun encrypt(plainText: String): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val cipherText = cipher.doFinal(plainText.toByteArray(UTF_8))
        return cipher.iv + cipherText
    }

    fun decrypt(payload: ByteArray): String {
        require(payload.size > IV_SIZE) { "Encrypted payload is invalid." }
        val iv = payload.copyOfRange(0, IV_SIZE)
        val cipherText = payload.copyOfRange(IV_SIZE, payload.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        return cipher.doFinal(cipherText).toString(UTF_8)
    }

    companion object {
        private const val IV_SIZE = 12
        private const val KEY_ALIAS = "trackit_drive_backup_key"
    }

    private fun loadOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()

        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(spec)
            generateKey()
        }
    }
}
