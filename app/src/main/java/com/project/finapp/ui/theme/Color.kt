package com.project.finapp.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

val LightScheme = lightColorScheme(
    primary = Color(0xFF0B6E69),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB2EFE9),
    background = Color(0xFFF4F7F6),
    surface = Color.White,
    surfaceVariant = Color(0xFFE6EEEC),
    onSurfaceVariant = Color(0xFF4A5C59)
)

val DarkScheme = darkColorScheme(
    primary = Color(0xFF6FD6CF),
    onPrimary = Color(0xFF00201E),
    background = Color(0xFF0E1514),
    surface = Color(0xFF162120),
    surfaceVariant = Color(0xFF223130),
    onSurfaceVariant = Color(0xFFBCCBC8)
)

val GREEN = Color(0xFF2E7D32)
val RED = Color(0xFFC62828)
val BLUE = Color(0xFF1565C0)
val PURPLE = Color(0xFF6A1B9A)
val HEADER_GRADIENT = listOf(Color(0xFF0B6E69), Color(0xFF1B998B))