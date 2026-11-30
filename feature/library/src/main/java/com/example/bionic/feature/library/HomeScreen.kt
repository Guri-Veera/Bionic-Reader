package com.example.bionic.feature.library

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ImageSearch
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.bionic.core.model.Article
import com.example.bionic.core.model.SourceType
import com.example.bionic.ui.components.*
import com.example.bionic.ui.theme.*

@Composable
fun HomeScreen(
    onOpenArticle: (String) -> Unit,
    onOpenBrowser: (String?) -> Unit,
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val lastRead by viewModel.lastReadArticle.collectAsStateWithLifecycle()
    val recentArticles by viewModel.allArticles.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val error by viewModel.errorMessage.collectAsStateWithLifecycle()

    var input by remember { mutableStateOf("") }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let {
            val name = queryFileName(context, it)
            viewModel.openPdf(context, it, name, onOpenArticle)
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { viewModel.openImageOcr(context, it, onOpenArticle) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ColorBg),
        contentPadding = PaddingValues(
            start = Space.screenHorizontal,
            end = Space.screenHorizontal,
            top = Space.screenTop,
            bottom = Space.s8
        ),
        verticalArrangement = Arrangement.spacedBy(Space.s4)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    CardKicker("BIONICREADER")
                    Text("Read with ease", style = OrganicType.HeadingM)
                }
                IconBadge(initial = "BR", size = 44.dp, backgroundColor = Accent200, contentColor = Accent800)
            }
        }

        // Error banner if needed
        error?.let { msg ->
            item {
                OrganicBanner(
                    message = msg,
                    actionLabel = "OK",
                    onAction = { viewModel.clearError() }
                )
            }
        }

        // 1-Tap Continue Reading card (ADHD-friendly frictionless initiation)
        lastRead?.let { article ->
            item {
                OrganicCard(
                    containerColor = Accent2_100,
                    onClick = {
                        if (article.sourceType == SourceType.WEB && !article.sourceUrl.isNullOrBlank()) {
                            onOpenBrowser(article.sourceUrl)
                        } else {
                            onOpenArticle(article.id)
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            CardKicker("PICK UP WHERE YOU LEFT OFF", color = Accent2_800)
                            Spacer(Modifier.height(Space.s1))
                            Text(
                                text = article.title,
                                style = OrganicType.Title,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(Space.s1))
                            Text(
                                text = "${(article.readingProgress * 100).toInt()}% read · ~${article.estimatedMinutes} min",
                                style = OrganicType.BodyM.copy(color = Accent2_800)
                            )
                        }
                        Spacer(Modifier.width(Space.s3))
                        IconBadge(
                            initial = "▶",
                            backgroundColor = ColorAccent2,
                            contentColor = Neutral100
                        )
                    }
                }
            }
        }

        // Paste text or link card
        item {
            OrganicCard {
                CardKicker("PASTE TEXT OR LINK")
                Spacer(Modifier.height(Space.s2))
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Paste an article link, blog post, or notes…", style = OrganicType.BodyM) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 104.dp),
                    shape = RoundedCornerShape(Radius.md),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ColorAccent,
                        unfocusedBorderColor = ColorDivider,
                        focusedContainerColor = Neutral100,
                        unfocusedContainerColor = Neutral100
                    )
                )
                Spacer(Modifier.height(Space.s3))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Space.s2),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PrimaryButton(
                        text = if (isLoading) "Loading…" else "Read now",
                        onClick = {
                            val trimmed = input.trim()
                            if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                                viewModel.loadTextOrUrl(trimmed, onOpenArticle)
                            } else {
                                viewModel.loadTextOrUrl(trimmed, onOpenArticle)
                            }
                        },
                        enabled = input.isNotBlank() && !isLoading,
                        modifier = Modifier.weight(1f)
                    )
                    GhostButton(
                        text = "Sample",
                        onClick = { viewModel.loadSample(onOpenArticle) }
                    )
                }
            }
        }

        // Quick Actions: PDF, OCR, Bionic Browser
        item {
            CardKicker("OPEN FROM DEVICE")
            Spacer(Modifier.height(Space.s2))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Space.s3)
            ) {
                OrganicCard(
                    modifier = Modifier.weight(1f),
                    onClick = { pdfPicker.launch(arrayOf("application/pdf")) }
                ) {
                    Icon(Icons.Outlined.Description, contentDescription = "Open PDF", tint = ColorAccent)
                    Spacer(Modifier.height(Space.s2))
                    Text("Open PDF", style = OrganicType.Title)
                    Text("Docs & papers", style = OrganicType.BodyM)
                }

                OrganicCard(
                    modifier = Modifier.weight(1f),
                    onClick = { imagePicker.launch("image/*") }
                ) {
                    Icon(Icons.Outlined.ImageSearch, contentDescription = "Scan Image", tint = ColorAccent2)
                    Spacer(Modifier.height(Space.s2))
                    Text("Scan Image", style = OrganicType.Title)
                    Text("Screenshots & photos", style = OrganicType.BodyM)
                }
            }
        }

        item {
            SecondaryButton(
                text = "Open Bionic Web Browser",
                onClick = { onOpenBrowser(null) },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Recent reads
        if (recentArticles.isNotEmpty()) {
            item {
                Spacer(Modifier.height(Space.s1))
                CardKicker("RECENTLY READ")
            }
            items(recentArticles.take(6), key = { it.id }) { article ->
                ArticleRowCard(
                    article = article,
                    onClick = {
                        if (article.sourceType == SourceType.WEB && !article.sourceUrl.isNullOrBlank()) {
                            onOpenBrowser(article.sourceUrl)
                        } else {
                            onOpenArticle(article.id)
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun ArticleRowCard(
    article: Article,
    onClick: () -> Unit,
    trailing: @Composable (() -> Unit)? = null
) {
    val badgeLetter = when (article.sourceType) {
        SourceType.WEB -> "W"
        SourceType.PDF -> "P"
        SourceType.OCR -> "O"
        SourceType.SHARE -> "S"
        SourceType.SCREEN -> "SC"
        SourceType.PASTE -> "T"
    }
    OrganicCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconBadge(initial = badgeLetter)
            Spacer(Modifier.width(Space.s3))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = article.title,
                    style = OrganicType.Title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${article.estimatedMinutes} min · ${(article.readingProgress * 100).toInt()}% read",
                    style = OrganicType.BodyM
                )
            }
            Spacer(Modifier.width(Space.s2))
            if (trailing != null) {
                trailing()
            } else {
                OrganicTag(
                    text = article.sourceType.name,
                    backgroundColor = Neutral200,
                    contentColor = Neutral800
                )
            }
        }
    }
}

private fun queryFileName(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (cursor.moveToFirst() && nameIdx >= 0) cursor.getString(nameIdx) else null
        }
    }.getOrNull()
}
