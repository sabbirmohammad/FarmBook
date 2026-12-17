package com.farmbook.app.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.sp
import com.farmbook.app.R

private val googleFontProvider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs
)

private val bricolageGoogleFont = GoogleFont("Bricolage Grotesque")
private val figtreeGoogleFont = GoogleFont("Figtree")

val BricolageFontFamily = FontFamily(
    Font(
        googleFont = bricolageGoogleFont,
        fontProvider = googleFontProvider,
        weight = FontWeight.SemiBold
    ),
    Font(
        googleFont = bricolageGoogleFont,
        fontProvider = googleFontProvider,
        weight = FontWeight(650)
    ),
    Font(
        googleFont = bricolageGoogleFont,
        fontProvider = googleFontProvider,
        weight = FontWeight.Bold
    )
)

val FigtreeFontFamily = FontFamily(
    Font(
        googleFont = figtreeGoogleFont,
        fontProvider = googleFontProvider,
        weight = FontWeight.Normal
    ),
    Font(
        googleFont = figtreeGoogleFont,
        fontProvider = googleFontProvider,
        weight = FontWeight.Medium
    ),
    Font(
        googleFont = figtreeGoogleFont,
        fontProvider = googleFontProvider,
        weight = FontWeight.SemiBold
    ),
    Font(
        googleFont = figtreeGoogleFont,
        fontProvider = googleFontProvider,
        weight = FontWeight.Bold
    )
)

/**
 * Tabular-figure feature string so money and measurement numerals align vertically.
 */
const val TABULAR_FIGURES = "tnum"

/**
 * Field Instrument typography roles from design spec section 3.
 */
@Immutable
data class FarmTypography(
    val heroNumber: TextStyle,
    val kpi: TextStyle,
    val screenTitle: TextStyle,
    val sectionTitle: TextStyle,
    val body: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
    val numericBody: TextStyle,
    val numericLabel: TextStyle
)

fun farmTypography(highSun: Boolean = false): FarmTypography {
    val bodyWeight = if (highSun) FontWeight.Medium else FontWeight.Normal
    val labelWeight = if (highSun) FontWeight.SemiBold else FontWeight.Medium
    return FarmTypography(
        heroNumber = TextStyle(
            fontFamily = BricolageFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 44.sp,
            lineHeight = 48.sp,
            fontFeatureSettings = TABULAR_FIGURES
        ),
        kpi = TextStyle(
            fontFamily = BricolageFontFamily,
            fontWeight = FontWeight(650),
            fontSize = 28.sp,
            lineHeight = 32.sp,
            fontFeatureSettings = TABULAR_FIGURES
        ),
        screenTitle = TextStyle(
            fontFamily = BricolageFontFamily,
            fontWeight = FontWeight(650),
            fontSize = 24.sp,
            lineHeight = 30.sp
        ),
        sectionTitle = TextStyle(
            fontFamily = FigtreeFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
            lineHeight = 24.sp
        ),
        body = TextStyle(
            fontFamily = FigtreeFontFamily,
            fontWeight = bodyWeight,
            fontSize = 16.sp,
            lineHeight = 24.sp
        ),
        label = TextStyle(
            fontFamily = FigtreeFontFamily,
            fontWeight = labelWeight,
            fontSize = 14.sp,
            lineHeight = 20.sp
        ),
        caption = TextStyle(
            fontFamily = FigtreeFontFamily,
            fontWeight = labelWeight,
            fontSize = 12.sp,
            lineHeight = 16.sp
        ),
        numericBody = TextStyle(
            fontFamily = FigtreeFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 16.sp,
            lineHeight = 24.sp,
            fontFeatureSettings = TABULAR_FIGURES
        ),
        numericLabel = TextStyle(
            fontFamily = FigtreeFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontFeatureSettings = TABULAR_FIGURES
        )
    )
}

fun FarmTypography.toMaterialTypography(): Typography = Typography(
    displayLarge = heroNumber,
    displayMedium = kpi,
    headlineMedium = screenTitle,
    titleLarge = sectionTitle,
    titleMedium = sectionTitle,
    bodyLarge = body,
    bodyMedium = label,
    labelLarge = label,
    labelMedium = caption,
    labelSmall = caption
)
