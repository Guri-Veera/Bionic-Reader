package com.example.bionic.feature.reader

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bionic.core.model.*
import com.example.bionic.core.ocr.OcrExtractor
import com.example.bionic.core.pdf.PdfExtractor
import com.example.bionic.core.tts.TtsManager
import com.example.bionic.core.tts.TtsState
import com.example.bionic.data.repository.ArticleRepository
import com.example.bionic.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ReaderViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    @ApplicationContext private val context: Context,
    private val articleRepository: ArticleRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val articleId: String = checkNotNull(savedStateHandle["articleId"])
    private val ttsManager = TtsManager(context)

    private val _article = MutableStateFlow<Article?>(null)
    val article: StateFlow<Article?> = _article.asStateFlow()

    val settings: StateFlow<ReadingSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ReadingSettings())

    val ttsState: StateFlow<TtsState> = ttsManager.state

    private val _pdfVersion = MutableStateFlow(0)
    val pdfVersion: StateFlow<Int> = _pdfVersion.asStateFlow()

    private var pdfRegenJob: Job? = null
    private val sessionStart = System.currentTimeMillis()

    init {
        viewModelScope.launch {
            _article.value = articleRepository.getArticle(articleId)
        }
    }

    fun updateSettings(transform: (ReadingSettings) -> ReadingSettings) {
        val prev = settings.value
        val next = transform(prev)
        viewModelScope.launch {
            settingsRepository.update { next }
            val art = _article.value
            val bionicChanged = prev.bionicEnabled != next.bionicEnabled ||
                prev.bionicIntensity != next.bionicIntensity ||
                prev.boldStyle != next.boldStyle
            if (bionicChanged && !art?.localFilePath.isNullOrBlank()) {
                pdfRegenJob?.cancel()
                pdfRegenJob = viewModelScope.launch {
                    delay(300)
                    when (art!!.sourceType) {
                        SourceType.PDF -> {
                            val ok = PdfExtractor.regenerateBionicPdf(
                                context = context,
                                bionicPath = art.localFilePath!!,
                                bionicEnabled = next.bionicEnabled,
                                intensity = next.bionicIntensity,
                                boldStyle = next.boldStyle
                            )
                            if (ok) _pdfVersion.value++
                        }
                        SourceType.OCR -> {
                            OcrExtractor.regenerateBionicImage(
                                bionicImagePath = art.localFilePath!!,
                                bionicEnabled = next.bionicEnabled,
                                intensity = next.bionicIntensity,
                                boldStyle = next.boldStyle
                            )
                        }
                        else -> Unit
                    }
                }
            }
        }
    }

    fun toggleSaved() {
        val current = _article.value ?: return
        val newSaved = !current.isSaved
        _article.value = current.copy(isSaved = newSaved)
        viewModelScope.launch {
            articleRepository.toggleSaved(current.id, newSaved)
        }
    }

    fun updateProgress(firstVisibleIndex: Int, totalItems: Int) {
        val current = _article.value ?: return
        if (totalItems <= 0) return
        val progress = (firstVisibleIndex.toFloat() / (totalItems - 1).coerceAtLeast(1)).coerceIn(0f, 1f)
        _article.value = current.copy(
            readingProgress = progress,
            currentParagraphIndex = firstVisibleIndex
        )
        viewModelScope.launch {
            articleRepository.updateProgress(current.id, progress, firstVisibleIndex)
        }
    }

    fun toggleTts(startIndex: Int = 0) {
        val paragraphs = _article.value?.paragraphs ?: return
        if (ttsState.value.isSpeaking) {
            ttsManager.stop()
        } else {
            ttsManager.startReading(paragraphs, startIndex, settings.value.ttsSpeed)
        }
    }

    fun setTtsSpeed(speed: Float) {
        ttsManager.setSpeed(speed)
        updateSettings { it.copy(ttsSpeed = speed) }
    }

    override fun onCleared() {
        super.onCleared()
        val art = _article.value
        if (art != null) {
            val words = (art.wordCount * art.readingProgress).toInt().coerceAtLeast(0)
            viewModelScope.launch {
                articleRepository.recordSession(art.id, sessionStart, words)
            }
        }
        ttsManager.release()
    }
}
