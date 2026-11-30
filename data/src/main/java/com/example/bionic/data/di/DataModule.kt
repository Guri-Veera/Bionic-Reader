package com.example.bionic.data.di

import android.content.Context
import androidx.room.Room
import com.example.bionic.data.local.AnnotationDao
import com.example.bionic.data.local.ArticleDao
import com.example.bionic.data.local.BionicDatabase
import com.example.bionic.data.local.CollectionDao
import com.example.bionic.data.local.ReadingSessionDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): BionicDatabase =
        Room.databaseBuilder(context, BionicDatabase::class.java, "bionic_reader.db")
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideArticleDao(db: BionicDatabase): ArticleDao = db.articleDao()

    @Provides
    fun provideCollectionDao(db: BionicDatabase): CollectionDao = db.collectionDao()

    @Provides
    fun provideReadingSessionDao(db: BionicDatabase): ReadingSessionDao = db.readingSessionDao()

    @Provides
    fun provideAnnotationDao(db: BionicDatabase): AnnotationDao = db.annotationDao()
}
