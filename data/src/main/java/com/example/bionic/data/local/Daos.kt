package com.example.bionic.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ArticleDao {
    @Query("SELECT * FROM articles ORDER BY lastReadAt DESC")
    fun observeAll(): Flow<List<ArticleEntity>>

    @Query("SELECT * FROM articles WHERE isSaved = 1 ORDER BY savedAt DESC")
    fun observeSaved(): Flow<List<ArticleEntity>>

    @Query("SELECT * FROM articles WHERE title LIKE '%' || :query || '%' OR rawContent LIKE '%' || :query || '%' ORDER BY lastReadAt DESC")
    fun search(query: String): Flow<List<ArticleEntity>>

    @Query("SELECT * FROM articles WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ArticleEntity?

    @Query("SELECT * FROM articles WHERE sourceUrl = :url LIMIT 1")
    suspend fun getBySourceUrl(url: String): ArticleEntity?

    @Query("SELECT * FROM articles WHERE contentHash = :hash LIMIT 1")
    suspend fun getByContentHash(hash: Int): ArticleEntity?

    @Query("SELECT * FROM articles ORDER BY lastReadAt DESC LIMIT 1")
    fun observeLastRead(): Flow<ArticleEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(article: ArticleEntity)

    @Query("UPDATE articles SET readingProgress = :progress, currentParagraphIndex = :paragraphIndex, lastReadAt = :lastReadAt WHERE id = :id")
    suspend fun updateProgress(id: String, progress: Float, paragraphIndex: Int, lastReadAt: Long)

    @Query("UPDATE articles SET isSaved = :isSaved WHERE id = :id")
    suspend fun updateSaved(id: String, isSaved: Boolean)

    @Query("DELETE FROM articles WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface CollectionDao {
    @Query("SELECT * FROM collections ORDER BY sortOrder ASC")
    fun observeAll(): Flow<List<CollectionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(collection: CollectionEntity)

    @Query("DELETE FROM collections WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ReadingSessionDao {
    @Query("SELECT * FROM reading_sessions ORDER BY startedAt DESC")
    fun observeAll(): Flow<List<ReadingSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: ReadingSessionEntity)
}

@Dao
interface AnnotationDao {
    @Query("SELECT * FROM annotations WHERE articleId = :articleId ORDER BY paragraphIndex ASC")
    fun observeForArticle(articleId: String): Flow<List<AnnotationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(annotation: AnnotationEntity)

    @Query("DELETE FROM annotations WHERE id = :id")
    suspend fun deleteById(id: String)
}
