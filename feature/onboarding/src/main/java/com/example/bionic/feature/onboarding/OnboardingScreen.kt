package com.example.bionic.feature.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.bionic.core.bionic.BionicCore
import com.example.bionic.core.model.ReaderTheme
import com.example.bionic.ui.components.*
import com.example.bionic.ui.theme.*

private const val DEMO_TEXT =
    "Long walls of text can make your attention drift before you finish the first paragraph. " +
    "Bionic Reader gently anchors your eyes at the start of each word so your brain glides forward naturally."

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var step by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ColorBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = Space.screenHorizontal, vertical = Space.s6)
    ) {
        // Step indicator dots
        Row(
            horizontalArrangement = Arrangement.spacedBy(Space.s2),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(3) { index ->
                val active = index <= step
                Box(
                    modifier = Modifier
                        .height(6.dp)
                        .weight(1f)
                        .clip(RoundedCornerShape(Radius.pill))
                        .background(if (active) ColorAccent else Neutral300)
                )
            }
        }

        Spacer(Modifier.height(Space.s6))

        AnimatedContent(
            targetState = step,
            modifier = Modifier.weight(1f),
            label = "onboardingStep"
        ) { currentStep ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Space.s4)
            ) {
                when (currentStep) {
                    0 -> {
                        CardKicker("WELCOME TO BIONICREADER")
                        Text(
                            text = "Focus, not overwhelm.",
                            style = OrganicType.HeadingL
                        )
                        Text(
                            text = "Try sliding the anchor strength below to see how your eyes respond.",
                            style = OrganicType.BodyL.copy(color = Neutral700)
                        )
                        OrganicCard {
                            val annotated = remember(settings.bionicIntensity) {
                                buildAnnotatedString {
                                    BionicCore.segments(DEMO_TEXT, settings.bionicIntensity).forEach { seg ->
                                        if (seg.bold) {
                                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = ColorText)) {
                                                append(seg.text)
                                            }
                                        } else {
                                            withStyle(SpanStyle(color = Neutral800)) {
                                                append(seg.text)
                                            }
                                        }
                                    }
                                }
                            }
                            Text(
                                text = annotated,
                                fontSize = 16.sp,
                                lineHeight = 26.sp
                            )
                            Spacer(Modifier.height(Space.s4))
                            CardKicker("ANCHOR STRENGTH: ${(settings.bionicIntensity * 100).toInt()}%")
                            Slider(
                                value = settings.bionicIntensity,
                                onValueChange = { viewModel.updateIntensity(it) },
                                valueRange = 0.25f..0.70f,
                                colors = SliderDefaults.colors(
                                    thumbColor = ColorAccent,
                                    activeTrackColor = ColorAccent,
                                    inactiveTrackColor = Neutral300
                                )
                            )
                        }
                    }

                    1 -> {
                        CardKicker("MAKE IT COMFORTABLE")
                        Text(
                            text = "Pick a calm surface.",
                            style = OrganicType.HeadingL
                        )
                        Text(
                            text = "Choose the reading palette and text size that feels easiest on your eyes.",
                            style = OrganicType.BodyL.copy(color = Neutral700)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Space.s2)
                        ) {
                            ReaderTheme.entries.forEach { theme ->
                                val selected = settings.readerTheme == theme
                                val bgColor = when (theme) {
                                    ReaderTheme.ORGANIC_CREAM -> ColorBg
                                    ReaderTheme.WARM_SEPIA -> ReaderSepiaBg
                                    ReaderTheme.SAGE_MIST -> ReaderSageBg
                                    ReaderTheme.DARK_CHARCOAL -> ReaderDarkBg
                                }
                                val fgColor = when (theme) {
                                    ReaderTheme.WARM_SEPIA -> ReaderSepiaText
                                    ReaderTheme.SAGE_MIST -> ReaderSageText
                                    ReaderTheme.DARK_CHARCOAL -> ReaderDarkText
                                    ReaderTheme.ORGANIC_CREAM -> ColorText
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(68.dp)
                                        .clip(RoundedCornerShape(Radius.md))
                                        .background(bgColor)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) ColorAccent else ColorDivider,
                                            shape = RoundedCornerShape(Radius.md)
                                        )
                                        .clickable { viewModel.updateTheme(theme) }
                                        .padding(Space.s2),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (selected) "✓ ${theme.label.split(" ").last()}" else theme.label.split(" ").last(),
                                        style = OrganicType.Label.copy(
                                            color = fgColor,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    )
                                }
                            }
                        }

                        val (previewBg, previewFg) = when (settings.readerTheme) {
                            ReaderTheme.ORGANIC_CREAM -> ColorBg to ColorText
                            ReaderTheme.WARM_SEPIA -> ReaderSepiaBg to ReaderSepiaText
                            ReaderTheme.SAGE_MIST -> ReaderSageBg to ReaderSageText
                            ReaderTheme.DARK_CHARCOAL -> ReaderDarkBg to ReaderDarkText
                        }

                        OrganicCard(
                            containerColor = previewBg,
                            modifier = Modifier.border(
                                width = 1.dp,
                                color = ColorDivider,
                                shape = RoundedCornerShape(Radius.card)
                            )
                        ) {
                            CardKicker(
                                text = "PREVIEW · ${settings.readerTheme.label.uppercase()} · ${settings.fontSizeSp.toInt()} SP",
                                color = if (settings.readerTheme == ReaderTheme.DARK_CHARCOAL) Accent300 else ColorAccent
                            )
                            Slider(
                                value = settings.fontSizeSp,
                                onValueChange = { viewModel.updateFontSize(it) },
                                valueRange = 14f..24f,
                                colors = SliderDefaults.colors(
                                    thumbColor = ColorAccent,
                                    activeTrackColor = ColorAccent,
                                    inactiveTrackColor = Neutral300
                                )
                            )
                            val previewSample = remember(settings.bionicIntensity, previewFg) {
                                buildAnnotatedString {
                                    BionicCore.segments(
                                        "This is how your articles will look. Calm contrast and gentle spacing help your eyes stay anchored.",
                                        settings.bionicIntensity
                                    ).forEach { seg ->
                                        if (seg.bold) {
                                            withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, color = previewFg)) {
                                                append(seg.text)
                                            }
                                        } else {
                                            withStyle(SpanStyle(color = previewFg.copy(alpha = 0.85f))) {
                                                append(seg.text)
                                            }
                                        }
                                    }
                                }
                            }
                            Text(
                                text = previewSample,
                                fontSize = settings.fontSizeSp.sp,
                                lineHeight = (settings.fontSizeSp * 1.55f).sp
                            )
                        }
                    }

                    else -> {
                        CardKicker("READ FROM ANYWHERE")
                        Text(
                            text = "Your reading companion, everywhere.",
                            style = OrganicType.HeadingL
                        )
                        OrganicCard {
                            CardKicker("HOW IT WORKS")
                            Spacer(Modifier.height(Space.s2))
                            Text(
                                text = "• Browse websites directly inside BionicReader with live bionic formatting.\n" +
                                    "• Open PDFs or scan photos & screenshots with offline OCR.\n" +
                                    "• Share any link or selected text from Chrome or any app.",
                                style = OrganicType.BodyL
                            )
                        }
                        OrganicCard(containerColor = Accent2_100) {
                            CardKicker("PRIVACY PROMISE", color = Accent2_800)
                            Spacer(Modifier.height(Space.s2))
                            Text(
                                text = "Used for: Formatting articles, PDFs, and text you choose to read.\n" +
                                    "Never used for: Tracking, ads, or uploading your reading history.",
                                style = OrganicType.BodyM.copy(color = Accent2_800)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(Space.s4))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (step > 0) {
                GhostButton(text = "Back", onClick = { step-- })
            } else {
                GhostButton(
                    text = "Skip",
                    onClick = {
                        viewModel.completeOnboarding()
                        onFinished()
                    }
                )
            }

            PrimaryButton(
                text = if (step < 2) "Continue" else "Start reading",
                onClick = {
                    if (step < 2) {
                        step++
                    } else {
                        viewModel.completeOnboarding()
                        onFinished()
                    }
                }
            )
        }
    }
}
