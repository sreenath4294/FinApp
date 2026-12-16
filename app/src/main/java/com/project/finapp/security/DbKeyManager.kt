package com.project.finapp.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object DbKeyManager {
    private const val KEYSTORE = "AndroidKeyStore"
    private const val ALIAS = "finance_db_wrap_key"
    private const val PREFS = "db_key_prefs"
    private const val PREF_KEY = "wrapped_key"
    private const val PREF_IV = "wrap_iv"

    fun getPassphrase(context: Context): ByteArray {
        val ks = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        if (!ks.containsAlias(ALIAS)) {
            val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
            gen.init(
                KeyGenParameterSpec.Builder(
                    ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build()
            )
            gen.generateKey()
        }

        val wrapKey = ks.getKey(ALIAS, null) as SecretKey
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val storedKey = prefs.getString(PREF_KEY, null)
        val storedIv = prefs.getString(PREF_IV, null)

        // Later runs: unwrap the saved passphrase
        if (storedKey != null && storedIv != null) {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                wrapKey,
                GCMParameterSpec(128, Base64.decode(storedIv, Base64.NO_WRAP))
            )
            return cipher.doFinal(Base64.decode(storedKey, Base64.NO_WRAP))
        }

        // First run: create a random passphrase and save it wrapped
        val passphrase = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, wrapKey)
        val wrapped = cipher.doFinal(passphrase)
        prefs.edit()
            .putString(PREF_KEY, Base64.encodeToString(wrapped, Base64.NO_WRAP))
            .putString(PREF_IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .apply()
        return passphrase
    }
}