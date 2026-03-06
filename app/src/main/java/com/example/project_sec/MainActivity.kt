package com.example.project_sec

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {


    // ✅ new permission launcher API — replaces onRequestPermissionsResult
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->

        val denied = results.filter { !it.value }.keys

        if (denied.isNotEmpty()) {
            Toast.makeText(
                this,
                "Some permissions denied — intruder detection may not work correctly",
                Toast.LENGTH_LONG
            ).show()
        }
    }


    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        requestPermissions()

        val historyBtn = findViewById<TextView>(R.id.historyBtn)

        historyBtn.setOnClickListener {
            startActivity(Intent(this, IntruderHistoryActivity::class.java))
        }
    }


    override fun onResume() {
        super.onResume()
        updateProtectionStatus()
    }


    private fun updateProtectionStatus() {

        val statusText = findViewById<TextView>(R.id.statusText)

        val isEnabled = isAccessibilityServiceEnabled()

        if (isEnabled) {
            statusText.setText(R.string.status_active)   // ✅ string resource
            statusText.setTextColor(
                ContextCompat.getColor(this, android.R.color.holo_green_light)
            )
        } else {
            statusText.setText(R.string.status_inactive) // ✅ string resource
            statusText.setTextColor(
                ContextCompat.getColor(this, android.R.color.holo_red_light)
            )
        }
    }


    private fun isAccessibilityServiceEnabled(): Boolean {

        val expectedService =
            "$packageName/${IntruderAccessibilityService::class.java.canonicalName}"

        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val colonSplitter = TextUtils.SimpleStringSplitter(':')
        colonSplitter.setString(enabledServices)

        while (colonSplitter.hasNext()) {
            if (colonSplitter.next().equals(expectedService, ignoreCase = true)) {
                return true
            }
        }

        return false
    }


    private fun requestPermissions() {

        val permissions = mutableListOf(Manifest.permission.CAMERA)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }

        val missing = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (missing.isNotEmpty()) {
            permissionLauncher.launch(missing.toTypedArray()) // ✅ correct launcher
        }
    }

}