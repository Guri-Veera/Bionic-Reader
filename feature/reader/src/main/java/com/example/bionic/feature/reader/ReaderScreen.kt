package com.example.bionic.feature.reader

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.bionic.core.bionic.BionicCore
import com.example.bionic.core.model.BionicBoldStyle
import com.example.bionic.core.model.ReaderFontFamily
import com.example.bionic.core.model.ReaderTheme
import com.example.bionic.core.model.ReadingSettings
import com.example.bionic.core.model.SourceType
import com.example.bionic.core.ocr.OcrExtractor
import com.example.bionic.core.pdf.PdfExtractor
import com.example.bionic.ui.components.CardKicker
import com.example.bionic.ui.components.OrganicCard
import com.example.bionic.ui.components.OrganicSwitch
import com.example.bionic.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    onBack: () -> Unit,
    viewModel: ReaderViewModel = hiltViewModel()
) {
    val article by viewModel.article.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()
    val pdfVersion by viewModel.pdfVersion.collectAsStateWithLifecycle()

    var showCustomizeSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var focusedParagraphIndex by remember { mutableIntStateOf(0) }
    val context = LocalContext.current

    val listState = rememberLazyListState()
    val currentArticle = article
    val hasLocalPdf = currentArticle?.sourceType == SourceType.PDF &&
        !currentArticle.localFilePath.isNullOrBlank() &&
        File(currentArticle.localFilePath!!).exists()
    val hasLocalImage = currentArticle?.sourceType == SourceType.OCR &&
        !currentArticle.localFilePath.isNullOrBlank() &&
        File(currentArticle.localFilePath!!).exists()
    var showOriginalPdf by remember(currentArticle?.id, settings.preferOriginalPdfView) {
        mutableStateOf(hasLocalPdf && settings.preferOriginalPdfView)
    }
    var showOriginalImage by remember(currentArticle?.id) {
        mutableStateOf(hasLocalImage)
    }

    val downloadPdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { destUri: Uri? ->
        val srcPath = currentArticle?.localFilePath
        if (destUri != null && !srcPath.isNullOrBlank()) {
            runCatching {
                context.contentResolver.openOutputStream(destUri)?.use { out ->
                    File(srcPath).inputStream().use { it.copyTo(out) }
                }
            }.onSuccess {
                Toast.makeText(context, "Bionic PDF saved to device", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, "Could not save PDF", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val downloadImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) { destUri: Uri? ->
        val srcPath = currentArticle?.localFilePath
        if (destUri != null && !srcPath.isNullOrBlank()) {
            runCatching {
                context.contentResolver.openOutputStream(destUri)?.use { out ->
                    File(srcPath).inputStream().use { it.copyTo(out) }
                }
            }.onSuccess {
                Toast.makeText(context, "Bionic image saved to device", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, "Could not save image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val (bgColor, textColor, secondaryTextColor) = when (settings.readerTheme) {
        ReaderTheme.ORGANIC_CREAM -> Triple(ColorBg, ColorText, Neutral700)
        ReaderTheme.WARM_SEPIA -> Triple(ReaderSepiaBg, ReaderSepiaText, Neutral700)
        ReaderTheme.SAGE_MIST -> Triple(ReaderSageBg, ReaderSageText, Accent2_700)
        ReaderTheme.DARK_CHARCOAL -> Triple(ReaderDarkBg, ReaderDarkText, Neutral300)
    }

    val composeFontFamily = when (settings.fontFamily) {
        ReaderFontFamily.FIGTREE -> FontFamily.SansSerif
        ReaderFontFamily.SERIF -> FontFamily.Serif
        ReaderFontFamily.MONOSPACE -> FontFamily.Monospace
        ReaderFontFamily.LEXEND -> FontFamily.SansSerif
    }

    // Restore saved scroll position once article loads
    LaunchedEffect(currentArticle?.id) {
        currentArticle?.let {
            if (it.currentParagraphIndex > 0) {
                listState.scrollToItem(it.currentParagraphIndex)
                focusedParagraphIndex = it.currentParagraphIndex
            }
        }
    }

    // Track scroll progress automatically
    LaunchedEffect(listState.firstVisibleItemIndex, currentArticle?.paragraphs?.size) {
        currentArticle?.let { art ->
            viewModel.updateProgress(listState.firstVisibleItemIndex, art.paragraphs.size)
        }
    }

    // Smooth auto-scroll when enabled
    LaunchedEffect(settings.autoScrollEnabled, settings.autoScrollSpeed) {
        if (settings.autoScrollEnabled) {
            while (true) {
                listState.scrollBy(1.4f * settings.autoScrollSpeed)
                delay(16L)
            }
        }
    }

    // Follow TTS paragraph
    LaunchedEffect(ttsState.currentParagraphIndex) {
        if (ttsState.isSpeaking && ttsState.currentParagraphIndex >= 0) {
            focusedParagraphIndex = ttsState.currentParagraphIndex
            listState.animateScrollToItem(ttsState.currentParagraphIndex + 1)
        }
    }

    Scaffold(
        containerColor = bgColor,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(bgColor)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Space.s2, vertical = Space.s2),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                            tint = textColor
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentArticle?.title ?: "Loading…",
                            style = OrganicType.Title.copy(color = textColor),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        currentArticle?.let { art ->
                            val remainingMin = ((1f - art.readingProgress) * art.estimatedMinutes)
                                .toInt().coerceAtLeast(1)
                            Text(
                                text = "~$remainingMin min left · ${(art.readingProgress * 100).toInt()}%",
                                style = OrganicType.BodyM.copy(color = secondaryTextColor)
                            )
                        }
                    }
                    if (hasLocalPdf) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(Radius.pill))
                                .background(if (showOriginalPdf) ColorAccent else Neutral200)
                                .clickable { showOriginalPdf = !showOriginalPdf }
                                .padding(horizontal = Space.s3, vertical = Space.s1)
                        ) {
                            Text(
                                text = if (showOriginalPdf) "PDF" else "Text",
                                style = OrganicType.Label.copy(
                                    color = if (showOriginalPdf) Neutral100 else ColorText,
                                    fontSize = 11.5.sp
                                )
                            )
                        }
                        IconButton(onClick = {
                            downloadPdfLauncher.launch("${currentArticle?.title ?: "document"}_bionic.pdf")
                        }) {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = "Download bionic PDF",
                                tint = textColor
                            )
                        }
                    } else if (hasLocalImage) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(Radius.pill))
                                .background(if (showOriginalImage) ColorAccent else Neutral200)
                                .clickable { showOriginalImage = !showOriginalImage }
                                .padding(horizontal = Space.s3, vertical = Space.s1)
                        ) {
                            Text(
                                text = if (showOriginalImage) "Image" else "Text",
                                style = OrganicType.Label.copy(
                                    color = if (showOriginalImage) Neutral100 else ColorText,
                                    fontSize = 11.5.sp
                                )
                            )
                        }
                        IconButton(onClick = {
                            downloadImageLauncher.launch("${currentArticle?.title ?: "scanned_image"}_bionic.png")
                        }) {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = "Download bionic image",
                                tint = textColor
                            )
                        }
                    } else {
                        IconButton(onClick = { viewModel.toggleTts(focusedParagraphIndex) }) {
                            Icon(
                                imageVector = if (ttsState.isSpeaking) Icons.Outlined.StopCircle else Icons.Outlined.VolumeUp,
                                contentDescription = "Read aloud",
                                tint = if (ttsState.isSpeaking) ColorAccent else textColor
                            )
                        }
                    }
                    IconButton(onClick = { viewModel.toggleSaved() }) {
                        Icon(
                            imageVector = if (currentArticle?.isSaved == true) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "Save article",
                            tint = if (currentArticle?.isSaved == true) ColorAccent else textColor
                        )
                    }
                    IconButton(onClick = { showCustomizeSheet = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = "Customize reading",
                            tint = textColor
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { currentArticle?.readingProgress ?: 0f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = ColorAccent2,
                    trackColor = textColor.copy(alpha = 0.08f)
                )
            }
        }
    ) { padding ->
        if (currentArticle == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = ColorAccent)
            }
        } else if (hasLocalPdf && showOriginalPdf) {
            InAppPdfPreview(
                pdfPath = currentArticle.localFilePath!!,
                bionicEnabled = settings.bionicEnabled,
                bionicIntensity = settings.bionicIntensity,
                boldStyle = settings.boldStyle,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                onPageProgress = { pageIdx, pageCount ->
                    viewModel.updateProgress(pageIdx, pageCount)
                }
            )
        } else if (hasLocalImage && showOriginalImage) {
            InAppImagePreview(
                imagePath = currentArticle.localFilePath!!,
                bionicEnabled = settings.bionicEnabled,
                bionicIntensity = settings.bionicIntensity,
                boldStyle = settings.boldStyle,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            )
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(
                    horizontal = Space.screenHorizontal,
                    vertical = Space.s5
                ),
                verticalArrangement = Arrangement.spacedBy(settings.paragraphSpacingDp.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(Space.s2)) {
                        CardKicker(currentArticle.sourceType.name)
                        Text(
                            text = currentArticle.title,
                            style = OrganicType.HeadingM.copy(color = textColor)
                        )
                        HorizontalDivider(color = textColor.copy(alpha = 0.14f))
                    }
                }

                itemsIndexed(currentArticle.paragraphs) { index, paragraph ->
                    val isTtsActive = ttsState.isSpeaking && ttsState.currentParagraphIndex == index
                    val isFocused = !settings.paragraphFocusEnabled || focusedParagraphIndex == index
                    val paragraphAlpha = if (isFocused) 1f else 0.32f

                    val annotatedText = remember(
                        paragraph,
                        settings.bionicEnabled,
                        settings.bionicIntensity,
                        settings.saccadeInterval,
                        settings.boldStyle,
                        textColor
                    ) {
                        if (!settings.bionicEnabled) {
                            buildAnnotatedString { append(paragraph) }
                        } else {
                            buildAnnotatedString {
                                BionicCore.segments(
                                    text = paragraph,
                                    intensity = settings.bionicIntensity,
                                    saccadeInterval = settings.saccadeInterval
                                ).forEach { seg ->
                                    if (seg.bold) {
                                        val spanStyle = when (settings.boldStyle) {
                                            BionicBoldStyle.WEIGHT -> SpanStyle(
                                                fontWeight = FontWeight.ExtraBold,
                                                color = textColor
                                            )
                                            BionicBoldStyle.COLOR_TINT -> SpanStyle(
                                                fontWeight = FontWeight.Bold,
                                                color = ColorAccent
                                            )
                                            BionicBoldStyle.UNDERLINE -> SpanStyle(
                                                fontWeight = FontWeight.Bold,
                                                textDecoration = TextDecoration.Underline,
                                                color = textColor
                                            )
                                        }
                                        withStyle(spanStyle) { append(seg.text) }
                                    } else {
                                        withStyle(
                                            SpanStyle(
                                                fontWeight = FontWeight.Normal,
                                                color = textColor.copy(alpha = 0.84f)
                                            )
                                        ) {
                                            append(seg.text)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val letterSpacing = if (settings.fontFamily == ReaderFontFamily.LEXEND) {
                        0.04.em
                    } else {
                        settings.letterSpacingEm.em
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(paragraphAlpha)
                            .clip(RoundedCornerShape(Radius.md))
                            .then(
                                if (isTtsActive) {
                                    Modifier
                                        .background(Accent2_200.copy(alpha = 0.55f))
                                        .padding(Space.s3)
                                } else {
                                    Modifier
                                }
                            )
                            .clickable { focusedParagraphIndex = index }
                    ) {
                        Text(
                            text = annotatedText,
                            fontFamily = composeFontFamily,
                            fontSize = settings.fontSizeSp.sp,
                            lineHeight = (settings.fontSizeSp * settings.lineHeightMultiplier).sp,
                            letterSpacing = letterSpacing
                        )
                    }
                }

                item {
                    Spacer(Modifier.height(Space.s8))
                }
            }
        }
    }

    if (showCustomizeSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCustomizeSheet = false },
            sheetState = sheetState,
            containerColor = ColorBg
        ) {
            ReaderCustomizeSheet(
                settings = settings,
                isPdfMode = (hasLocalPdf && showOriginalPdf) || (hasLocalImage && showOriginalImage),
                onSwitchToTextView = {
                    showOriginalPdf = false
                    showOriginalImage = false
                    showCustomizeSheet = false
                },
                onUpdate = { viewModel.updateSettings(it) },
                onTtsSpeedChange = { viewModel.setTtsSpeed(it) }
            )
        }
    }
}

@Composable
private fun ReaderCustomizeSheet(
    settings: ReadingSettings,
    isPdfMode: Boolean,
    onSwitchToTextView: () -> Unit,
    onUpdate: ((ReadingSettings) -> ReadingSettings) -> Unit,
    onTtsSpeedChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Space.screenHorizontal)
            .padding(bottom = Space.s8),
        verticalArrangement = Arrangement.spacedBy(Space.s4)
    ) {
        Text("Reading Comfort", style = OrganicType.HeadingS)

        if (isPdfMode) {
            OrganicCard(containerColor = Accent2_100) {
                CardKicker("PDF PREVIEW MODE", color = Accent2_800)
                Spacer(Modifier.height(Space.s1))
                Text(
                    "Bionic Anchors, Anchor Strength, and Bold Style update your PDF preview & downloads live. Switch to Text View for font size, themes, and focus aids.",
                    style = OrganicType.BodyM.copy(color = Accent2_800)
                )
                Spacer(Modifier.height(Space.s2))
                Text(
                    text = "Switch to Text View →",
                    style = OrganicType.Label.copy(color = ColorAccent),
                    modifier = Modifier.clickable(onClick = onSwitchToTextView)
                )
            }
        }

        OrganicCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Bionic Anchors", style = OrganicType.Title)
                    Text("Bold word prefixes for focus", style = OrganicType.BodyM)
                }
                OrganicSwitch(
                    checked = settings.bionicEnabled,
                    onCheckedChange = { on -> onUpdate { it.copy(bionicEnabled = on) } }
                )
            }

            if (settings.bionicEnabled) {
                Spacer(Modifier.height(Space.s3))
                CardKicker("ANCHOR STRENGTH: ${(settings.bionicIntensity * 100).toInt()}%")
                Slider(
                    value = settings.bionicIntensity,
                    onValueChange = { v -> onUpdate { it.copy(bionicIntensity = v) } },
                    valueRange = 0.25f..0.75f,
                    colors = SliderDefaults.colors(thumbColor = ColorAccent, activeTrackColor = ColorAccent)
                )

                Spacer(Modifier.height(Space.s2))
                CardKicker("BOLD STYLE")
                Spacer(Modifier.height(Space.s2))
                Row(horizontalArrangement = Arrangement.spacedBy(Space.s2)) {
                    BionicBoldStyle.entries.forEach { style ->
                        ChoiceChip(
                            label = style.label,
                            selected = settings.boldStyle == style,
                            onClick = { onUpdate { it.copy(boldStyle = style) } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        OrganicCard {
            CardKicker("TEXT SIZE: ${settings.fontSizeSp.toInt()} SP")
            Slider(
                value = settings.fontSizeSp,
                onValueChange = { v -> onUpdate { it.copy(fontSizeSp = v) } },
                valueRange = 14f..28f,
                colors = SliderDefaults.colors(thumbColor = ColorAccent, activeTrackColor = ColorAccent)
            )
            CardKicker("LINE SPACING: ${String.format("%.1f", settings.lineHeightMultiplier)}×")
            Slider(
                value = settings.lineHeightMultiplier,
                onValueChange = { v -> onUpdate { it.copy(lineHeightMultiplier = v) } },
                valueRange = 1.3f..2.2f,
                colors = SliderDefaults.colors(thumbColor = ColorAccent, activeTrackColor = ColorAccent)
            )

            Spacer(Modifier.height(Space.s2))
            CardKicker("SURFACE THEME")
            Spacer(Modifier.height(Space.s2))
            Row(horizontalArrangement = Arrangement.spacedBy(Space.s2)) {
                ReaderTheme.entries.forEach { theme ->
                    ChoiceChip(
                        label = theme.label.split(" ").last(),
                        selected = settings.readerTheme == theme,
                        onClick = { onUpdate { it.copy(readerTheme = theme) } },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        OrganicCard {
            CardKicker("ADHD FOCUS AIDS")
            Spacer(Modifier.height(Space.s3))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Paragraph Focus", style = OrganicType.Title)
                    Text("Tap a paragraph to spotlight it", style = OrganicType.BodyM)
                }
                OrganicSwitch(
                    checked = settings.paragraphFocusEnabled,
                    onCheckedChange = { on -> onUpdate { it.copy(paragraphFocusEnabled = on) } }
                )
            }
            Spacer(Modifier.height(Space.s3))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Auto-Scroll", style = OrganicType.Title)
                    Text("Gentle steady pacing", style = OrganicType.BodyM)
                }
                OrganicSwitch(
                    checked = settings.autoScrollEnabled,
                    onCheckedChange = { on -> onUpdate { it.copy(autoScrollEnabled = on) } }
                )
            }
            Spacer(Modifier.height(Space.s3))
            CardKicker("VOICE SPEED: ${String.format("%.1f", settings.ttsSpeed)}×")
            Slider(
                value = settings.ttsSpeed,
                onValueChange = onTtsSpeedChange,
                valueRange = 0.6f..2.0f,
                colors = SliderDefaults.colors(thumbColor = ColorAccent2, activeTrackColor = ColorAccent2)
            )
        }
    }
}

@Composable
private fun ChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(Radius.pill))
            .background(if (selected) ColorAccent else Neutral100)
            .border(1.dp, if (selected) ColorAccent else ColorDivider, RoundedCornerShape(Radius.pill))
            .clickable(onClick = onClick)
            .padding(vertical = Space.s2, horizontal = Space.s2),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = OrganicType.Label.copy(
                color = if (selected) Neutral100 else ColorText,
                fontSize = 11.5.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun InAppImagePreview(
    imagePath: String,
    bionicEnabled: Boolean,
    bionicIntensity: Float,
    boldStyle: BionicBoldStyle,
    modifier: Modifier = Modifier
) {
    var bitmap by remember(imagePath) { mutableStateOf<Bitmap?>(null) }
    var wordBoxes by remember(imagePath) { mutableStateOf<List<OcrExtractor.OcrWordBox>>(emptyList()) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(imagePath) {
        val origFile = File(imagePath.replace("_bionic.png", "_orig.png"))
        val target = if (origFile.exists()) origFile else File(imagePath)
        bitmap = withContext(Dispatchers.IO) {
            if (target.exists()) BitmapFactory.decodeFile(target.absolutePath) else null
        }
        wordBoxes = OcrExtractor.loadWordBoxes(imagePath)
    }

    val bmp = bitmap
    if (bmp == null) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = ColorAccent)
        }
    } else {
        Box(
            modifier = modifier
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(1f, 4f)
                        scale = nextScale
                        offset = if (nextScale > 1f) offset + pan else Offset.Zero
                    }
                }
                .padding(Space.s3),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    }
                    .clip(RoundedCornerShape(Radius.md))
                    .border(1.dp, ColorDivider, RoundedCornerShape(Radius.md))
            ) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Scanned Image with Bionic Overlay",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.fillMaxWidth()
                )
                if (bionicEnabled && wordBoxes.isNotEmpty()) {
                    val highlightColor = when (boldStyle) {
                        BionicBoldStyle.WEIGHT -> ColorText.copy(alpha = 0.22f)
                        BionicBoldStyle.COLOR_TINT -> ColorAccent.copy(alpha = 0.26f)
                        BionicBoldStyle.UNDERLINE -> Color.Transparent
                    }
                    val underlineColor = when (boldStyle) {
                        BionicBoldStyle.WEIGHT -> ColorText.copy(alpha = 0.72f)
                        BionicBoldStyle.COLOR_TINT -> ColorAccent.copy(alpha = 0.85f)
                        BionicBoldStyle.UNDERLINE -> ColorText.copy(alpha = 0.90f)
                    }
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val sx = size.width / bmp.width.toFloat().coerceAtLeast(1f)
                        val sy = size.height / bmp.height.toFloat().coerceAtLeast(1f)
                        for (box in wordBoxes) {
                            val boldCount = BionicCore.boldLength(box.charCount, bionicIntensity).coerceIn(1, box.charCount)
                            val prefixW = (box.right - box.left) * (boldCount.toFloat() / box.charCount)
                            val left = box.left * sx
                            val top = box.top * sy
                            val wPx = prefixW * sx
                            val hPx = (box.bottom - box.top) * sy
                            if (highlightColor != Color.Transparent) {
                                drawRoundRect(
                                    color = highlightColor,
                                    topLeft = Offset(left, top),
                                    size = Size(wPx, hPx),
                                    cornerRadius = CornerRadius(3f, 3f)
                                )
                            }
                            drawLine(
                                color = underlineColor,
                                start = Offset(left, top + hPx),
                                end = Offset(left + wPx, top + hPx),
                                strokeWidth = (hPx * 0.14f).coerceIn(2f, 5f)
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class RenderedPdfPage(
    val bitmap: Bitmap,
    val pointWidth: Float,
    val pointHeight: Float
)

@Composable
private fun InAppPdfPreview(
    pdfPath: String,
    bionicEnabled: Boolean,
    bionicIntensity: Float,
    boldStyle: BionicBoldStyle,
    modifier: Modifier = Modifier,
    onPageProgress: (Int, Int) -> Unit
) {
    val context = LocalContext.current
    var pages by remember(pdfPath) { mutableStateOf<List<RenderedPdfPage>>(emptyList()) }
    var pageWords by remember(pdfPath) { mutableStateOf<Map<Int, List<PdfExtractor.PdfWordBox>>>(emptyMap()) }
    var scale by remember { mutableFloatStateOf(1f) }
    val listState = rememberLazyListState()

    LaunchedEffect(pdfPath) {
        val origFile = File(pdfPath.replace("_bionic.pdf", "_orig.pdf"))
        val renderTarget = if (origFile.exists()) origFile else File(pdfPath)
        pages = withContext(Dispatchers.IO) {
            if (!renderTarget.exists()) return@withContext emptyList()
            val pfd = ParcelFileDescriptor.open(renderTarget, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(pfd)
            val bitmaps = mutableListOf<RenderedPdfPage>()
            try {
                for (i in 0 until renderer.pageCount) {
                    renderer.openPage(i).use { page ->
                        val pw = page.width.toFloat().coerceAtLeast(1f)
                        val ph = page.height.toFloat().coerceAtLeast(1f)
                        val w = (page.width * 2).coerceAtLeast(1)
                        val h = (page.height * 2).coerceAtLeast(1)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(android.graphics.Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmaps.add(RenderedPdfPage(bmp, pw, ph))
                    }
                }
            } finally {
                renderer.close()
                pfd.close()
            }
            bitmaps
        }
        pageWords = PdfExtractor.extractPageWords(context, pdfPath)
    }

    LaunchedEffect(listState.firstVisibleItemIndex, pages.size) {
        if (pages.isNotEmpty()) {
            onPageProgress(listState.firstVisibleItemIndex, pages.size)
        }
    }

    if (pages.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = ColorAccent)
        }
    } else {
        LazyColumn(
            state = listState,
            modifier = modifier.pointerInput(Unit) {
                detectTransformGestures { _, _, zoom, _ ->
                    scale = (scale * zoom).coerceIn(1f, 3f)
                }
            },
            contentPadding = PaddingValues(Space.s3),
            verticalArrangement = Arrangement.spacedBy(Space.s3)
        ) {
            itemsIndexed(pages) { index, rendered ->
                val words = pageWords[index].orEmpty()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(RoundedCornerShape(Radius.md))
                        .background(Color.White)
                        .border(1.dp, ColorDivider, RoundedCornerShape(Radius.md))
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            bitmap = rendered.bitmap.asImageBitmap(),
                            contentDescription = "PDF Page ${index + 1}",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (bionicEnabled && words.isNotEmpty()) {
                            val highlightColor = when (boldStyle) {
                                BionicBoldStyle.WEIGHT -> ColorText.copy(alpha = 0.22f)
                                BionicBoldStyle.COLOR_TINT -> ColorAccent.copy(alpha = 0.26f)
                                BionicBoldStyle.UNDERLINE -> Color.Transparent
                            }
                            val underlineColor = when (boldStyle) {
                                BionicBoldStyle.WEIGHT -> ColorText.copy(alpha = 0.72f)
                                BionicBoldStyle.COLOR_TINT -> ColorAccent.copy(alpha = 0.85f)
                                BionicBoldStyle.UNDERLINE -> ColorText.copy(alpha = 0.90f)
                            }
                            Canvas(modifier = Modifier.matchParentSize()) {
                                val sx = size.width / rendered.pointWidth
                                val sy = size.height / rendered.pointHeight
                                for (word in words) {
                                    val len = word.charEndOffsets.size
                                    if (len == 0) continue
                                    val boldCount = BionicCore.boldLength(len, bionicIntensity).coerceIn(1, len)
                                    val prefixW = word.charEndOffsets[boldCount - 1]
                                    if (prefixW <= 0f) continue
                                    val left = word.x * sx
                                    val top = word.yTop * sy
                                    val wPx = prefixW * sx
                                    val hPx = (word.height * 1.15f) * sy
                                    if (highlightColor != Color.Transparent) {
                                        drawRoundRect(
                                            color = highlightColor,
                                            topLeft = Offset(left, top),
                                            size = Size(wPx, hPx),
                                            cornerRadius = CornerRadius(2f, 2f)
                                        )
                                    }
                                    drawLine(
                                        color = underlineColor,
                                        start = Offset(left, top + hPx),
                                        end = Offset(left + wPx, top + hPx),
                                        strokeWidth = (word.height * sy * 0.14f).coerceIn(1.5f, 4.5f)
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = "Page ${index + 1} of ${pages.size}",
                        style = OrganicType.BodyM,
                        modifier = Modifier.padding(Space.s2)
                    )
                }
            }
        }
    }
}
