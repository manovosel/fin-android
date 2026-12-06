package dk.novosel.fin.companion

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** What the pairing screen shows about a paired device. */
data class StoredPairing(val server: String, val pairedAt: Long)

/**
 * Keeps the capture credential of this device.
 *
 * The credential is encrypted with an AES-256-GCM key that lives in the
 * Android Keystore and never leaves it; only the ciphertext is written to the
 * app's private preferences. The application also disables backup, so neither
 * the credential nor the key material is copied off the device.
 */
class CredentialStore(context: Context) {

    private val preferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /** The pairing of this device, or null when no credential is stored. */
    fun pairing(): StoredPairing? {
        val server = preferences.getString(KEY_SERVER, null) ?: return null
        val pairedAt = preferences.getLong(KEY_PAIRED_AT, 0L)
        if (pairedAt <= 0L) return null
        if (preferences.getString(KEY_CIPHERTEXT, null) == null) return null
        if (preferences.getString(KEY_IV, null) == null) return null
        return StoredPairing(server, pairedAt)
    }

    /** The capture credential, decrypted; null when it cannot be read. */
    fun credential(): String? {
        val ciphertext = preferences.getString(KEY_CIPHERTEXT, null) ?: return null
        val iv = preferences.getString(KEY_IV, null) ?: return null
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, Base64.decode(iv, Base64.NO_WRAP)))
            String(cipher.doFinal(Base64.decode(ciphertext, Base64.NO_WRAP)), Charsets.UTF_8)
        } catch (error: Exception) {
            null
        }
    }

    /** Stores a freshly redeemed credential, replacing any earlier one. */
    fun save(server: String, pairedAt: Long, credential: String) {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val ciphertext = cipher.doFinal(credential.toByteArray(Charsets.UTF_8))
        preferences.edit()
            .putString(KEY_SERVER, server)
            .putLong(KEY_PAIRED_AT, pairedAt)
            .putString(KEY_IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .putString(KEY_CIPHERTEXT, Base64.encodeToString(ciphertext, Base64.NO_WRAP))
            .apply()
    }

    private fun key(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        val existing = keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) return existing.secretKey
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }

    private companion object {
        const val FILE = "fin_pairing"
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val KEY_ALIAS = "fin_capture_credential"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val TAG_BITS = 128
        const val KEY_SERVER = "server"
        const val KEY_PAIRED_AT = "paired_at"
        const val KEY_IV = "iv"
        const val KEY_CIPHERTEXT = "credential"
    }
}
