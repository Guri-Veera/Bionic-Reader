package com.example.bionic.data.repository

import com.example.bionic.core.model.Annotation
import com.example.bionic.core.model.Article
import com.example.bionic.core.model.ReadingSession
import com.example.bionic.data.local.AnnotationDao
import com.example.bionic.data.local.AnnotationEntity
import com.example.bionic.data.local.ArticleDao
import com.example.bionic.data.local.ArticleEntity
import com.example.bionic.data.local.ReadingSessionDao
import com.example.bionic.data.local.ReadingSessionEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ArticleRepository @Inject constructor(
    private val articleDao: ArticleDao,
    private val sessionDao: ReadingSessionDao,
    private val annotationDao: AnnotationDao
) {
    fun observeHistory(): Flow<List<Article>> =
        articleDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeSaved(): Flow<List<Article>> =
        articleDao.observeSaved().map { list -> list.map { it.toDomain() } }

    fun observeLastRead(): Flow<Article?> =
        articleDao.observeLastRead().map { it?.toDomain() }

    fun search(query: String): Flow<List<Article>> =
        articleDao.search(query).map { list -> list.map { it.toDomain() } }

    suspend fun getArticle(id: String): Article? =
        articleDao.getById(id)?.toDomain()

    suspend fun getBySourceUrl(url: String): Article? =
        articleDao.getBySourceUrl(url)?.toDomain()

    suspend fun saveArticle(article: Article): Article {
        val now = System.currentTimeMillis()
        val contentHash = article.rawContent.hashCode()
        val existing = article.sourceUrl?.takeIf { it.isNotBlank() }?.let { articleDao.getBySourceUrl(it) }
            ?: articleDao.getByContentHash(contentHash)

        val resolved = if (existing != null) {
            val updated = existing.copy(
                title = article.title.ifBlank { existing.title },
                rawContent = article.paragraphs.joinToString("\n\n").ifBlank { existing.rawContent },
                lastReadAt = now,
                wordCount = article.wordCount,
                estimatedMinutes = article.estimatedMinutes,
                contentHash = contentHash,
                localFilePath = article.localFilePath ?: existing.localFilePath
            )
            articleDao.upsert(updated)
            updated.toDomain()
        } else {
            val entity = ArticleEntity.fromDomain(article.copy(lastReadAt = now))
            articleDao.upsert(entity)
            entity.toDomain()
        }
        return resolved
    }

    suspend fun toggleSaved(id: String, isSaved: Boolean) {
        articleDao.updateSaved(id, isSaved)
    }

    suspend fun updateProgress(id: String, progress: Float, paragraphIndex: Int) {
        articleDao.updateProgress(id, progress.coerceIn(0f, 1f), paragraphIndex, System.currentTimeMillis())
    }

    suspend fun deleteArticle(id: String) {
        articleDao.deleteById(id)
    }

    fun observeSessions(): Flow<List<ReadingSession>> =
        sessionDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun recordSession(articleId: String, startedAt: Long, wordsRead: Int) {
        sessionDao.insert(
            ReadingSessionEntity(
                id = UUID.randomUUID().toString(),
                articleId = articleId,
                startedAt = startedAt,
                endedAt = System.currentTimeMillis(),
                wordsRead = wordsRead
            )
        )
    }

    fun observeAnnotations(articleId: String): Flow<List<Annotation>> =
        annotationDao.observeForArticle(articleId).map { list -> list.map { it.toDomain() } }

    suspend fun addAnnotation(annotation: Annotation) {
        annotationDao.upsert(
            AnnotationEntity(
                id = annotation.id,
                articleId = annotation.articleId,
                paragraphIndex = annotation.paragraphIndex,
                startOffset = annotation.startOffset,
                endOffset = annotation.endOffset,
                highlightColorHex = annotation.highlightColorHex,
                note = annotation.note,
                createdAt = annotation.createdAt
            )
        )
    }

    suspend fun deleteAnnotation(id: String) {
        annotationDao.deleteById(id)
    }
}
