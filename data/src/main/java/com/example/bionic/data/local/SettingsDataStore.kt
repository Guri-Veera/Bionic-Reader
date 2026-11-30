package com.example.bionic.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.bionic.core.model.BionicBoldStyle
import com.example.bionic.core.model.ReaderFontFamily
import com.example.bionic.core.model.ReaderTheme
import com.example.bionic.core.model.ReadingSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "bionic_settings")

@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val BIONIC_ENABLED = booleanPreferencesKey("bionic_enabled")
        val BIONIC_INTENSITY = floatPreferencesKey("bionic_intensity")
        val SACCADE_INTERVAL = intPreferencesKey("saccade_interval")
        val FONT_SIZE_SP = floatPreferencesKey("font_size_sp")
        val LINE_HEIGHT_MULTIPLIER = floatPreferencesKey("line_height_multiplier")
        val LETTER_SPACING_EM = floatPreferencesKey("letter_spacing_em")
        val PARAGRAPH_SPACING_DP = floatPreferencesKey("paragraph_spacing_dp")
        val READER_THEME = stringPreferencesKey("reader_theme")
        val FONT_FAMILY = stringPreferencesKey("font_family")
        val BOLD_STYLE = stringPreferencesKey("bold_style")
        val LINE_FOCUS = booleanPreferencesKey("line_focus")
        val PARAGRAPH_FOCUS = booleanPreferencesKey("paragraph_focus")
        val AUTO_SCROLL = booleanPreferencesKey("auto_scroll")
        val AUTO_SCROLL_SPEED = floatPreferencesKey("auto_scroll_speed")
        val TTS_SPEED = floatPreferencesKey("tts_speed")
        val FLOATING_BUBBLE = booleanPreferencesKey("floating_bubble")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val PREFER_ORIGINAL_PDF_VIEW = booleanPreferencesKey("prefer_original_pdf_view")
    }

    val settingsFlow: Flow<ReadingSettings> = context.dataStore.data.map { prefs ->
        ReadingSettings(
            bionicEnabled = prefs[Keys.BIONIC_ENABLED] ?: true,
            bionicIntensity = prefs[Keys.BIONIC_INTENSITY] ?: 0.45f,
            saccadeInterval = prefs[Keys.SACCADE_INTERVAL] ?: 1,
            fontSizeSp = prefs[Keys.FONT_SIZE_SP] ?: 17f,
            lineHeightMultiplier = prefs[Keys.LINE_HEIGHT_MULTIPLIER] ?: 1.6f,
            letterSpacingEm = prefs[Keys.LETTER_SPACING_EM] ?: 0.0f,
            paragraphSpacingDp = prefs[Keys.PARAGRAPH_SPACING_DP] ?: 16f,
            readerTheme = prefs[Keys.READER_THEME]?.let {
                runCatching { ReaderTheme.valueOf(it) }.getOrNull()
            } ?: ReaderTheme.ORGANIC_CREAM,
            fontFamily = prefs[Keys.FONT_FAMILY]?.let {
                runCatching { ReaderFontFamily.valueOf(it) }.getOrNull()
            } ?: ReaderFontFamily.FIGTREE,
            boldStyle = prefs[Keys.BOLD_STYLE]?.let {
                runCatching { BionicBoldStyle.valueOf(it) }.getOrNull()
            } ?: BionicBoldStyle.WEIGHT,
            lineFocusEnabled = prefs[Keys.LINE_FOCUS] ?: false,
            paragraphFocusEnabled = prefs[Keys.PARAGRAPH_FOCUS] ?: false,
            autoScrollEnabled = prefs[Keys.AUTO_SCROLL] ?: false,
            autoScrollSpeed = prefs[Keys.AUTO_SCROLL_SPEED] ?: 1.0f,
            ttsSpeed = prefs[Keys.TTS_SPEED] ?: 1.0f,
            floatingBubbleEnabled = prefs[Keys.FLOATING_BUBBLE] ?: false,
            onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
            preferOriginalPdfView = prefs[Keys.PREFER_ORIGINAL_PDF_VIEW] ?: true
        )
    }

    suspend fun update(transform: (ReadingSettings) -> ReadingSettings) {
        context.dataStore.edit { prefs ->
            val current = ReadingSettings(
                bionicEnabled = prefs[Keys.BIONIC_ENABLED] ?: true,
                bionicIntensity = prefs[Keys.BIONIC_INTENSITY] ?: 0.45f,
                saccadeInterval = prefs[Keys.SACCADE_INTERVAL] ?: 1,
                fontSizeSp = prefs[Keys.FONT_SIZE_SP] ?: 17f,
                lineHeightMultiplier = prefs[Keys.LINE_HEIGHT_MULTIPLIER] ?: 1.6f,
                letterSpacingEm = prefs[Keys.LETTER_SPACING_EM] ?: 0.0f,
                paragraphSpacingDp = prefs[Keys.PARAGRAPH_SPACING_DP] ?: 16f,
                readerTheme = prefs[Keys.READER_THEME]?.let {
                    runCatching { ReaderTheme.valueOf(it) }.getOrNull()
                } ?: ReaderTheme.ORGANIC_CREAM,
                fontFamily = prefs[Keys.FONT_FAMILY]?.let {
                    runCatching { ReaderFontFamily.valueOf(it) }.getOrNull()
                } ?: ReaderFontFamily.FIGTREE,
                boldStyle = prefs[Keys.BOLD_STYLE]?.let {
                    runCatching { BionicBoldStyle.valueOf(it) }.getOrNull()
                } ?: BionicBoldStyle.WEIGHT,
                lineFocusEnabled = prefs[Keys.LINE_FOCUS] ?: false,
                paragraphFocusEnabled = prefs[Keys.PARAGRAPH_FOCUS] ?: false,
                autoScrollEnabled = prefs[Keys.AUTO_SCROLL] ?: false,
                autoScrollSpeed = prefs[Keys.AUTO_SCROLL_SPEED] ?: 1.0f,
                ttsSpeed = prefs[Keys.TTS_SPEED] ?: 1.0f,
                floatingBubbleEnabled = prefs[Keys.FLOATING_BUBBLE] ?: false,
                onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
                preferOriginalPdfView = prefs[Keys.PREFER_ORIGINAL_PDF_VIEW] ?: true
            )
            val updated = transform(current)
            prefs[Keys.BIONIC_ENABLED] = updated.bionicEnabled
            prefs[Keys.BIONIC_INTENSITY] = updated.bionicIntensity
            prefs[Keys.SACCADE_INTERVAL] = updated.saccadeInterval
            prefs[Keys.FONT_SIZE_SP] = updated.fontSizeSp
            prefs[Keys.LINE_HEIGHT_MULTIPLIER] = updated.lineHeightMultiplier
            prefs[Keys.LETTER_SPACING_EM] = updated.letterSpacingEm
            prefs[Keys.PARAGRAPH_SPACING_DP] = updated.paragraphSpacingDp
            prefs[Keys.READER_THEME] = updated.readerTheme.name
            prefs[Keys.FONT_FAMILY] = updated.fontFamily.name
            prefs[Keys.BOLD_STYLE] = updated.boldStyle.name
            prefs[Keys.LINE_FOCUS] = updated.lineFocusEnabled
            prefs[Keys.PARAGRAPH_FOCUS] = updated.paragraphFocusEnabled
            prefs[Keys.AUTO_SCROLL] = updated.autoScrollEnabled
            prefs[Keys.AUTO_SCROLL_SPEED] = updated.autoScrollSpeed
            prefs[Keys.TTS_SPEED] = updated.ttsSpeed
            prefs[Keys.FLOATING_BUBBLE] = updated.floatingBubbleEnabled
            prefs[Keys.ONBOARDING_DONE] = updated.onboardingCompleted
            prefs[Keys.PREFER_ORIGINAL_PDF_VIEW] = updated.preferOriginalPdfView
        }
    }
}
