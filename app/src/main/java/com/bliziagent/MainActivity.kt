package com.bliziagent

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bliziagent.di.Container
import com.bliziagent.ui.ChatViewModel
import com.bliziagent.ui.screens.CapabilitiesScreen
import com.bliziagent.ui.screens.ChatScreen
import com.bliziagent.ui.theme.BliziTheme

class MainActivity : ComponentActivity() {

    private lateinit var container: Container

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        container = Container(applicationContext)

        setContent {
            BliziTheme {
                BliziRoot(container)
            }
        }
    }
}

private enum class Screen { CHAT, CAPABILITIES }

@Composable
private fun BliziRoot(container: Container) {
    var screen by remember { mutableStateOf(Screen.CHAT) }

    val vm: ChatViewModel = viewModel(
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                ChatViewModel(container) as T
        }
    )

    val state by vm.state.collectAsState()
    val caps by vm.capabilities.collectAsState()

    when (screen) {
        Screen.CHAT -> ChatScreen(
            state = state,
            onInputChange = vm::onInputChange,
            onSend = vm::send,
            onOpenSettings = {
                vm.refreshCapabilities()
                screen = Screen.CAPABILITIES
            }
        )
        Screen.CAPABILITIES -> CapabilitiesScreen(
            capabilities = caps,
            onBack = { screen = Screen.CHAT }
        )
    }
}
