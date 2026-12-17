@file:Suppress("DEPRECATION")

package com.farmbook.app.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font as GoogleFontRef
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import com.farmbook.app.R

private val googleFontProvider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs
)

private val bricolageGoogleFont = GoogleFont("Bricolage Grotesque")
private val figtreeGoogleFont = GoogleFont("Figtree")
private val hindSiliguriGoogleFont = GoogleFont("Hind Siliguri")
private val anekBanglaGoogleFont = GoogleFont("Anek Bangla")

val BricolageFontFamily = FontFamily(
    GoogleFontRef(googleFont = bricolageGoogleFont, fontProvider = googleFontProvider, weight = FontWeight.SemiBold),
    GoogleFontRef(googleFont = bricolageGoogleFont, fontProvider = googleFontProvider, weight = FontWeight(650)),
    GoogleFontRef(googleFont = bricolageGoogleFont, fontProvider = googleFontProvider, weight = FontWeight.Bold)
)

val FigtreeFontFamily = FontFamily(
    GoogleFontRef(googleFont = figtreeGoogleFont, fontProvider = googleFontProvider, weight = FontWeight.Normal),
    GoogleFontRef(googleFont = figtreeGoogleFont, fontProvider = googleFontProvider, weight = FontWeight.Medium),
    GoogleFontRef(googleFont = figtreeGoogleFont, fontProvider = googleFontProvider, weight = FontWeight.SemiBold),
    GoogleFontRef(googleFont = figtreeGoogleFont, fontProvider = googleFontProvider, weight = FontWeight.Bold)
)

/**
 * Bangla UI/body font: Hind Siliguri via Google Fonts with bundled offline Hind Siliguri
 * and Noto Sans Bengali variable TTF fallbacks so conjuncts & vowel signs never fall back to broken glyphs.
 */
@OptIn(ExperimentalTextApi::class)
val HindSiliguriFontFamily = FontFamily(
    GoogleFontRef(googleFont = hindSiliguriGoogleFont, fontProvider = googleFontProvider, weight = FontWeight.Normal),
    Font(resId = R.font.hind_siliguri_regular, weight = FontWeight.Normal),
    GoogleFontRef(googleFont = hindSiliguriGoogleFont, fontProvider = googleFontProvider, weight = FontWeight.Medium),
    Font(resId = R.font.hind_siliguri_medium, weight = FontWeight.Medium),
    GoogleFontRef(googleFont = hindSiliguriGoogleFont, fontProvider = googleFontProvider, weight = FontWeight.SemiBold),
    Font(resId = R.font.hind_siliguri_semibold, weight = FontWeight.SemiBold),
    GoogleFontRef(googleFont = hindSiliguriGoogleFont, fontProvider = googleFontProvider, weight = FontWeight.Bold),
    Font(resId = R.font.hind_siliguri_bold, weight = FontWeight.Bold),
    Font(
        resId = R.font.noto_sans_bengali,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        resId = R.font.noto_sans_bengali,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    )
)

/**
 * Bangla title/KPI display font: Anek Bangla via Google Fonts with bundled variable TTF
 * and Noto Sans Bengali fallback (actual weight axes used, never faux bold).
 */
@OptIn(ExperimentalTextApi::class)
val AnekBanglaFontFamily = FontFamily(
    GoogleFontRef(googleFont = anekBanglaGoogleFont, fontProvider = googleFontProvider, weight = FontWeight.SemiBold),
    Font(
        resId = R.font.anek_bangla,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    ),
    GoogleFontRef(googleFont = anekBanglaGoogleFont, fontProvider = googleFontProvider, weight = FontWeight.Bold),
    Font(
        resId = R.font.anek_bangla,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    ),
    Font(
        resId = R.font.noto_sans_bengali,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    ),
    Font(
        resId = R.font.noto_sans_bengali,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    )
)

/**
 * Tabular-figure feature string so English money and measurement numerals align vertically.
 */
const val TABULAR_FIGURES = "tnum"

private val BanglaSafeLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None
)

private val BanglaSafePlatformStyle = PlatformTextStyle(includeFontPadding = true)

/**
 * Field Instrument typography roles from design spec section 3 and Doc 06 Bangla typography rules.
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

fun farmTypography(highSun: Boolean = false, isBangla: Boolean = false): FarmTypography =
    if (isBangla) banglaTypography(highSun) else latinTypography(highSun)

private fun latinTypography(highSun: Boolean): FarmTypography {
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

private fun banglaTypography(highSun: Boolean): FarmTypography {
    val bodyWeight = if (highSun) FontWeight.Medium else FontWeight.Normal
    val labelWeight = if (highSun) FontWeight.SemiBold else FontWeight.Medium
    return FarmTypography(
        heroNumber = TextStyle(
            fontFamily = AnekBanglaFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 42.sp,
            lineHeight = 58.sp,
            letterSpacing = 0.sp,
            lineHeightStyle = BanglaSafeLineHeightStyle,
            platformStyle = BanglaSafePlatformStyle
        ),
        kpi = TextStyle(
            fontFamily = AnekBanglaFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp,
            lineHeight = 38.sp,
            letterSpacing = 0.sp,
            lineHeightStyle = BanglaSafeLineHeightStyle,
            platformStyle = BanglaSafePlatformStyle
        ),
        screenTitle = TextStyle(
            fontFamily = AnekBanglaFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 24.sp,
            lineHeight = 34.sp,
            letterSpacing = 0.sp,
            lineHeightStyle = BanglaSafeLineHeightStyle,
            platformStyle = BanglaSafePlatformStyle
        ),
        sectionTitle = TextStyle(
            fontFamily = HindSiliguriFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
            lineHeight = 26.sp,
            letterSpacing = 0.sp,
            lineHeightStyle = BanglaSafeLineHeightStyle,
            platformStyle = BanglaSafePlatformStyle
        ),
        body = TextStyle(
            fontFamily = HindSiliguriFontFamily,
            fontWeight = bodyWeight,
            fontSize = 16.sp,
            lineHeight = 25.sp,
            letterSpacing = 0.sp,
            lineHeightStyle = BanglaSafeLineHeightStyle,
            platformStyle = BanglaSafePlatformStyle
        ),
        label = TextStyle(
            fontFamily = HindSiliguriFontFamily,
            fontWeight = labelWeight,
            fontSize = 14.sp,
            lineHeight = 22.sp,
            letterSpacing = 0.sp,
            lineHeightStyle = BanglaSafeLineHeightStyle,
            platformStyle = BanglaSafePlatformStyle
        ),
        caption = TextStyle(
            fontFamily = HindSiliguriFontFamily,
            fontWeight = labelWeight,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            letterSpacing = 0.sp,
            lineHeightStyle = BanglaSafeLineHeightStyle,
            platformStyle = BanglaSafePlatformStyle
        ),
        numericBody = TextStyle(
            fontFamily = AnekBanglaFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = 24.sp,
            letterSpacing = 0.sp,
            lineHeightStyle = BanglaSafeLineHeightStyle,
            platformStyle = BanglaSafePlatformStyle
        ),
        numericLabel = TextStyle(
            fontFamily = HindSiliguriFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            letterSpacing = 0.sp,
            lineHeightStyle = BanglaSafeLineHeightStyle,
            platformStyle = BanglaSafePlatformStyle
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
