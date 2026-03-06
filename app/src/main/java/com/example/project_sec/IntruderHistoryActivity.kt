package com.example.project_sec

import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.ComponentActivity
import kotlinx.coroutines.*
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class IntruderHistoryActivity : ComponentActivity() {

    // ✅ limit parallel decrypt operations to avoid hammering disk
    private val ioDispatcher = Dispatchers.IO.limitedParallelism(2)
    private val scope = CoroutineScope(Dispatchers.Main + Job())


    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)
        setContentView(R.layout.intruder_history)

        val grid = findViewById<GridLayout>(R.id.gridLayout)
        val intruderCount = findViewById<TextView>(R.id.intruderCount)
        val emptyView = findViewById<TextView>(R.id.emptyView)


        scope.launch {

            // ✅ file scan off main thread
            val files = withContext(Dispatchers.IO) {
                filesDir.listFiles()
                    ?.filter { it.name.endsWith(".enc") }
                    ?.sortedByDescending { it.lastModified() }
            }

            // ✅ update count immediately after scan
            intruderCount.text = "${files?.size ?: 0} Intruders detected"

            if (files.isNullOrEmpty()) {
                emptyView.visibility = View.VISIBLE
                return@launch
            }

            var photoCount = files.size

            for (file in files) {

                val view = LayoutInflater.from(this@IntruderHistoryActivity)
                    .inflate(R.layout.item_intruder, grid, false)

                val image = view.findViewById<ImageView>(R.id.image)
                val date = view.findViewById<TextView>(R.id.date)
                val delete = view.findViewById<Button>(R.id.deleteBtn)

                // ✅ date set immediately — no IO needed
                val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
                date.text = sdf.format(Date(file.lastModified()))

                // ✅ delete wired immediately
                delete.setOnClickListener {
                    file.delete()
                    grid.removeView(view)
                    photoCount--
                    intruderCount.text = "$photoCount Intruders detected"
                    if (photoCount == 0) emptyView.visibility = View.VISIBLE
                }

                // ✅ fullscreen view
                image.setOnClickListener {
                    val intent = Intent(
                        this@IntruderHistoryActivity,
                        IntruderPhotoViewerActivity::class.java
                    )
                    intent.putExtra("path", file.absolutePath)
                    startActivity(intent)
                }

                // ✅ add card to grid immediately — image loads in after
                grid.addView(view)


                // ✅ decrypt + decode with limited parallelism
                scope.launch {

                    val bitmap = withContext(ioDispatcher) {

                        val decrypted = EncryptionHelper.decryptToCache(
                            this@IntruderHistoryActivity,
                            file
                        )

                        decrypted.deleteOnExit()

                        // ✅ two-pass decode for true subsampling
                        val bounds = BitmapFactory.Options().apply {
                            inJustDecodeBounds = true
                        }
                        BitmapFactory.decodeFile(decrypted.absolutePath, bounds)

                        val options = BitmapFactory.Options().apply {
                            inSampleSize = calculateInSampleSize(bounds, 300, 180)
                        }

                        BitmapFactory.decodeFile(decrypted.absolutePath, options)
                    }

                    if (!isDestroyed) {
                        image.setImageBitmap(bitmap)
                    }
                }
            }
        }
    }


    // ✅ calculates optimal subsampling factor for target dimensions
    private fun calculateInSampleSize(
        options: BitmapFactory.Options,
        reqWidth: Int,
        reqHeight: Int
    ): Int {

        val (height, width) = options.outHeight to options.outWidth
        var inSampleSize = 1

        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2

            while (halfHeight / inSampleSize >= reqHeight &&
                halfWidth / inSampleSize >= reqWidth
            ) {
                inSampleSize *= 2
            }
        }

        return inSampleSize
    }


    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }

}