package com.example.bionic.feature.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.bionic.ui.components.*
import com.example.bionic.ui.theme.*

@Composable
fun SettingsScreen(
    onToggleOverlayService: (Boolean) -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var canDrawOverlays by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var accessibilityActive by remember { mutableStateOf(isAccessibilityEnabled(context)) }
    var pendingOverlayEnable by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val overlayGranted = Settings.canDrawOverlays(context)
                canDrawOverlays = overlayGranted
                accessibilityActive = isAccessibilityEnabled(context)

                if (pendingOverlayEnable && overlayGranted) {
                    pendingOverlayEnable = false
                    viewModel.update { it.copy(floatingBubbleEnabled = true) }
                    onToggleOverlayService(true)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ColorBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Space.screenHorizontal, vertical = Space.screenTop),
        verticalArrangement = Arrangement.spacedBy(Space.s4)
    ) {
        CardKicker("PREFERENCES")
        Text("Settings", style = OrganicType.HeadingM)

        // Default Bionic settings
        OrganicCard {
            CardKicker("DEFAULT READING")
            Spacer(Modifier.height(Space.s3))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Bionic Mode by Default", style = OrganicType.Title)
                    Text("Apply bionic anchors automatically", style = OrganicType.BodyM)
                }
                OrganicSwitch(
                    checked = settings.bionicEnabled,
                    onCheckedChange = { on -> viewModel.update { it.copy(bionicEnabled = on) } }
                )
            }
            Spacer(Modifier.height(Space.s3))
            CardKicker("DEFAULT ANCHOR STRENGTH: ${(settings.bionicIntensity * 100).toInt()}%")
            Slider(
                value = settings.bionicIntensity,
                onValueChange = { v -> viewModel.update { it.copy(bionicIntensity = v) } },
                valueRange = 0.25f..0.75f,
                colors = SliderDefaults.colors(thumbColor = ColorAccent, activeTrackColor = ColorAccent)
            )
            Spacer(Modifier.height(Space.s2))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Prefer Original PDF View", style = OrganicType.Title)
                    Text("Preview bionified PDF pages instead of text-only view", style = OrganicType.BodyM)
                }
                OrganicSwitch(
                    checked = settings.preferOriginalPdfView,
                    onCheckedChange = { on -> viewModel.update { it.copy(preferOriginalPdfView = on) } }
                )
            }
        }

        // Floating Bubble Overlay
        OrganicCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CardKicker("FLOATING QUICK-READ BUBBLE")
                OrganicTag(
                    text = if (canDrawOverlays) "✓ Allowed" else "Permission needed",
                    backgroundColor = if (canDrawOverlays) Accent2_200 else Accent200,
                    contentColor = if (canDrawOverlays) Accent2_800 else Accent800
                )
            }
            Spacer(Modifier.height(Space.s2))
            Text(
                "Keep a gentle floating bubble on screen so you can bionify clipboard text or launch the reader from any app.",
                style = OrganicType.BodyM
            )
            Spacer(Modifier.height(Space.s3))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Enable Floating Bubble", style = OrganicType.Title)
                OrganicSwitch(
                    checked = settings.floatingBubbleEnabled && canDrawOverlays,
                    onCheckedChange = { enable ->
                        val granted = Settings.canDrawOverlays(context)
                        canDrawOverlays = granted
                        if (enable && !granted) {
                            pendingOverlayEnable = true
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            )
                            context.startActivity(intent)
                        } else {
                            viewModel.update { it.copy(floatingBubbleEnabled = enable) }
                            onToggleOverlayService(enable)
                        }
                    }
                )
            }
            if (!canDrawOverlays) {
                Spacer(Modifier.height(Space.s3))
                OrganicBanner(
                    message = "Needs 'Display over other apps' permission",
                    actionLabel = "Grant",
                    onAction = {
                        pendingOverlayEnable = true
                        val intent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}")
                        )
                        context.startActivity(intent)
                    }
                )
            }
        }

        // Screen Reader / Accessibility Service
        OrganicCard(containerColor = Accent2_100) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CardKicker("ON-SCREEN TEXT READER", color = Accent2_800)
                OrganicTag(
                    text = if (accessibilityActive) "✓ Active" else "Not enabled",
                    backgroundColor = if (accessibilityActive) Accent2_200 else Accent200,
                    contentColor = if (accessibilityActive) Accent2_800 else Accent800
                )
            }
            Spacer(Modifier.height(Space.s2))
            Text(
                "Used for: Reading visible text on your screen when you tap 'Read Screen' in the floating bubble.\n" +
                    "Never used for: Passwords, keystrokes, or background logging.",
                style = OrganicType.BodyM.copy(color = Accent2_800)
            )
            Spacer(Modifier.height(Space.s3))
            SecondaryButton(
                text = if (accessibilityActive) "Manage Accessibility Settings" else "Open Accessibility Settings",
                onClick = {
                    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        OrganicCard {
            CardKicker("ABOUT")
            Spacer(Modifier.height(Space.s2))
            Text("BionicReader", style = OrganicType.Title)
            Text(
                "100% free, offline-first ADHD reading companion. No ads, no tracking, no subscriptions.",
                style = OrganicType.BodyM
            )
        }

        Spacer(Modifier.height(Space.s8))
    }
}

private fun isAccessibilityEnabled(context: Context): Boolean {
    val enabled = runCatching {
        Settings.Secure.getInt(context.contentResolver, Settings.Secure.ACCESSIBILITY_ENABLED, 0)
    }.getOrDefault(0)
    if (enabled != 1) return false
    val services = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
    ).orEmpty()
    return services.contains("${context.packageName}/", ignoreCase = true) ||
        services.contains("BionicAccessibilityService", ignoreCase = true)
}
