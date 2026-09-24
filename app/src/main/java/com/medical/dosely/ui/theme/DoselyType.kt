package com.medical.dosely.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font as GFONT
import androidx.compose.ui.text.googlefonts.GoogleFont
import com.medical.dosely.R

private val fontProvider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs
)

private val plusJakartaSans = FontFamily(
    GFONT(GoogleFont("Plus Jakarta Sans"), fontProvider, FontWeight.Normal),
    GFONT(GoogleFont("Plus Jakarta Sans"), fontProvider, FontWeight.Medium),
    GFONT(GoogleFont("Plus Jakarta Sans"), fontProvider, FontWeight.Bold)
)

val DoselyTypography = Typography(
    headlineLarge = Typography().headlineLarge.copy(
        fontFamily = plusJakartaSans,
        fontWeight = FontWeight.Bold
    ),
    bodyLarge = Typography().bodyLarge.copy(fontFamily = plusJakartaSans),
    bodyMedium = Typography().bodyMedium.copy(fontFamily = plusJakartaSans),
    labelLarge = Typography().labelLarge.copy(
        fontFamily = plusJakartaSans,
        fontWeight = FontWeight.Medium
    )
)