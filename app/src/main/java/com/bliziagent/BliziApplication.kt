package com.bliziagent

import android.app.Application
import com.bliziagent.container.BliziContainer
import kotlinx.coroutines.launch

class BliziApplication : Application() {
    lateinit var container: BliziContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = BliziContainer(this)
        container.applicationScope.launch {
            container.memoryStore.init()
        }
    }
}
