package com.example.project_sec

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Build
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class IntruderAccessibilityService : AccessibilityService() {

    private var lastFailureText: String? = null
    private var isCapturing = false


    override fun onAccessibilityEvent(event: AccessibilityEvent?) {

        if (event == null) return

        when (event.eventType) {

            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> {

                val rootNode = rootInActiveWindow ?: return

                // ✅ Guard the ENTIRE window before scanning
                if (hasTimerText(rootNode)) return   // lockout timer is active, skip
                if (!isPinScreen(rootNode)) return   // not a PIN screen, skip

                scanNode(rootNode)
            }

            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {

                lastFailureText = null
            }
        }
    }


    private fun scanNode(node: AccessibilityNodeInfo) {

        val text = node.text?.toString() ?: ""

        // ✅ Detect wrong password
        if (text.contains("Try again", true) ||
            text.contains("Incorrect", true) ||
            text.contains("Wrong", true)
        ) {

            if (text != lastFailureText && !isCapturing) {

                lastFailureText = text
                isCapturing = true

                Log.d("INTRUDER_ALERT", "Failed Unlock Detected: $text")

                startCameraService()

                // Prevent multiple triggers from same message
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({

                    isCapturing = false

                }, 2000)   // 2 second cooldown
            }
        }

        for (i in 0 until node.childCount) {

            node.getChild(i)?.let { scanNode(it) }
        }
    }


    // 🔒 Check if the lockout timer is currently shown anywhere in the window
    private fun hasTimerText(node: AccessibilityNodeInfo?): Boolean {

        if (node == null) return false

        val text = node.text?.toString() ?: ""

        if (text.contains("Try again in", true) ||
            (text.contains("seconds", true) && text.contains("Try", true))
        ) {
            return true
        }

        for (i in 0 until node.childCount) {

            if (hasTimerText(node.getChild(i))) return true
        }

        return false
    }


    // 🔑 Detect if PIN/password screen is visible
    private fun isPinScreen(node: AccessibilityNodeInfo?): Boolean {

        if (node == null) return false

        val text = node.text?.toString() ?: ""

        if (text.contains("Enter PIN", true) ||
            text.contains("Enter password", true) ||
            text.contains("PIN", true) ||
            text.matches(Regex("[0-9]"))
        ) {
            return true
        }

        for (i in 0 until node.childCount) {

            if (isPinScreen(node.getChild(i))) return true
        }

        return false
    }


    private fun startCameraService() {

        val intent = Intent(this, CameraCaptureService::class.java)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            startForegroundService(intent)
        else
            startService(intent)
    }


    override fun onInterrupt() {

        Log.d("INTRUDER_ALERT", "Service Interrupted")
    }
}