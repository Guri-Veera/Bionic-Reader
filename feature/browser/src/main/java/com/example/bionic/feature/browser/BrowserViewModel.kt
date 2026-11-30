package com.example.bionic.feature.browser

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bionic.core.content.ArticleExtractor
import com.example.bionic.core.model.Article
import com.example.bionic.core.model.ReadingSettings
import com.example.bionic.core.model.SourceType
import com.example.bionic.data.repository.ArticleRepository
import com.example.bionic.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class BrowserViewModel @Inject constructor(
    private val articleRepository: ArticleRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    val settings: StateFlow<ReadingSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ReadingSettings())

    private val _bionifyPage = MutableStateFlow(true)
    val bionifyPage: StateFlow<Boolean> = _bionifyPage.asStateFlow()

    private val _isExtracting = MutableStateFlow(false)
    val isExtracting: StateFlow<Boolean> = _isExtracting.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private var progressJob: Job? = null

    fun toggleBionify() {
        _bionifyPage.value = !_bionifyPage.value
    }

    fun clearError() {
        _error.value = null
    }

    fun recordPageVisit(url: String, title: String, rawInnerText: String) {
        if (!url.startsWith("http://") && !url.startsWith("https://")) return
        val cleanTitle = title.trim().ifBlank { url }
        val paragraphs = rawInnerText
            .split(Regex("\\n+"))
            .map { it.trim() }
            .filter { it.length > 20 }
            .ifEmpty { listOf(cleanTitle) }

        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val article = Article(
                id = UUID.randomUUID().toString(),
                title = cleanTitle,
                sourceUrl = url,
                sourceType = SourceType.WEB,
                paragraphs = paragraphs,
                savedAt = now,
                lastReadAt = now
            )
            val saved = articleRepository.saveArticle(article)
            articleRepository.recordSession(saved.id, now, 0)
        }
    }

    fun updateScrollProgress(url: String, progress: Float) {
        if (!url.startsWith("http://") && !url.startsWith("https://")) return
        val clamped = progress.coerceIn(0f, 1f)
        progressJob?.cancel()
        progressJob = viewModelScope.launch {
            delay(350)
            val existing = articleRepository.getBySourceUrl(url) ?: return@launch
            articleRepository.updateProgress(existing.id, clamped, existing.currentParagraphIndex)
        }
    }

    suspend fun getSavedProgress(url: String): Float {
        return articleRepository.getBySourceUrl(url)?.readingProgress ?: 0f
    }

    fun openInReader(url: String, onOpenArticle: (String) -> Unit) {
        viewModelScope.launch {
            _isExtracting.value = true
            _error.value = null
            ArticleExtractor.fetchFromUrl(url)
                .onSuccess { article ->
                    val saved = articleRepository.saveArticle(article)
                    _isExtracting.value = false
                    onOpenArticle(saved.id)
                }
                .onFailure { err ->
                    _error.value = err.message ?: "Could not extract article"
                    _isExtracting.value = false
                }
        }
    }

    fun buildBionicInjectionJs(intensity: Float): String {
        val ratio = intensity.coerceIn(0.25f, 0.7f)
        return """
            (function() {
                if (!document.body) return;
                window.__bionicEnabled = true;
                var style = document.getElementById('bionic-reader-style');
                if (!style) {
                    style = document.createElement('style');
                    style.id = 'bionic-reader-style';
                    style.textContent =
                        'span.bionic-wrap { display: inline !important; margin: 0 !important; padding: 0 !important; gap: 0 !important; letter-spacing: inherit !important; white-space: inherit !important; }' +
                        'b.bionic-anchor { font-weight: 800 !important; display: inline !important; margin: 0 !important; padding: 0 !important; }';
                    document.head.appendChild(style);
                }
                var skipTags = { SCRIPT: 1, STYLE: 1, NOSCRIPT: 1, TEXTAREA: 1, INPUT: 1, CODE: 1, PRE: 1, SVG: 1 };
                function bionifyRoot(root) {
                    if (!window.__bionicEnabled || !root) return;
                    window.__bionicMutating = true;
                    try {
                        var walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT, null, false);
                        var nodes = [];
                        var node;
                        while ((node = walker.nextNode())) {
                            var p = node.parentElement;
                            if (p && !skipTags[p.tagName] && !p.isContentEditable && !p.closest('.bionic-wrap, .bionic-anchor') && node.nodeValue.trim().length > 0) {
                                nodes.push(node);
                            }
                        }
                        nodes.forEach(function(textNode) {
                            var text = textNode.nodeValue;
                            var wrapper = document.createElement('span');
                            wrapper.className = 'bionic-wrap';
                            var regex = /([A-Za-z0-9\u00C0-\u024F'’]+)|([^A-Za-z0-9\u00C0-\u024F'’]+)/g;
                            var match;
                            while ((match = regex.exec(text)) !== null) {
                                if (match[1]) {
                                    var word = match[1];
                                    var len = word.length <= 1 ? word.length : (word.length <= 3 ? 1 : Math.min(word.length - 1, Math.ceil(word.length * $ratio)));
                                    var b = document.createElement('b');
                                    b.className = 'bionic-anchor';
                                    b.textContent = word.slice(0, len);
                                    wrapper.appendChild(b);
                                    if (len < word.length) {
                                        wrapper.appendChild(document.createTextNode(word.slice(len)));
                                    }
                                } else {
                                    wrapper.appendChild(document.createTextNode(match[2]));
                                }
                            }
                            if (textNode.parentNode) {
                                textNode.parentNode.replaceChild(wrapper, textNode);
                            }
                        });
                    } finally {
                        window.__bionicMutating = false;
                    }
                }
                bionifyRoot(document.body);
                if (!window.__bionicObserver) {
                    var timer = null;
                    window.__bionicObserver = new MutationObserver(function(mutations) {
                        if (!window.__bionicEnabled || window.__bionicMutating) return;
                        var hasNew = mutations.some(function(m) { return m.addedNodes && m.addedNodes.length > 0; });
                        if (!hasNew) return;
                        clearTimeout(timer);
                        timer = setTimeout(function() { bionifyRoot(document.body); }, 150);
                    });
                    window.__bionicObserver.observe(document.body, { childList: true, subtree: true });
                }
            })();
        """.trimIndent()
    }

    fun buildRemoveBionicJs(): String = """
        (function() {
            window.__bionicEnabled = false;
            if (window.__bionicObserver) {
                window.__bionicObserver.disconnect();
                window.__bionicObserver = null;
            }
            var style = document.getElementById('bionic-reader-style');
            if (style) style.remove();
            document.querySelectorAll('span.bionic-wrap').forEach(function(span) {
                span.replaceWith(document.createTextNode(span.textContent));
            });
            document.querySelectorAll('b.bionic-anchor').forEach(function(b) {
                b.replaceWith(document.createTextNode(b.textContent));
            });
            if (document.body) document.body.normalize();
        })();
    """.trimIndent()
}
