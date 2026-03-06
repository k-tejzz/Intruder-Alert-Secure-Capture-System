package com.example.project_sec

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.Handler
import android.os.Looper
import android.util.Log

import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.lifecycle.ProcessCameraProvider

import androidx.concurrent.futures.await

import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.Date


class CameraCaptureService : LifecycleService() {

    companion object {
        var isRunning = false
        private const val NOTIFICATION_ID = 101  // ✅ named constant, no conflicts
    }

    private var imageCapture: ImageCapture? = null
    private var photoTaken = false


    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        super.onStartCommand(intent, flags, startId)

        if (isRunning) {
            Log.d("INTRUDER_ALERT", "Camera already running")
            stopSelf()
            return START_NOT_STICKY
        }

        isRunning = true

        startForeground(NOTIFICATION_ID, createNotification())

        startCamera()

        return START_NOT_STICKY
    }


    private fun startCamera() {

        lifecycleScope.launch {  // ✅ replaced deprecated launchWhenStarted

            try {

                // ✅ non-blocking await instead of .get()
                val cameraProvider =
                    ProcessCameraProvider.getInstance(this@CameraCaptureService).await()

                val cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA

                imageCapture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()

                cameraProvider.unbindAll()

                cameraProvider.bindToLifecycle(
                    this@CameraCaptureService,
                    cameraSelector,
                    imageCapture
                )

                // small delay for camera exposure stabilization
                Handler(Looper.getMainLooper()).postDelayed({

                    if (imageCapture != null) {
                        takePhoto()
                    } else {
                        Log.e("INTRUDER_ALERT", "Camera not ready")
                        isRunning = false
                        stopSelf()
                    }

                }, 800)

            } catch (e: Exception) {

                Log.e("INTRUDER_ALERT", "Camera start failed", e)

                isRunning = false
                stopSelf()
            }
        }
    }


    private fun takePhoto() {

        if (photoTaken) return

        photoTaken = true

        val capture = imageCapture ?: run {
            Log.e("INTRUDER_ALERT", "ImageCapture not ready")
            isRunning = false
            stopSelf()
            return
        }

        val file = File(
            filesDir,
            "Intruder_" +
                    SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
                        .format(Date()) + ".jpg"
        )

        val outputOptions =
            ImageCapture.OutputFileOptions.Builder(file).build()

        capture.takePicture(

            outputOptions,

            ContextCompat.getMainExecutor(this),

            object : ImageCapture.OnImageSavedCallback {

                override fun onImageSaved(
                    output: ImageCapture.OutputFileResults
                ) {

                    Log.d("INTRUDER_ALERT", "PHOTO SAVED: ${file.absolutePath}")

                    val encryptedPath =
                        EncryptionHelper.encryptFile(file.absolutePath)

                    file.delete()  // ✅ delete raw unencrypted jpg immediately

                    saveToDatabase(encryptedPath)

                    isRunning = false
                    stopSelf()
                }

                override fun onError(exception: ImageCaptureException) {

                    Log.e("INTRUDER_ALERT", "PHOTO FAILED", exception)

                    isRunning = false
                    stopSelf()
                }
            }
        )
    }


    private fun saveToDatabase(path: String) {

        lifecycleScope.launch {

            val db = DatabaseProvider.getDatabase(this@CameraCaptureService)

            db.intruderDao().insert(
                IntruderPhoto(
                    filePath = path,
                    timestamp = System.currentTimeMillis()
                )
            )

            Log.d("INTRUDER_ALERT", "Saved to database")
        }
    }


    private fun createNotification(): Notification {

        val channelId = "intruder_channel"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val channel = NotificationChannel(
                channelId,
                "Intruder Detection",
                NotificationManager.IMPORTANCE_LOW
            )

            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }

        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("Intruder detection active")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .build()
    }


    override fun onDestroy() {
        super.onDestroy()
        isRunning = false  // ✅ always reset, even if killed by OS
    }


    override fun onBind(intent: Intent): IBinder? {
        return super.onBind(intent)
    }

}