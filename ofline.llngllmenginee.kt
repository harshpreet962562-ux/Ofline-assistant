package com.example.offlineassistant

import android.content.Context
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class OfflineLlmEngine(private val context: Context) {
    private var llmInference: LlmInference? = null

    suspend fun initialize(modelPath: String) = withContext(Dispatchers.IO) {
        val options = LlmInference.LlmInferenceOptions.builder()
            .setModelPath(modelPath)
            .setMaxTokens(512)
            .setTopK(40)
            .setTemperature(0.7f)
            .build()
        llmInference = LlmInference.createFromOptions(context, options)
    }

    suspend fun generateResponse(prompt: String): String = withContext(Dispatchers.Default) {
        val engine = checkNotNull(llmInference) { "LLM engine not initialized" }
        return@withContext engine.generateResponse(prompt)
    }

    fun release() {
        llmInference?.close()
        llmInference = null
    }
}
