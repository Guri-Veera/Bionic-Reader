package com.example.bionic.feature.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.bionic.core.model.SourceType
import com.example.bionic.ui.components.*
import com.example.bionic.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LibraryScreen(
    onOpenArticle: (String) -> Unit,
    onOpenBrowser: (String) -> Unit,
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val articles by viewModel.filteredArticles.collectAsStateWithLifecycle()
    val activityLog by viewModel.activityLog.collectAsStateWithLifecycle()
    val query by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val savedOnly by viewModel.savedOnly.collectAsStateWithLifecycle()
    var showActivityLog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ColorBg)
            .padding(horizontal = Space.screenHorizontal)
    ) {
        Spacer(Modifier.height(Space.screenTop))
        CardKicker("YOUR COLLECTION")
        Text("Library & History", style = OrganicType.HeadingM)
        Spacer(Modifier.height(Space.s3))

        // Segmented toggle: Documents (deduplicated) vs Activity Log (full session history)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Radius.pill))
                .background(ColorSurface)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FilterPill(
                label = "Documents",
                selected = !showActivityLog,
                onClick = { showActivityLog = false },
                modifier = Modifier.weight(1f)
            )
            FilterPill(
                label = "Activity Log",
                selected = showActivityLog,
                onClick = { showActivityLog = true },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(Space.s3))

        if (showActivityLog) {
            if (activityLog.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    OrganicCard {
                        Text("No activity logged yet", style = OrganicType.HeadingS)
                        Spacer(Modifier.height(Space.s1))
                        Text(
                            "Every time you open or read an article, a session entry is logged here.",
                            style = OrganicType.BodyM
                        )
                    }
                }
            } else {
                val dateFormat = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(Space.s3),
                    contentPadding = PaddingValues(bottom = Space.s8)
                ) {
                    items(activityLog, key = { it.first.id }) { (session, article) ->
                        OrganicCard(
                            onClick = if (article != null) {
                                {
                                    if (article.sourceType == SourceType.WEB && !article.sourceUrl.isNullOrBlank()) {
                                        onOpenBrowser(article.sourceUrl!!)
                                    } else {
                                        onOpenArticle(article.id)
                                    }
                                }
                            } else null
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = article?.title ?: "Removed document",
                                        style = OrganicType.Title,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = dateFormat.format(Date(session.startedAt)) +
                                            if (session.wordsRead > 0) " · ${session.wordsRead} words" else "",
                                        style = OrganicType.BodyM
                                    )
                                }
                                if (article != null) {
                                    Spacer(Modifier.width(Space.s2))
                                    OrganicTag(
                                        text = article.sourceType.name,
                                        backgroundColor = Neutral200,
                                        contentColor = Neutral800
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            OutlinedTextField(
                value = query,
                onValueChange = { viewModel.setSearchQuery(it) },
                placeholder = { Text("Search titles or text…", style = OrganicType.BodyM) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = Neutral700) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(Radius.pill),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ColorAccent,
                    unfocusedBorderColor = ColorDivider,
                    focusedContainerColor = Neutral100,
                    unfocusedContainerColor = Neutral100
                )
            )

            Spacer(Modifier.height(Space.s3))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Space.s2)
            ) {
                FilterPill(
                    label = "Saved",
                    selected = savedOnly,
                    onClick = { viewModel.setSavedOnly(!savedOnly) }
                )
                FilterPill(
                    label = "All",
                    selected = selectedFilter == null,
                    onClick = { viewModel.setFilter(null) }
                )
                listOf(SourceType.WEB, SourceType.PDF, SourceType.OCR, SourceType.PASTE).forEach { type ->
                    FilterPill(
                        label = type.name,
                        selected = selectedFilter == type,
                        onClick = { viewModel.setFilter(if (selectedFilter == type) null else type) }
                    )
                }
            }

            Spacer(Modifier.height(Space.s3))

            if (articles.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    OrganicCard {
                        Text("Nothing here yet", style = OrganicType.HeadingS)
                        Spacer(Modifier.height(Space.s1))
                        Text(
                            "Articles, PDFs, and scanned images you open will appear here automatically.",
                            style = OrganicType.BodyM
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(Space.s3),
                    contentPadding = PaddingValues(bottom = Space.s8)
                ) {
                    items(articles, key = { it.id }) { article ->
                        ArticleRowCard(
                            article = article,
                            onClick = {
                                if (article.sourceType == SourceType.WEB && !article.sourceUrl.isNullOrBlank()) {
                                    onOpenBrowser(article.sourceUrl!!)
                                } else {
                                    onOpenArticle(article.id)
                                }
                            },
                            trailing = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { viewModel.toggleSaved(article) }) {
                                        Icon(
                                            imageVector = if (article.isSaved) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                                            contentDescription = "Bookmark",
                                            tint = if (article.isSaved) ColorAccent else Neutral700
                                        )
                                    }
                                    IconButton(onClick = { viewModel.deleteArticle(article.id) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Delete",
                                            tint = Neutral700
                                        )
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(Radius.pill))
            .background(if (selected) ColorAccent else ColorSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = Space.s4, vertical = Space.s2),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = OrganicType.Label.copy(
                color = if (selected) Neutral100 else ColorText
            )
        )
    }
}
