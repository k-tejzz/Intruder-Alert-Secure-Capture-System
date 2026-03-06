package com.example.project_sec

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.IvParameterSpec

object EncryptionHelper {

    private const val KEY_NAME = "IntruderKey"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"


    private fun getKey(): SecretKey {

        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE)
        keyStore.load(null)

        if (keyStore.containsAlias(KEY_NAME)) {

            val entry =
                keyStore.getEntry(KEY_NAME, null)
                        as KeyStore.SecretKeyEntry

            return entry.secretKey
        }

        val generator =
            KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                ANDROID_KEYSTORE
            )

        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_NAME,
                KeyProperties.PURPOSE_ENCRYPT or
                        KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_CBC)
                .setEncryptionPaddings(
                    KeyProperties.ENCRYPTION_PADDING_PKCS7
                )
                .build()
        )

        return generator.generateKey()
    }


    // =========================
    // ENCRYPT
    // =========================

    fun encryptFile(originalPath: String): String {

        val originalFile = File(originalPath)

        val encryptedFile =
            File(originalFile.absolutePath + ".enc")

        val cipher =
            Cipher.getInstance("AES/CBC/PKCS7Padding")

        cipher.init(
            Cipher.ENCRYPT_MODE,
            getKey()
        )

        val iv = cipher.iv

        val input =
            FileInputStream(originalFile)

        val output =
            FileOutputStream(encryptedFile)

        // write IV first
        output.write(iv)

        val buffer = ByteArray(1024)

        var bytesRead: Int

        while (input.read(buffer).also {
                bytesRead = it
            } != -1) {

            val encrypted =
                cipher.update(buffer, 0, bytesRead)

            if (encrypted != null)
                output.write(encrypted)
        }

        val finalBytes = cipher.doFinal()

        if (finalBytes != null)
            output.write(finalBytes)

        input.close()
        output.close()

        originalFile.delete()

        return encryptedFile.absolutePath
    }


    // =========================
    // DECRYPT
    // =========================

    fun decryptToCache(
        context: Context,
        encryptedFile: File
    ): File {

        val input =
            FileInputStream(encryptedFile)

        // read IV first
        val iv = ByteArray(16)
        input.read(iv)

        val cipher =
            Cipher.getInstance("AES/CBC/PKCS7Padding")

        cipher.init(
            Cipher.DECRYPT_MODE,
            getKey(),
            IvParameterSpec(iv)
        )

        val cacheFile =
            File(
                context.cacheDir,
                encryptedFile.name.replace(".enc", ".jpg")
            )

        val output =
            FileOutputStream(cacheFile)

        val buffer = ByteArray(1024)

        var bytesRead: Int

        while (input.read(buffer).also {
                bytesRead = it
            } != -1) {

            val decrypted =
                cipher.update(buffer, 0, bytesRead)

            if (decrypted != null)
                output.write(decrypted)
        }

        val finalBytes = cipher.doFinal()

        if (finalBytes != null)
            output.write(finalBytes)

        input.close()
        output.close()

        return cacheFile
    }

}