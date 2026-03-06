package com.example.project_sec

import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.Toast
import androidx.activity.ComponentActivity
import kotlinx.coroutines.*
import java.io.File
import java.io.FileInputStream

class IntruderPhotoViewerActivity : ComponentActivity() {

    private lateinit var encryptedFile: File
    private lateinit var decryptedFile: File
    private var bitmap: Bitmap? = null

    private val scope = CoroutineScope(Dispatchers.Main + Job())


    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_photo_viewer)

        val imageView = findViewById<ImageView>(R.id.fullImageView)
        val deleteBtn = findViewById<Button>(R.id.deleteBtn)
        val exportBtn = findViewById<Button>(R.id.exportBtn)
        val spinner = findViewById<ProgressBar>(R.id.loadingSpinner)  // ✅ new


        // Get encrypted file path
        val path = intent.getStringExtra("path")

        if (path == null) {
            Toast.makeText(this, "Image not found", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        encryptedFile = File(path)


        // ✅ Decrypt + decode off main thread
        scope.launch {

            spinner.visibility = View.VISIBLE  // ✅ show spinner before loading

            val result = withContext(Dispatchers.IO) {

                val decrypted = EncryptionHelper.decryptToCache(
                    this@IntruderPhotoViewerActivity,
                    encryptedFile
                )

                val bmp = FileInputStream(decrypted).use {
                    BitmapFactory.decodeStream(it)
                }

                Pair(decrypted, bmp)
            }

            decryptedFile = result.first
            bitmap = result.second

            // ✅ only update UI if activity still alive
            if (!isDestroyed) {
                imageView.setImageBitmap(bitmap)
                spinner.visibility = View.GONE  // ✅ hide spinner when image is ready
            }
        }


        // DELETE
        deleteBtn.setOnClickListener {

            encryptedFile.delete()

            if (::decryptedFile.isInitialized)
                decryptedFile.delete()

            bitmap?.recycle()
            bitmap = null

            Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show()

            finish()
        }


        // EXPORT
        exportBtn.setOnClickListener {

            val bmp = bitmap

            if (bmp == null) {
                Toast.makeText(this, "Image not ready yet", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            scope.launch {

                val success = withContext(Dispatchers.IO) {
                    exportImage(bmp)
                }

                if (success) {
                    Toast.makeText(
                        this@IntruderPhotoViewerActivity,
                        "Exported to Gallery",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    Toast.makeText(
                        this@IntruderPhotoViewerActivity,
                        "Export failed",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

    }


    private fun exportImage(bitmap: Bitmap): Boolean {

        return try {

            val values = ContentValues().apply {
                put(
                    MediaStore.Images.Media.DISPLAY_NAME,
                    "Intruder_${System.currentTimeMillis()}.jpg"
                )
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/IntruderApp")
            }

            val uri = contentResolver.insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                values
            ) ?: return false

            contentResolver.openOutputStream(uri)?.use { stream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 100, stream)
            } ?: return false

            true

        } catch (e: Exception) {
            false
        }
    }


    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
        bitmap?.recycle()
        bitmap = null
        if (::decryptedFile.isInitialized)
            decryptedFile.delete()
    }

}