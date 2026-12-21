package com.example.offlineassistant

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : ComponentActivity() {
    private lateinit var assistant: OnDeviceAssistantManager
    private val requestMicPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) assistant.startListening()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        assistant = OnDeviceAssistantManager(applicationContext)

        lifecycleScope.launch {
            val sttPath = File(filesDir, "ggml-tiny.en.bin").absolutePath
            val llmPath = File(filesDir, "gemma-2b-it-gpu-int4.bin").absolutePath
            assistant.initialize(sttPath, llmPath)
        }

        setContent {
            val state by assistant.state.collectAsState()
            MaterialTheme {
                Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
                    Text("Offline AI Assistant", style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(16.dp))

                    when (val s = state) {
                        is AssistantState.Idle -> Text("Ready (100% offline)")
                        is AssistantState.Initializing -> Text("Loading local models...")
                        is AssistantState.Listening -> Text("Listening locally...")
                        is AssistantState.Processing -> Text(s.status)
                        is AssistantState.Result -> {
                            Text("You: ${s.transcript}")
                            Spacer(Modifier.height(8.dp))
                            Text("AI: ${s.response}")
                        }
                        is AssistantState.Error -> Text("Error: ${s.message}")
                    }

                    Spacer(Modifier.height(24.dp))

                    Button(onClick = {
                        if (state is AssistantState.Listening) {
                            assistant.stopListening()
                        } else if (ContextCompat.checkSelfPermission(
                                this@MainActivity,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                        ) {
                            assistant.startListening()
                        } else {
                            requestMicPermission.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }) {
                        Text(if (state is AssistantState.Listening) "Stop" else "Start Listening")
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        assistant.release()
    }
}
