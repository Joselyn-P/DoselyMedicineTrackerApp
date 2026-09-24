package com.medical.dosely.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// FONT

private val DoselyColorScheme = lightColorScheme(
    primary = DoselyColors.Primary,
    secondary = DoselyColors.Secondary,
    tertiary = DoselyColors.Tertiary,
    background = DoselyColors.Neutral,
    surface = DoselyColors.Neutral,
    onPrimary = Color.White,
    onBackground = DoselyColors.PrimaryText,
    onSurface = DoselyColors.PrimaryText
)

@Composable
fun DoselyTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DoselyColorScheme,
        typography = DoselyTypography, //CHANGE THIS
        content = content
    )
}