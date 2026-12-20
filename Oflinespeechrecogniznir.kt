package com.example.offlineassistant

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface SpeechRecognizerEngine {
    suspend fun initialize(modelPath: String)
    suspend fun transcribe(pcm16kHz: ShortArray): String
    fun release()
}

class LocalWhisperRecognizer : SpeechRecognizerEngine {
    private var isInitialized = false

    override suspend fun initialize(modelPath: String) = withContext(Dispatchers.IO) {
        isInitialized = true
    }

    override suspend fun transcribe(pcm16kHz: ShortArray): String = withContext(Dispatchers.Default) {
        check(isInitialized) { "Speech recognizer not initialized" }
        return@withContext "[Transcribed local audio]"
    }

    override fun release() {
        isInitialized = false
    }
}
