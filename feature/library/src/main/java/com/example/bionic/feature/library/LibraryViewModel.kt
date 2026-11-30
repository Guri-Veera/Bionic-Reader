package com.example.bionic.feature.library

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bionic.core.content.ArticleExtractor
import com.example.bionic.core.model.Article
import com.example.bionic.core.model.ReadingSession
import com.example.bionic.core.model.SourceType
import com.example.bionic.core.ocr.OcrExtractor
import com.example.bionic.core.pdf.PdfExtractor
import com.example.bionic.data.repository.ArticleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val SAMPLE_TEXT = """Reading long articles on a screen is hard when your attention keeps drifting. Bionic reading bolds the start of every word, giving your eyes an anchor so your brain can fill in the rest and keep moving.

Instead of fighting walls of text, BionicReader meets you where you are. You can browse websites with live bionic formatting, open PDFs, scan screenshots or textbook pages with offline OCR, or share any link straight from your browser.

Try tapping any paragraph while reading to enter Paragraph Focus mode, or tap the speaker icon to listen along with synchronized highlighting."""

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val articleRepository: ArticleRepository
) : ViewModel() {

    val lastReadArticle: StateFlow<Article?> = articleRepository.observeLastRead()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allArticles: StateFlow<List<Article>> = articleRepository.observeHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activityLog: StateFlow<List<Pair<ReadingSession, Article?>>> = combine(
        articleRepository.observeSessions(),
        allArticles
    ) { sessions, articles ->
        val byId = articles.associateBy { it.id }
        sessions.map { session -> session to byId[session.articleId] }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow<SourceType?>(null)
    val selectedFilter: StateFlow<SourceType?> = _selectedFilter.asStateFlow()

    private val _savedOnly = MutableStateFlow(false)
    val savedOnly: StateFlow<Boolean> = _savedOnly.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    val filteredArticles: StateFlow<List<Article>> = combine(
        allArticles,
        _searchQuery,
        _selectedFilter,
        _savedOnly
    ) { list, query, filter, saved ->
        list.filter { article ->
            val matchesQuery = query.isBlank() ||
                article.title.contains(query, ignoreCase = true) ||
                article.rawContent.contains(query, ignoreCase = true)
            val matchesFilter = filter == null || article.sourceType == filter
            val matchesSaved = !saved || article.isSaved
            matchesQuery && matchesFilter && matchesSaved
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilter(type: SourceType?) {
        _selectedFilter.value = type
    }

    fun setSavedOnly(saved: Boolean) {
        _savedOnly.value = saved
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun loadTextOrUrl(raw: String, onOpenArticle: (String) -> Unit) {
        if (raw.isBlank()) return
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            val urlMatch = Regex("https?://\\S+").find(raw)?.value
            if (urlMatch != null) {
                ArticleExtractor.fetchFromUrl(urlMatch)
                    .onSuccess { article ->
                        val saved = articleRepository.saveArticle(article)
                        _isLoading.value = false
                        onOpenArticle(saved.id)
                    }
                    .onFailure { err ->
                        _errorMessage.value = err.message ?: "Couldn't load that page"
                        _isLoading.value = false
                    }
            } else {
                val article = ArticleExtractor.fromPlainText(raw)
                val saved = articleRepository.saveArticle(article)
                _isLoading.value = false
                onOpenArticle(saved.id)
            }
        }
    }

    fun loadSample(onOpenArticle: (String) -> Unit) {
        viewModelScope.launch {
            val article = ArticleExtractor.fromPlainText(
                raw = SAMPLE_TEXT,
                title = "Welcome to BionicReader",
                sourceType = SourceType.PASTE
            )
            val saved = articleRepository.saveArticle(article)
            onOpenArticle(saved.id)
        }
    }

    fun openPdf(context: Context, uri: Uri, displayName: String?, onOpenArticle: (String) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            PdfExtractor.extractFromUri(context, uri, displayName)
                .onSuccess { article ->
                    val saved = articleRepository.saveArticle(article)
                    _isLoading.value = false
                    onOpenArticle(saved.id)
                }
                .onFailure { err ->
                    _errorMessage.value = err.message ?: "Could not read PDF"
                    _isLoading.value = false
                }
        }
    }

    fun openImageOcr(context: Context, uri: Uri, onOpenArticle: (String) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            OcrExtractor.extractFromUri(context, uri)
                .onSuccess { article ->
                    val saved = articleRepository.saveArticle(article)
                    _isLoading.value = false
                    onOpenArticle(saved.id)
                }
                .onFailure { err ->
                    _errorMessage.value = err.message ?: "Could not extract text from image"
                    _isLoading.value = false
                }
        }
    }

    fun toggleSaved(article: Article) {
        viewModelScope.launch {
            articleRepository.toggleSaved(article.id, !article.isSaved)
        }
    }

    fun deleteArticle(id: String) {
        viewModelScope.launch {
            articleRepository.deleteArticle(id)
        }
    }
}
