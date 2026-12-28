package com.bliziagent

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.bliziagent.container.BliziContainer
import com.bliziagent.ui.interface.HomeScreen
import com.bliziagent.ui.theme.BliziTheme

class MainActivity : ComponentActivity() {

    private lateinit var container: BliziContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        container = BliziContainer(applicationContext)

        setContent {
            BliziTheme {
                HomeScreen()
            }
        }
    }
}
