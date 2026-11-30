package com.example.bionic.feature.browser

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.bionic.ui.components.OrganicBanner
import com.example.bionic.ui.theme.*
import kotlinx.coroutines.launch
import java.net.URLEncoder

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserScreen(
    initialUrl: String? = null,
    onOpenArticle: (String) -> Unit,
    viewModel: BrowserViewModel = hiltViewModel()
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val bionifyPage by viewModel.bionifyPage.collectAsStateWithLifecycle()
    val isExtracting by viewModel.isExtracting.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    val startUrl = initialUrl?.takeIf { it.isNotBlank() } ?: "https://en.wikipedia.org/wiki/Attention_deficit_hyperactivity_disorder"
    var urlInput by remember { mutableStateOf(startUrl) }
    var currentUrl by remember { mutableStateOf(startUrl) }
    var progress by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val currentBionify by rememberUpdatedState(bionifyPage)
    val currentIntensity by rememberUpdatedState(settings.bionicIntensity)

    fun navigateTo(raw: String) {
        val trimmed = raw.trim()
        val target = when {
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
            else -> "https://www.google.com/search?q=${URLEncoder.encode(trimmed, "UTF-8")}"
        }
        currentUrl = target
        urlInput = target
        webViewRef?.loadUrl(target)
        focusManager.clearFocus()
    }

    LaunchedEffect(initialUrl) {
        if (!initialUrl.isNullOrBlank() && initialUrl != currentUrl) {
            currentUrl = initialUrl
            urlInput = initialUrl
            webViewRef?.loadUrl(initialUrl)
        }
    }

    // Re-apply or remove bionic JS whenever toggle changes
    LaunchedEffect(bionifyPage, settings.bionicIntensity) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (bionifyPage) {
            wv.evaluateJavascript(viewModel.buildBionicInjectionJs(settings.bionicIntensity), null)
        } else {
            wv.evaluateJavascript(viewModel.buildRemoveBionicJs(), null)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ColorBg)
    ) {
        // Organic Address & Controls Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ColorSurface)
                .padding(horizontal = Space.s3, vertical = Space.s2)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.s2)
            ) {
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    singleLine = true,
                    placeholder = { Text("Search or enter URL…", style = OrganicType.BodyM) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { navigateTo(urlInput) }),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(Radius.pill),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ColorAccent,
                        unfocusedBorderColor = ColorDivider,
                        focusedContainerColor = Neutral100,
                        unfocusedContainerColor = Neutral100
                    )
                )

                // Live Bionify Pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(Radius.pill))
                        .background(if (bionifyPage) ColorAccent else Neutral200)
                        .clickable { viewModel.toggleBionify() }
                        .padding(horizontal = Space.s3, vertical = Space.s2)
                ) {
                    Text(
                        text = if (bionifyPage) "Bionic ON" else "Bionic OFF",
                        style = OrganicType.Label.copy(
                            color = if (bionifyPage) Neutral100 else ColorText,
                            fontSize = 12.sp
                        )
                    )
                }
            }

            Spacer(Modifier.height(Space.s1))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { if (webViewRef?.canGoBack() == true) webViewRef?.goBack() }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = ColorText)
                    }
                    IconButton(onClick = { if (webViewRef?.canGoForward() == true) webViewRef?.goForward() }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = "Forward", tint = ColorText)
                    }
                    IconButton(onClick = { webViewRef?.reload() }) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Reload", tint = ColorText)
                    }
                }

                FilledTonalButton(
                    onClick = { viewModel.openInReader(currentUrl, onOpenArticle) },
                    enabled = !isExtracting,
                    shape = RoundedCornerShape(Radius.pill),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Accent2_200,
                        contentColor = Accent2_800
                    )
                ) {
                    Icon(Icons.Outlined.AutoStories, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(Space.s2))
                    Text(if (isExtracting) "Extracting…" else "Reader View")
                }
            }
        }

        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
                color = ColorAccent,
                trackColor = ColorSurface
            )
        }

        error?.let { msg ->
            Box(Modifier.padding(Space.s3)) {
                OrganicBanner(
                    message = msg,
                    actionLabel = "OK",
                    onAction = { viewModel.clearError() }
                )
            }
        }

        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    this.settings.javaScriptEnabled = true
                    this.settings.domStorageEnabled = true
                    this.settings.builtInZoomControls = true
                    this.settings.displayZoomControls = false

                    setOnScrollChangeListener { v, _, scrollY, _, _ ->
                        val wv = v as WebView
                        if (wv.contentHeight > 0 && wv.height > 0) {
                            @Suppress("DEPRECATION")
                            val contentPx = (wv.contentHeight * wv.scale).toInt()
                            val maxScroll = (contentPx - wv.height).coerceAtLeast(1)
                            val pct = (scrollY.toFloat() / maxScroll).coerceIn(0f, 1f)
                            viewModel.updateScrollProgress(currentUrl, pct)
                        }
                    }

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            progress = newProgress
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean = false

                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            if (url != null) {
                                currentUrl = url
                                urlInput = url
                            }
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            if (url != null) {
                                currentUrl = url
                                urlInput = url
                                if (url.startsWith("http://") || url.startsWith("https://")) {
                                    val pageTitle = view?.title.orEmpty()
                                    view?.evaluateJavascript(
                                        "(function(){ return document.body ? document.body.innerText : ''; })();"
                                    ) { jsonResult ->
                                        val decoded = decodeJsString(jsonResult)
                                        viewModel.recordPageVisit(url, pageTitle, decoded)
                                    }
                                    scope.launch {
                                        val savedPct = viewModel.getSavedProgress(url)
                                        if (savedPct > 0.02f) {
                                            view?.postDelayed({
                                                @Suppress("DEPRECATION")
                                                val contentPx = (view.contentHeight * view.scale).toInt()
                                                val maxScroll = (contentPx - view.height).coerceAtLeast(1)
                                                view.scrollTo(0, (savedPct * maxScroll).toInt())
                                            }, 250)
                                        }
                                    }
                                }
                            }
                            if (currentBionify) {
                                view?.evaluateJavascript(
                                    viewModel.buildBionicInjectionJs(currentIntensity),
                                    null
                                )
                            }
                        }

                        override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                            super.doUpdateVisitedHistory(view, url, isReload)
                            if (url != null) {
                                currentUrl = url
                                urlInput = url
                            }
                            if (currentBionify) {
                                view?.postDelayed({
                                    view.evaluateJavascript(
                                        viewModel.buildBionicInjectionJs(currentIntensity),
                                        null
                                    )
                                }, 200)
                            }
                        }
                    }
                    loadUrl(startUrl)
                    webViewRef = this
                }
            }
        )
    }
}

private fun decodeJsString(raw: String?): String {
    if (raw.isNullOrBlank() || raw == "null") return ""
    return runCatching { org.json.JSONTokener(raw).nextValue()?.toString() ?: "" }.getOrDefault("")
}
