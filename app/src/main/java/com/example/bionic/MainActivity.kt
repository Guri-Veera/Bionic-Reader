package com.example.bionic

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.bionic.core.content.ArticleExtractor
import com.example.bionic.core.model.SourceType
import com.example.bionic.core.ocr.OcrExtractor
import com.example.bionic.core.pdf.PdfExtractor
import com.example.bionic.data.repository.ArticleRepository
import com.example.bionic.data.repository.SettingsRepository
import com.example.bionic.feature.browser.BrowserScreen
import com.example.bionic.feature.library.HomeScreen
import com.example.bionic.feature.library.LibraryScreen
import com.example.bionic.feature.onboarding.OnboardingScreen
import com.example.bionic.feature.overlay.FloatingBubbleService
import com.example.bionic.feature.reader.ReaderScreen
import com.example.bionic.feature.settings.SettingsScreen
import com.example.bionic.ui.theme.*
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

private sealed class TabRoute(val route: String, val label: String, val icon: ImageVector) {
    data object Home : TabRoute("home", "Home", Icons.Outlined.Home)
    data object Browser : TabRoute("browser", "Browser", Icons.Outlined.Language)
    data object Library : TabRoute("library", "Library", Icons.Outlined.Bookmarks)
    data object Settings : TabRoute("settings", "Settings", Icons.Outlined.Settings)
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var articleRepository: ArticleRepository
    @Inject lateinit var settingsRepository: SettingsRepository

    private val pendingArticleId = MutableStateFlow<String?>(null)
    private val pendingOpenBrowser = MutableStateFlow(false)
    private val pendingBrowserUrl = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            BionicOrganicTheme {
                val settings by settingsRepository.settings.collectAsStateWithLifecycle(initialValue = null)
                val navController = rememberNavController()
                val articleToOpen by pendingArticleId.collectAsStateWithLifecycle()
                val openBrowser by pendingOpenBrowser.collectAsStateWithLifecycle()

                LaunchedEffect(articleToOpen) {
                    articleToOpen?.let { id ->
                        navController.navigate("reader/$id")
                        pendingArticleId.value = null
                    }
                }

                LaunchedEffect(openBrowser) {
                    if (openBrowser) {
                        navController.navigate(TabRoute.Browser.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                        pendingOpenBrowser.value = false
                    }
                }

                val currentSettings = settings
                if (currentSettings == null) {
                    Surface(modifier = Modifier.fillMaxSize(), color = ColorBg) {}
                } else {
                    val startDest = if (currentSettings.onboardingCompleted) TabRoute.Home.route else "onboarding"
                    val navBackStackEntry by navController.currentBackStackEntryAsState()
                    val currentDest = navBackStackEntry?.destination
                    val tabs = listOf(TabRoute.Home, TabRoute.Browser, TabRoute.Library, TabRoute.Settings)
                    val showBottomBar = tabs.any { tab -> currentDest?.hierarchy?.any { it.route == tab.route } == true }

                    Scaffold(
                        containerColor = ColorBg,
                        bottomBar = {
                            if (showBottomBar) {
                                NavigationBar(containerColor = ColorSurface) {
                                    tabs.forEach { tab ->
                                        val selected = currentDest?.hierarchy?.any { it.route == tab.route } == true
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = {
                                                navController.navigate(tab.route) {
                                                    popUpTo(navController.graph.findStartDestination().id) {
                                                        saveState = true
                                                    }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            },
                                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                                            label = { Text(tab.label) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = ColorAccent,
                                                selectedTextColor = ColorAccent,
                                                indicatorColor = Accent200,
                                                unselectedIconColor = Neutral700,
                                                unselectedTextColor = Neutral700
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(modifier = Modifier.padding(innerPadding)) {
                            NavHost(
                                navController = navController,
                                startDestination = startDest
                            ) {
                                composable("onboarding") {
                                    OnboardingScreen(
                                        onFinished = {
                                            navController.navigate(TabRoute.Home.route) {
                                                popUpTo("onboarding") { inclusive = true }
                                            }
                                        }
                                    )
                                }

                                composable(TabRoute.Home.route) {
                                    HomeScreen(
                                        onOpenArticle = { id -> navController.navigate("reader/$id") },
                                        onOpenBrowser = { url ->
                                            if (!url.isNullOrBlank()) pendingBrowserUrl.value = url
                                            navController.navigate(TabRoute.Browser.route) {
                                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    )
                                }

                                composable(TabRoute.Browser.route) {
                                    val browserUrl by pendingBrowserUrl.collectAsStateWithLifecycle()
                                    BrowserScreen(
                                        initialUrl = browserUrl,
                                        onOpenArticle = { id -> navController.navigate("reader/$id") }
                                    )
                                }

                                composable(TabRoute.Library.route) {
                                    LibraryScreen(
                                        onOpenArticle = { id -> navController.navigate("reader/$id") },
                                        onOpenBrowser = { url ->
                                            pendingBrowserUrl.value = url
                                            navController.navigate(TabRoute.Browser.route) {
                                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    )
                                }

                                composable(TabRoute.Settings.route) {
                                    SettingsScreen(
                                        onToggleOverlayService = { enable -> toggleBubbleService(enable) }
                                    )
                                }

                                composable(
                                    route = "reader/{articleId}",
                                    arguments = listOf(navArgument("articleId") { type = NavType.StringType })
                                ) {
                                    ReaderScreen(onBack = { navController.popBackStack() })
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun toggleBubbleService(enable: Boolean) {
        val serviceIntent = Intent(this, FloatingBubbleService::class.java)
        if (enable) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent)
            } else {
                startService(serviceIntent)
            }
        } else {
            stopService(serviceIntent)
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return

        // Handle Floating Bubble quick actions
        intent.getStringExtra(FloatingBubbleService.EXTRA_OPEN_BROWSER)?.let {
            pendingOpenBrowser.value = true
            return
        }
        intent.getStringExtra(FloatingBubbleService.EXTRA_SCREEN_TEXT)?.let { screenText ->
            saveAndOpenPlainText(screenText, "On-Screen Text", SourceType.SCREEN)
            return
        }
        intent.getStringExtra(FloatingBubbleService.EXTRA_CLIPBOARD_TEXT)?.let { clipText ->
            saveAndOpenPlainText(clipText, "Clipboard Text", SourceType.PASTE)
            return
        }

        when (intent.action) {
            Intent.ACTION_SEND -> {
                val type = intent.type.orEmpty()
                when {
                    type == "text/plain" -> {
                        val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return
                        handleSharedTextOrUrl(sharedText)
                    }
                    type == "application/pdf" -> {
                        val uri = extractStreamUri(intent) ?: return
                        lifecycleScope.launch {
                            PdfExtractor.extractFromUri(this@MainActivity, uri)
                                .onSuccess { article ->
                                    val saved = articleRepository.saveArticle(article)
                                    pendingArticleId.value = saved.id
                                }
                        }
                    }
                    type.startsWith("image/") -> {
                        val uri = extractStreamUri(intent) ?: return
                        lifecycleScope.launch {
                            OcrExtractor.extractFromUri(this@MainActivity, uri)
                                .onSuccess { article ->
                                    val saved = articleRepository.saveArticle(article)
                                    pendingArticleId.value = saved.id
                                }
                        }
                    }
                }
            }
            Intent.ACTION_VIEW -> {
                val uri = intent.data ?: return
                if (intent.type == "application/pdf" || uri.toString().endsWith(".pdf", ignoreCase = true)) {
                    lifecycleScope.launch {
                        PdfExtractor.extractFromUri(this@MainActivity, uri)
                            .onSuccess { article ->
                                val saved = articleRepository.saveArticle(article)
                                pendingArticleId.value = saved.id
                            }
                    }
                }
            }
            Intent.ACTION_PROCESS_TEXT -> {
                val selected = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString() ?: return
                saveAndOpenPlainText(selected, "Selected Text", SourceType.SHARE)
            }
        }
    }

    private fun handleSharedTextOrUrl(raw: String) {
        val url = Regex("https?://\\S+").find(raw)?.value
        if (url != null) {
            lifecycleScope.launch {
                ArticleExtractor.fetchFromUrl(url)
                    .onSuccess { article ->
                        val saved = articleRepository.saveArticle(article)
                        pendingArticleId.value = saved.id
                    }
            }
        } else {
            saveAndOpenPlainText(raw, "Shared Text", SourceType.SHARE)
        }
    }

    private fun saveAndOpenPlainText(text: String, title: String, sourceType: SourceType) {
        lifecycleScope.launch {
            val article = ArticleExtractor.fromPlainText(text, title, sourceType)
            val saved = articleRepository.saveArticle(article)
            pendingArticleId.value = saved.id
        }
    }

    @Suppress("DEPRECATION")
    private fun extractStreamUri(intent: Intent): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
    }
}
