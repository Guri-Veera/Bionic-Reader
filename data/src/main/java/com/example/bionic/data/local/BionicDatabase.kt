package com.example.bionic.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        ArticleEntity::class,
        CollectionEntity::class,
        ReadingSessionEntity::class,
        AnnotationEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class BionicDatabase : RoomDatabase() {
    abstract fun articleDao(): ArticleDao
    abstract fun collectionDao(): CollectionDao
    abstract fun readingSessionDao(): ReadingSessionDao
    abstract fun annotationDao(): AnnotationDao
}
