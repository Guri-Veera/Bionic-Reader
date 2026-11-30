package com.example.bionic.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.bionic.core.model.Annotation
import com.example.bionic.core.model.Article
import com.example.bionic.core.model.Collection
import com.example.bionic.core.model.ReadingSession
import com.example.bionic.core.model.SourceType

@Entity(tableName = "articles")
data class ArticleEntity(
    @PrimaryKey val id: String,
    val title: String,
    val sourceUrl: String?,
    val sourceType: String,
    val rawContent: String,
    val savedAt: Long,
    val lastReadAt: Long,
    val isSaved: Boolean,
    val readingProgress: Float,
    val currentParagraphIndex: Int,
    val wordCount: Int,
    val estimatedMinutes: Int,
    val collectionId: String? = null,
    val contentHash: Int = rawContent.hashCode(),
    val localFilePath: String? = null
) {
    fun toDomain(): Article = Article(
        id = id,
        title = title,
        sourceUrl = sourceUrl,
        sourceType = runCatching { SourceType.valueOf(sourceType) }.getOrDefault(SourceType.PASTE),
        paragraphs = rawContent.split("\n\n").filter { it.isNotBlank() },
        rawContent = rawContent,
        savedAt = savedAt,
        lastReadAt = lastReadAt,
        isSaved = isSaved,
        readingProgress = readingProgress,
        currentParagraphIndex = currentParagraphIndex,
        wordCount = wordCount,
        estimatedMinutes = estimatedMinutes,
        localFilePath = localFilePath
    )

    companion object {
        fun fromDomain(article: Article, collectionId: String? = null): ArticleEntity = ArticleEntity(
            id = article.id,
            title = article.title,
            sourceUrl = article.sourceUrl,
            sourceType = article.sourceType.name,
            rawContent = article.paragraphs.joinToString("\n\n"),
            savedAt = article.savedAt,
            lastReadAt = article.lastReadAt,
            isSaved = article.isSaved,
            readingProgress = article.readingProgress,
            currentParagraphIndex = article.currentParagraphIndex,
            wordCount = article.wordCount,
            estimatedMinutes = article.estimatedMinutes,
            collectionId = collectionId,
            localFilePath = article.localFilePath
        )
    }
}

@Entity(tableName = "collections")
data class CollectionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorHex: Long,
    val sortOrder: Int
) {
    fun toDomain(): Collection = Collection(id, name, colorHex, sortOrder)
}

@Entity(tableName = "reading_sessions")
data class ReadingSessionEntity(
    @PrimaryKey val id: String,
    val articleId: String,
    val startedAt: Long,
    val endedAt: Long,
    val wordsRead: Int
) {
    fun toDomain(): ReadingSession = ReadingSession(id, articleId, startedAt, endedAt, wordsRead)
}

@Entity(tableName = "annotations")
data class AnnotationEntity(
    @PrimaryKey val id: String,
    val articleId: String,
    val paragraphIndex: Int,
    val startOffset: Int,
    val endOffset: Int,
    val highlightColorHex: Long,
    val note: String,
    val createdAt: Long
) {
    fun toDomain(): Annotation = Annotation(
        id, articleId, paragraphIndex, startOffset, endOffset, highlightColorHex, note, createdAt
    )
}
