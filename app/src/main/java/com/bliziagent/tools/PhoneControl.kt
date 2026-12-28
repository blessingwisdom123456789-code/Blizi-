package com.bliziagent.tools

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ScreenReading(
    val packageName: String?,
    val text: String,
    val isBliziOwnScreen: Boolean
)

class PhoneControl(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private var accessibilityService: AccessibilityService? = null

    fun attach(service: AccessibilityService) {
        accessibilityService = service
    }

    fun detach(service: AccessibilityService) {
        if (accessibilityService == service) accessibilityService = null
    }

    fun isAccessibilityEnabled(): Boolean {
        val enabled = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
        val component = ComponentName(context, BliziAccessibilityService::class.java)
        return enabled.split(':').any { ComponentName.unflattenFromString(it) == component }
    }

    fun openAccessibilitySettings() {
        val intent = android.content.Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun readScreen(): ScreenReading? {
        return ScreenReading(
            packageName = null,
            text = "Screen reading requires AccessibilityService to be enabled",
            isBliziOwnScreen = false
        )
    }

    fun isLocked(): Boolean {
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        return km.isKeyguardLocked
    }

    fun onUserEvent(event: AccessibilityEvent) {
        if (event.packageName?.toString() == context.packageName) return
    }
}
