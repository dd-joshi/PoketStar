package com.lab.gharboard.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val GBg = Color(0xFFFFF9EF)
val GSurface = Color(0xFFFFFFFF)
val GPrimary = Color(0xFF087F73)
val GSun = Color(0xFFFFC93C)
val GCoral = Color(0xFFFF7A59)
val GSuccess = Color(0xFF257B3A)
val GWaiting = Color(0xFF916000)
val GPending = Color(0xFF66717D)
val GDanger = Color(0xFFE5484D)
val GPapa = Color(0xFF3E4C9A)
val GInk = Color(0xFF2B2620)
val GMuted = Color(0xFF6B6455)
val GSoft = Color(0xFFF3EBDD)

val KidColors = listOf(Color(0xFF12A594), Color(0xFFF2793B), Color(0xFF7C5CD6), Color(0xFFE85D8D))

fun kidColor(i: Int): Color = KidColors[((i % KidColors.size) + KidColors.size) % KidColors.size]

@Composable
fun GharTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = GPrimary,
            onPrimary = Color.White,
            primaryContainer = Color(0xFFD9F0EC),
            onPrimaryContainer = Color(0xFF0A3F38),
            secondary = Color(0xFFAF472C),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFFFE7C2),
            onSecondaryContainer = Color(0xFF5B3A00),
            background = GBg,
            onBackground = GInk,
            surface = GSurface,
            onSurface = GInk,
            surfaceVariant = GSoft,
            surfaceContainerHighest = GSurface,
            surfaceContainer = Color(0xFFFFF3DC),
            surfaceContainerLow = GBg,
            onSurfaceVariant = GMuted,
            outline = Color(0xFFB9B0A0),
            error = GDanger,
            onError = Color.White,
        ),
        content = content,
    )
}
