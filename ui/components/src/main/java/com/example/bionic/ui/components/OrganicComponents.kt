package com.example.bionic.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bionic.ui.theme.*

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 50.dp),
        shape = RoundedCornerShape(Radius.pill),
        colors = ButtonDefaults.buttonColors(
            containerColor = ColorAccent,
            contentColor = Neutral100,
            disabledContainerColor = Neutral300,
            disabledContentColor = Neutral700
        ),
        contentPadding = PaddingValues(horizontal = Space.s6, vertical = Space.s3)
    ) {
        Text(
            text = text,
            style = OrganicType.Title.copy(color = if (enabled) Neutral100 else Neutral700)
        )
    }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(Radius.pill),
        border = BorderStroke(1.5.dp, if (enabled) ColorDivider else Neutral300),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = ColorText,
            disabledContentColor = Neutral500
        ),
        contentPadding = PaddingValues(horizontal = Space.s5, vertical = Space.s3)
    ) {
        Text(
            text = text,
            style = OrganicType.Label.copy(fontSize = 14.sp)
        )
    }
}

@Composable
fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = ColorAccent
) {
    TextButton(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(Radius.pill),
        contentPadding = PaddingValues(horizontal = Space.s4, vertical = Space.s2)
    ) {
        Text(
            text = text,
            style = OrganicType.Label.copy(color = color, fontSize = 14.sp)
        )
    }
}

@Composable
fun OrganicCard(
    modifier: Modifier = Modifier,
    containerColor: Color = ColorSurface,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(Space.s4),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(Radius.card)
    val baseModifier = modifier
        .shadow(
            elevation = 1.dp,
            shape = shape,
            ambientColor = Neutral900.copy(alpha = 0.14f),
            spotColor = Neutral900.copy(alpha = 0.14f)
        )
        .clip(shape)
        .background(containerColor)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .padding(contentPadding)

    Column(modifier = baseModifier, content = content)
}

@Composable
fun CardKicker(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = ColorAccent
) {
    Text(
        text = text.uppercase(),
        style = OrganicType.Kicker.copy(color = color),
        modifier = modifier
    )
}

@Composable
fun OrganicTag(
    text: String,
    modifier: Modifier = Modifier,
    backgroundColor: Color = Accent200,
    contentColor: Color = Accent800
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(Radius.pill))
            .background(backgroundColor)
            .padding(horizontal = Space.s3, vertical = Space.s1),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = OrganicType.Label.copy(
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = contentColor
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun IconBadge(
    initial: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    backgroundColor: Color = Accent200,
    contentColor: Color = Accent800
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial.take(2).uppercase(),
            style = OrganicType.Title.copy(color = contentColor, fontSize = 14.sp)
        )
    }
}

@Composable
fun OrganicSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) ColorAccent else Neutral300,
        label = "switchTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        label = "switchThumb"
    )

    Box(
        modifier = modifier
            .width(48.dp)
            .height(28.dp)
            .clip(RoundedCornerShape(Radius.pill))
            .background(trackColor)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(24.dp)
                .shadow(1.dp, CircleShape)
                .clip(CircleShape)
                .background(Neutral100)
        )
    }
}

@Composable
fun OrganicBanner(
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    isSuccess: Boolean = false
) {
    val bg = if (isSuccess) Accent2_200 else Accent200
    val fg = if (isSuccess) Accent2_800 else Accent800
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.md))
            .background(bg)
            .border(1.dp, fg.copy(alpha = 0.18f), RoundedCornerShape(Radius.md))
            .padding(horizontal = Space.s4, vertical = Space.s3),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = message,
            style = OrganicType.BodyM.copy(color = fg, fontWeight = FontWeight.Medium),
            modifier = Modifier.weight(1f).padding(end = Space.s2)
        )
        Text(
            text = actionLabel,
            style = OrganicType.Label.copy(color = fg, fontWeight = FontWeight.Bold),
            modifier = Modifier
                .clip(RoundedCornerShape(Radius.pill))
                .clickable(onClick = onAction)
                .padding(horizontal = Space.s2, vertical = Space.s1)
        )
    }
}
