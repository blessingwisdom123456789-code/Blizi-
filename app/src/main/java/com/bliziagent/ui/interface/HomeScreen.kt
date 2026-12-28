package com.bliziagent.ui.interface

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.bliziagent.theme.BliziTheme

enum class OrbState {
    IDLE, LISTENING, THINKING, SPEAKING, EXECUTING, SUCCESSFUL, FAILED, INTERRUPTED
}

@Composable
fun HomeScreen() {
    val context = LocalContext.current
    var orbState by remember { mutableStateOf(OrbState.IDLE) }
    var transcript by remember { mutableStateOf("") }
    var messages by remember { mutableStateOf(listOf<String>()) }
    var inputText by remember { mutableStateOf("") }

    val orbColor = when (orbState) {
        OrbState.IDLE -> 0xFF00B8D4
        OrbState.LISTENING -> 0xFF00E5FF
        OrbState.THINKING -> 0xFFFFA726
        OrbState.SPEAKING -> 0xFF00E676
        OrbState.EXECUTING -> 0xFF2979FF
        OrbState.SUCCESSFUL -> 0xFF00C853
        OrbState.FAILED -> 0xFFFF5252
        OrbState.INTERRUPTED -> 0xFFFF9100
    }

    BliziTheme {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = { TopAppBar(title = { Text("Blizi") }) },
            bottomBar = {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            orbState = if (orbState == OrbState.LISTENING) OrbState.IDLE else OrbState.LISTENING
                        }
                    ) {
                        Text(if (orbState == OrbState.LISTENING) "Stop" else "Mic")
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    TextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        label = { Text("Message Blizi") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        if (inputText.isNotEmpty()) {
                            messages = messages + listOf("You: $inputText")
                            inputText = ""
                            orbState = OrbState.IDLE
                        }
                    }) {
                        Text("Send")
                    }
                }
            }
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(200.dp)
                        .border(2.dp, androidx.compose.ui.graphics.Color(orbColor), shape = androidx.compose.ui.shape.CircleShape)
                        .background(androidx.compose.ui.graphics.Color(orbColor).copy(alpha = 0.2f), shape = androidx.compose.ui.shape.CircleShape)
                )

                Text("State: $orbState", style = MaterialTheme.typography.bodyMedium)

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) {
                    items(messages) { msg ->
                        Text(text = msg)
                    }
                }
            }
        }
    }
}
