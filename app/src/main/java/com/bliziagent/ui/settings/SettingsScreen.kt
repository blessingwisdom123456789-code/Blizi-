package com.bliziagent.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bliziagent.theme.BliziTheme

@Composable
fun SettingsScreen(settings: com.bliziagent.data.settings.SettingsRepository) {
    var nvidiaKey by remember { mutableStateOf("") }
    var nvidiaModel by remember { mutableStateOf("nvidia/nemotron-4-340b-instruct") }
    var fishKey by remember { mutableStateOf("") }
    var fishModelId by remember { mutableStateOf("") }
    var voiceEnabled by remember { mutableStateOf(true) }

    BliziTheme {
        Scaffold(
            topBar = { TopAppBar(title = { Text("Settings") }) }
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text("NVIDIA API Key", style = MaterialTheme.typography.titleMedium)
                TextField(
                    value = nvidiaKey,
                    onValueChange = { nvidiaKey = it },
                    label = { Text("API Key") }
                )

                TextField(
                    value = nvidiaModel,
                    onValueChange = { nvidiaModel = it },
                    label = { Text("Model ID") }
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text("Fish Audio", style = MaterialTheme.typography.titleMedium)
                TextField(
                    value = fishKey,
                    onValueChange = { fishKey = it },
                    label = { Text("API Key") }
                )
                TextField(
                    value = fishModelId,
                    onValueChange = { fishModelId = it },
                    label = { Text("Voice Model ID") }
                )
                Checkbox(
                    checked = voiceEnabled,
                    onCheckedChange = { voiceEnabled = it }
                ) { Text("Voice enabled") }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        settings.saveNvidiaConfigSync(nvidiaKey, "https://integrate.api.nvidia.com/v1", nvidiaModel, 0.7, 1024)
                        settings.saveFishAudioConfigSync(fishKey, fishModelId, voiceEnabled)
                    }
                ) { Text("Save") }

                Button(
                    onClick = {
                    }
                ) { Text("Enable Accessibility") }
            }
        }
    }
}
