package com.jok3r.edgebar.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

class EdgeAccessibilityService : AccessibilityService() {

    companion object {
        var instance: EdgeAccessibilityService? = null
            private set

        fun isEnabled(): Boolean = instance != null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        if (EdgeOverlayService.isRunning) {
            val intent = Intent(this, EdgeOverlayService::class.java).apply {
                action = "UPDATE_SETTINGS"
            }
            startService(intent)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // No leemos contenido de pantalla por privacidad; solo proveemos la capa TYPE_ACCESSIBILITY_OVERLAY
    }

    override fun onInterrupt() {}

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        if (EdgeOverlayService.isRunning) {
            val updateIntent = Intent(this, EdgeOverlayService::class.java).apply {
                action = "UPDATE_SETTINGS"
            }
            startService(updateIntent)
        }
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    fun expandNotificationsShade(): Boolean {
        return performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
    }
}
