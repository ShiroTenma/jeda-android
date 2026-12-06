package com.jeda.android.auth

import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal object TokenStorage {
    private const val PROVIDER = "AndroidKeyStore"
    private const val ALIAS = "jeda_tokens_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    @Synchronized
    private fun key(create: Boolean): SecretKey {
        val store = KeyStore.getInstance(PROVIDER).apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        check(create) { "Token key is unavailable" }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER).apply {
            init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build())
        }.generateKey()
    }

    private fun seal(field: String, token: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key(create = true))
        cipher.updateAAD(field.toByteArray(Charsets.UTF_8))
        val iv = cipher.iv
        val payload = cipher.doFinal(token.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(byteArrayOf(iv.size.toByte()) + iv + payload, Base64.NO_WRAP)
    }

    fun put(editor: SharedPreferences.Editor, field: String, token: String?): SharedPreferences.Editor {
        val sealed = token?.takeIf { it.isNotBlank() }?.let { runCatching { seal(field, it) }.getOrNull() }
        return editor.remove(field).putString("${field}_encrypted", sealed)
    }

    /** Do not report a successful settings save when the requested token could not be encrypted. */
    fun putRequired(editor: SharedPreferences.Editor, field: String, token: String): SharedPreferences.Editor {
        val sealed = token.takeIf { it.isNotBlank() }?.let { seal(field, it) }
        return editor.remove(field).putString("${field}_encrypted", sealed)
    }

    fun get(preferences: SharedPreferences, field: String): String? {
        val sealed = preferences.getString("${field}_encrypted", null)
        if (sealed == null) {
            val legacy = preferences.getString(field, null) ?: return null
            put(preferences.edit(), field, legacy).apply()
            return legacy
        }
        return runCatching {
            val bytes = Base64.decode(sealed, Base64.NO_WRAP)
            val ivSize = bytes.first().toInt()
            require(ivSize == 12 && bytes.size > 1 + ivSize)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key(create = false), GCMParameterSpec(128, bytes.copyOfRange(1, 1 + ivSize)))
            cipher.updateAAD(field.toByteArray(Charsets.UTF_8))
            cipher.doFinal(bytes, 1 + ivSize, bytes.size - 1 - ivSize).toString(Charsets.UTF_8)
        }.getOrNull()
    }
}
