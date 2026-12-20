
import kotlin.math.sqrt

class VoiceActivityDetector(
    private val sampleRate: Int = 16000,
    private val frameSizeSamples: Int = 480, // 30ms at 16kHz
    private val energyThreshold: Double = 0.015,
    private val silenceHangoverMs: Long = 700L
) {
    private var inSpeech = false
    private var silenceDurationMs = 0L
    private val utteranceBuffer = ArrayList<Short>()

    fun processFrame(frame: ShortArray): ShortArray? {
        val rms = calculateRms(frame)
        val frameMs = (frameSizeSamples * 1000L) / sampleRate
        val speechDetected = rms > energyThreshold

        if (speechDetected) {
            inSpeech = true
            silenceDurationMs = 0L
            for (s in frame) utteranceBuffer.add(s)
        } else if (inSpeech) {
            silenceDurationMs += frameMs
            for (s in frame) utteranceBuffer.add(s)
            if (silenceDurationMs >= silenceHangoverMs) {
                val completeUtterance = utteranceBuffer.toShortArray()
                reset()
                return completeUtterance
            }
        }
        return null
    }

    private fun calculateRms(frame: ShortArray): Double {
        var sum = 0.0
        for (sample in frame) {
            val normalized = sample / 32768.0
            sum += normalized * normalized
        }
        return sqrt(sum / frame.size)
    }

    fun reset() {
        inSpeech = false
        silenceDurationMs = 0L
        utteranceBuffer.clear()
    }
}
