package com.example.bionic.data.repository

import com.example.bionic.core.model.ReadingSettings
import com.example.bionic.data.local.SettingsDataStore
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepository @Inject constructor(
    private val dataStore: SettingsDataStore
) {
    val settings: Flow<ReadingSettings> = dataStore.settingsFlow

    suspend fun update(transform: (ReadingSettings) -> ReadingSettings) {
        dataStore.update(transform)
    }
}
