package com.example.bionic.core.model

enum class SourceType {
    WEB,
    PDF,
    OCR,
    PASTE,
    SHARE,
    SCREEN
}

data class Article(
    val id: String,
    val title: String,
    val sourceUrl: String? = null,
    val sourceType: SourceType = SourceType.PASTE,
    val paragraphs: List<String>,
    val rawContent: String = paragraphs.joinToString("\n\n"),
    val savedAt: Long = System.currentTimeMillis(),
    val lastReadAt: Long = System.currentTimeMillis(),
    val isSaved: Boolean = false,
    val readingProgress: Float = 0f,
    val currentParagraphIndex: Int = 0,
    val wordCount: Int = rawContent.split(Regex("\\s+")).count { it.isNotBlank() },
    val estimatedMinutes: Int = (wordCount / 220).coerceAtLeast(1),
    val localFilePath: String? = null
)

data class Collection(
    val id: String,
    val name: String,
    val colorHex: Long = 0xFFC67139,
    val sortOrder: Int = 0
)

data class ReadingSession(
    val id: String,
    val articleId: String,
    val startedAt: Long,
    val endedAt: Long,
    val wordsRead: Int
)

data class Annotation(
    val id: String,
    val articleId: String,
    val paragraphIndex: Int,
    val startOffset: Int,
    val endOffset: Int,
    val highlightColorHex: Long = 0xFFFFE1D0,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

enum class ReaderTheme(val label: String) {
    ORGANIC_CREAM("Warm Cream"),
    WARM_SEPIA("Soft Sepia"),
    SAGE_MIST("Sage Mist"),
    DARK_CHARCOAL("Calm Dark")
}

enum class ReaderFontFamily(val label: String) {
    FIGTREE("Clean Sans"),
    SERIF("Classic Serif"),
    MONOSPACE("Monospace"),
    LEXEND("Wide Spacing")
}

enum class BionicBoldStyle(val label: String) {
    WEIGHT("Bold Weight"),
    COLOR_TINT("Warm Tint"),
    UNDERLINE("Subtle Underline")
}

data class ReadingSettings(
    val bionicEnabled: Boolean = true,
    val bionicIntensity: Float = 0.45f,
    val saccadeInterval: Int = 1,
    val fontSizeSp: Float = 17f,
    val lineHeightMultiplier: Float = 1.6f,
    val letterSpacingEm: Float = 0.0f,
    val paragraphSpacingDp: Float = 16f,
    val readerTheme: ReaderTheme = ReaderTheme.ORGANIC_CREAM,
    val fontFamily: ReaderFontFamily = ReaderFontFamily.FIGTREE,
    val boldStyle: BionicBoldStyle = BionicBoldStyle.WEIGHT,
    val lineFocusEnabled: Boolean = false,
    val paragraphFocusEnabled: Boolean = false,
    val autoScrollEnabled: Boolean = false,
    val autoScrollSpeed: Float = 1.0f,
    val ttsSpeed: Float = 1.0f,
    val floatingBubbleEnabled: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val preferOriginalPdfView: Boolean = true
)
