package com.glasstv.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 1.0 = default. The slider in the launcher settings changes this live. */
val LocalGlassIntensity = compositionLocalOf { 1f }

@Composable
fun GlassTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color.White,
            onPrimary = Color.Black,
            background = Color(0xFF05060A),
            surface = Color(0xFF101018),
        ),
        content = content,
    )
}

/**
 * Liquid-glass surface: soft shadow, dark base for text contrast, a bright-to-clear
 * gradient fill and a light-catching edge highlight.
 */
@Composable
fun Modifier.glass(
    shape: Shape,
    elevation: Dp = 10.dp,
    base: Color = Color.Black.copy(alpha = 0.16f),
): Modifier {
    val k = LocalGlassIntensity.current
    return this
        .shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = 0.30f),
            spotColor = Color.Black.copy(alpha = 0.40f),
        )
        .clip(shape)
        .background(base)
        .background(
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = (0.28f * k).coerceAtMost(1f)),
                    Color.White.copy(alpha = (0.09f * k).coerceAtMost(1f)),
                )
            )
        )
        .border(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = (0.65f * k).coerceAtMost(1f)),
                    Color.White.copy(alpha = 0.05f),
                    Color.White.copy(alpha = (0.30f * k).coerceAtMost(1f)),
                )
            ),
            shape = shape,
        )
}
