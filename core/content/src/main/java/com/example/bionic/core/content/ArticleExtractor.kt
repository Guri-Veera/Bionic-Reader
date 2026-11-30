package com.example.bionic.core.content

import com.example.bionic.core.model.Article
import com.example.bionic.core.model.SourceType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.dankito.readability4j.Readability4J
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import java.util.UUID
import java.util.concurrent.TimeUnit

object ArticleExtractor {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun fetchFromUrl(url: String): Result<Article> = withContext(Dispatchers.IO) {
        runCatching {
            val normalizedUrl = if (url.startsWith("http://") || url.startsWith("https://")) {
                url
            } else {
                "https://$url"
            }

            val request = Request.Builder()
                .url(normalizedUrl)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
                )
                .build()

            val html = client.newCall(request).execute().use { response ->
                require(response.isSuccessful) { "Page returned HTTP ${response.code}" }
                response.body?.string() ?: throw IllegalStateException("Empty response body")
            }

            extractFromHtml(html, normalizedUrl)
        }
    }

    fun extractFromHtml(html: String, url: String): Article {
        val readability = Readability4J(url, html)
        val parsed = readability.parse()

        val title = parsed.title?.takeIf { it.isNotBlank() }
            ?: Jsoup.parse(html).title().ifBlank { url }

        val contentHtml = parsed.content
        val paragraphs = if (!contentHtml.isNullOrBlank()) {
            val doc = Jsoup.parse(contentHtml)
            doc.select("p, h1, h2, h3, li, blockquote")
                .map { it.text().trim() }
                .filter { it.length > 20 }
                .distinct()
        } else {
            emptyList()
        }

        val fallbackParagraphs = if (paragraphs.isEmpty()) {
            val doc = Jsoup.parse(html)
            val root = doc.selectFirst("article") ?: doc.selectFirst("main") ?: doc.body()
            root?.select("p")
                ?.map { it.text().trim() }
                ?.filter { it.length > 35 }
                ?: emptyList()
        } else {
            paragraphs
        }

        require(fallbackParagraphs.isNotEmpty()) {
            "Couldn't find readable article text on this page"
        }

        return Article(
            id = UUID.randomUUID().toString(),
            title = title.trim(),
            sourceUrl = url,
            sourceType = SourceType.WEB,
            paragraphs = fallbackParagraphs
        )
    }

    fun fromPlainText(raw: String, title: String = "Pasted text", sourceType: SourceType = SourceType.PASTE): Article {
        val paras = raw.split(Regex("\\n\\s*\\n"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty { listOf(raw.trim()) }

        return Article(
            id = UUID.randomUUID().toString(),
            title = title,
            sourceType = sourceType,
            paragraphs = paras
        )
    }
}
