package com.example.offlineassistant

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class OnDeviceAssistantManager(
    private val scope: CoroutineScope,
    private val vadDetector: VoiceActivityDetector,
    private val speechRecognizer: SpeechRecognizerEngine,
    private val llmEngine: OfflineLlmEngine
) {

    private val _assistantOutput = MutableSharedFlow<String>(replay = 0)
    val assistantOutput = _assistantOutput.asSharedFlow()

    private var isRunning = false

    private var isAuthorized = true // सुरक्षा फ़ीचर

    suspend fun initializeEngines(sttModelPath: String, llmModelPath: String) = withContext(Dispatchers.IO) {
        speechRecognizer.initialize(sttModelPath)
        llmEngine.initialize(llmModelPath)
        isRunning = true
    }

    suspend fun processIncomingAudio(pcmFrame: ShortArray) {
        if (!isRunning) return

        val completeUtterance = vadDetector.processFrame(pcmFrame) ?: return

        val transcription = speechRecognizer.transcribe(completeUtterance)

        // आपातकालीन सुरक्षा जाँच
        if (transcription.contains("emergency", ignoreCase = true)) {
            scope.launch {
                _assistantOutput.emit("EMERGENCY_ALERT_TRIGGERED")
            }
            return@launch
        }

        if (transcription.isNotBlank() && transcription != "[Transcribed local audio]") {
            if (isAuthorized) {
                val reply = llmEngine.generateResponse(transcription)
                scope.launch {
                    _assistantOutput.emit(reply)
                }
            }
        }
    }

    fun stop() {
        isRunning = false
        speechRecognizer.release()
        llmEngine.release()
    }
}
