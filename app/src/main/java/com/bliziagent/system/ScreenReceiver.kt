package com.bliziagent.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ScreenReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action
        when (action) {
            "android.intent.action.SCREEN_ON" -> { /* screen on */ }
            "android.intent.action.SCREEN_OFF" -> { /* screen off */ }
            "android.intent.action.USER_PRESENT" -> { /* device unlocked */ }
        }
    }
}
