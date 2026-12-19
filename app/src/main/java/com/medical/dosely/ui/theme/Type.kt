package com.medical.dosely.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import com.medical.dosely.R

private val fontProvider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs
)

private val jakartaFont = GoogleFont("Plus Jakarta Sans")

private val plusJakartaSans = FontFamily(
    Font(jakartaFont, fontProvider, FontWeight.Normal),
    Font(jakartaFont, fontProvider, FontWeight.Medium),
    Font(jakartaFont, fontProvider, FontWeight.SemiBold),
    Font(jakartaFont, fontProvider, FontWeight.Bold),
    Font(jakartaFont, fontProvider, FontWeight.ExtraBold)
)

private val baseline = Typography()

private fun TextStyle.jakarta(weight: FontWeight) =
    copy(fontFamily = plusJakartaSans, fontWeight = weight)

val DoselyTypography = Typography(
    // Display
    displayLarge = baseline.displayLarge.jakarta(FontWeight.Bold),
    displayMedium = baseline.displayMedium.jakarta(FontWeight.Bold),
    displaySmall = baseline.displaySmall.jakarta(FontWeight.Bold),

    // Headline
    headlineLarge = baseline.headlineLarge.jakarta(FontWeight.Bold),
    headlineMedium = baseline.headlineMedium.jakarta(FontWeight.Bold),
    headlineSmall = baseline.headlineSmall.jakarta(FontWeight.SemiBold),

    // Title
    titleLarge = baseline.titleLarge.jakarta(FontWeight.Bold),
    titleMedium = baseline.titleMedium.jakarta(FontWeight.SemiBold),
    titleSmall = baseline.titleSmall.jakarta(FontWeight.SemiBold),

    // Body
    bodyLarge = baseline.bodyLarge.jakarta(FontWeight.Normal),
    bodyMedium = baseline.bodyMedium.jakarta(FontWeight.Normal),
    bodySmall = baseline.bodySmall.jakarta(FontWeight.Normal),

    // Label
    labelLarge = baseline.labelLarge.jakarta(FontWeight.Medium),
    labelMedium = baseline.labelMedium.jakarta(FontWeight.Medium),
    labelSmall = baseline.labelSmall.jakarta(FontWeight.Medium)
)