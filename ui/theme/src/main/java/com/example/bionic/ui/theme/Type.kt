package com.example.bionic.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

// Friendly rounded serif for display headings (Caprasimo feel) & clean geometric sans for body (Figtree feel)
val DisplayFontFamily = FontFamily.Serif
val BodyFontFamily = FontFamily.SansSerif

object OrganicType {
    val HeadingXL = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 42.sp,
        lineHeight = 47.sp,
        letterSpacing = (-0.015).em,
        color = ColorText
    )
    val HeadingL = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.015).em,
        color = ColorText
    )
    val HeadingM = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 25.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.015).em,
        color = ColorText
    )
    val HeadingS = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.015).em,
        color = ColorText
    )
    val Title = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        lineHeight = 20.sp,
        color = ColorText
    )
    val BodyL = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 23.sp,
        color = ColorText
    )
    val BodyM = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 20.sp,
        color = Neutral700
    )
    val Label = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        color = ColorText
    )
    val Kicker = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.sp,
        color = ColorAccent
    )
}

val BionicTypography = Typography(
    displayLarge = OrganicType.HeadingXL,
    headlineLarge = OrganicType.HeadingL,
    headlineMedium = OrganicType.HeadingM,
    headlineSmall = OrganicType.HeadingS,
    titleMedium = OrganicType.Title,
    bodyLarge = OrganicType.BodyL,
    bodyMedium = OrganicType.BodyM,
    labelLarge = OrganicType.Label,
    labelSmall = OrganicType.Kicker
)
