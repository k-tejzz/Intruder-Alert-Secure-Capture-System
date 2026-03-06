package com.example.project_sec

import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.IvParameterSpec
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore

object CryptoHelper {

    private const val KEY_NAME = "IntruderKey"

    private fun getKey(): SecretKey {

        val keyStore =
            KeyStore.getInstance("AndroidKeyStore")

        keyStore.load(null)

        if (!keyStore.containsAlias(KEY_NAME)) {

            val keyGenerator =
                KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES,
                    "AndroidKeyStore"
                )

            val spec =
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

            keyGenerator.init(spec)

            keyGenerator.generateKey()

        }

        return keyStore.getKey(
            KEY_NAME,
            null
        ) as SecretKey

    }


    fun encryptFile(input: File, output: File) {

        val cipher =
            Cipher.getInstance("AES/CBC/PKCS7Padding")

        cipher.init(
            Cipher.ENCRYPT_MODE,
            getKey()
        )

        val iv = cipher.iv

        val inputStream =
            FileInputStream(input)

        val outputStream =
            FileOutputStream(output)

        // SAVE IV FIRST
        outputStream.write(iv)

        val encrypted =
            cipher.doFinal(inputStream.readBytes())

        outputStream.write(encrypted)

        inputStream.close()

        outputStream.close()

    }



    fun decryptFile(input: File, output: File) {

        val inputStream =
            FileInputStream(input)

        // READ IV FIRST
        val iv = ByteArray(16)

        inputStream.read(iv)

        val cipher =
            Cipher.getInstance("AES/CBC/PKCS7Padding")

        cipher.init(
            Cipher.DECRYPT_MODE,
            getKey(),
            IvParameterSpec(iv)
        )

        val encrypted =
            inputStream.readBytes()

        val decrypted =
            cipher.doFinal(encrypted)

        val outputStream =
            FileOutputStream(output)

        outputStream.write(decrypted)

        inputStream.close()

        outputStream.close()

    }

}