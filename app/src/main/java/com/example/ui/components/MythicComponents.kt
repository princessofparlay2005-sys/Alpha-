package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.game.GameContent
import com.example.game.PathTag

@Composable
fun SacredArtwork(
    @DrawableRes drawableRes: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(drawableRes)
    } else {
        null
    }
    AsyncImage(
        model = drawableRes,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        modifier = modifier,
    )
}

@Composable
fun WorldFateScaleBar(
    worldFate: Int,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val clamped = worldFate.coerceIn(-100, 100)
    val normalized by animateFloatAsState(
        targetValue = (clamped + 100f) / 200f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f),
        label = "world_fate_progress",
    )
    val gold = MaterialTheme.colorScheme.primary
    val crimson = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val onBg = MaterialTheme.colorScheme.onSurface
    val label = GameContent.fateLabel(clamped)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Balance,
                    contentDescription = "World fate balance",
                    tint = when {
                        clamped >= 15 -> gold
                        clamped <= -15 -> crimson
                        else -> MaterialTheme.colorScheme.secondary
                    },
                    modifier = Modifier.size(if (compact) 15.dp else 18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (compact) label else "WORLD FATE · ${label.uppercase()}",
                    style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                    color = onBg,
                )
            }
            Text(
                text = if (clamped > 0) "+$clamped" else "$clamped",
                style = MaterialTheme.typography.labelLarge,
                color = when {
                    clamped >= 15 -> gold
                    clamped <= -15 -> crimson
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 10.dp else 14.dp)
        ) {
            val h = size.height
            val trackHeight = h * 0.56f
            val yTop = (h - trackHeight) / 2f
            drawRoundRect(
                color = track,
                topLeft = Offset(0f, yTop),
                size = Size(size.width, trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f),
            )
            // Subtle gradient showing shadow left -> gold right
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        crimson.copy(alpha = 0.65f),
                        outline.copy(alpha = 0.4f),
                        gold.copy(alpha = 0.8f),
                    )
                ),
                topLeft = Offset(0f, yTop),
                size = Size(size.width, trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f),
            )
            // Center tick mark
            val centerX = size.width / 2f
            drawLine(
                color = onBg.copy(alpha = 0.5f),
                start = Offset(centerX, 0f),
                end = Offset(centerX, h),
                strokeWidth = 2f,
            )
            // Indicator jewel
            val markerX = (size.width * normalized).coerceIn(h / 2f, size.width - h / 2f)
            val markerColor = when {
                clamped >= 15 -> gold
                clamped <= -15 -> crimson
                else -> onBg
            }
            drawCircle(
                color = markerColor.copy(alpha = 0.28f),
                radius = h * 0.68f,
                center = Offset(markerX, h / 2f),
            )
            drawCircle(
                color = markerColor,
                radius = h * 0.42f,
                center = Offset(markerX, h / 2f),
            )
        }
        if (!compact) {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Eclipse Ruin",
                    style = MaterialTheme.typography.labelSmall,
                    color = crimson.copy(alpha = 0.85f),
                )
                Text(
                    text = "Twilight",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Golden Dawn",
                    style = MaterialTheme.typography.labelSmall,
                    color = gold.copy(alpha = 0.9f),
                )
            }
        }
    }
}

@Composable
fun ResourceBar(
    label: String,
    current: Int,
    max: Int,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val ratio by animateFloatAsState(
        targetValue = if (max > 0) (current.toFloat() / max.toFloat()).coerceIn(0f, 1f) else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 320f),
        label = "resource_ratio_$label",
    )
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "$current/$max",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio)
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(accent.copy(alpha = 0.75f), accent)
                        )
                    ),
            )
        }
    }
}

@Composable
fun PathTagBadge(
    pathTag: PathTag,
    modifier: Modifier = Modifier,
    overrideLabel: String? = null,
) {
    val (bg, fg, icon, defaultLabel) = when (pathTag) {
        PathTag.LIGHT -> Quad(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            Icons.Rounded.WbSunny,
            "LIGHT",
        )
        PathTag.SHADOW -> Quad(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            Icons.Rounded.DarkMode,
            "SHADOW",
        )
        PathTag.SCRIPTURE -> Quad(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.primary,
            Icons.Rounded.MenuBook,
            "SCRIPTURE",
        )
        PathTag.MAGIC -> Quad(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            Icons.Rounded.AutoAwesome,
            "MAGIC",
        )
        PathTag.NEUTRAL -> Quad(
            MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.onSurfaceVariant,
            Icons.Rounded.Balance,
            "BALANCE",
        )
    }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg,
        modifier = modifier.border(0.5.dp, fg.copy(alpha = 0.35f), RoundedCornerShape(999.dp)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = defaultLabel,
                tint = fg,
                modifier = Modifier.size(12.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = overrideLabel ?: defaultLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = fg,
            )
        }
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
