package com.example.bionic.core.tts

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class TtsState(
    val isReady: Boolean = false,
    val isSpeaking: Boolean = false,
    val currentParagraphIndex: Int = -1,
    val speed: Float = 1.0f
)

class TtsManager(context: Context) {

    private val _state = MutableStateFlow(TtsState())
    val state: StateFlow<TtsState> = _state.asStateFlow()

    private var paragraphs: List<String> = emptyList()
    private var currentIndex: Int = 0

    private val tts: TextToSpeech = TextToSpeech(context.applicationContext) { status ->
        if (status == TextToSpeech.SUCCESS) {
            ttsInstance?.language = Locale.getDefault()
            _state.value = _state.value.copy(isReady = true)
        }
    }

    private var ttsInstance: TextToSpeech? = null

    init {
        ttsInstance = tts
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                val idx = utteranceId?.toIntOrNull() ?: return
                _state.value = _state.value.copy(isSpeaking = true, currentParagraphIndex = idx)
            }

            override fun onDone(utteranceId: String?) {
                val idx = utteranceId?.toIntOrNull() ?: return
                val next = idx + 1
                if (next < paragraphs.size && _state.value.isSpeaking) {
                    currentIndex = next
                    speakCurrent()
                } else {
                    _state.value = _state.value.copy(isSpeaking = false, currentParagraphIndex = -1)
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                _state.value = _state.value.copy(isSpeaking = false)
            }
        })
    }

    fun startReading(paragraphs: List<String>, startIndex: Int = 0, speed: Float = 1.0f) {
        if (!_state.value.isReady || paragraphs.isEmpty()) return
        this.paragraphs = paragraphs
        this.currentIndex = startIndex.coerceIn(0, paragraphs.lastIndex)
        setSpeed(speed)
        _state.value = _state.value.copy(isSpeaking = true, currentParagraphIndex = currentIndex)
        speakCurrent()
    }

    private fun speakCurrent() {
        val text = paragraphs.getOrNull(currentIndex) ?: return
        val params = Bundle()
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, currentIndex.toString())
    }

    fun setSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.5f)
        tts.setSpeechRate(clamped)
        _state.value = _state.value.copy(speed = clamped)
    }

    fun stop() {
        tts.stop()
        _state.value = _state.value.copy(isSpeaking = false, currentParagraphIndex = -1)
    }

    fun release() {
        tts.stop()
        tts.shutdown()
    }
}
