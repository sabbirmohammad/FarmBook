package com.farmbook.app.core.designsystem.component

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.DateStyle
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.common.format.formatSignedWeightDelta
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.core.designsystem.icon.ProjectGlyph
import com.farmbook.app.core.designsystem.theme.FarmBookTheme
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import java.time.LocalDate
import java.util.Locale

/**
 * Hidden gallery screen inspecting every Field Instrument token and component in light/dark/high-sun/200% font.
 */
@Composable
fun DesignGalleryScreen(modifier: Modifier = Modifier, onBackClick: (() -> Unit)? = null) {
    var darkTheme by remember { mutableStateOf(false) }
    var highSun by remember { mutableStateOf(false) }
    var largeFont by remember { mutableStateOf(false) }
    var banglaPreview by remember { mutableStateOf(false) }

    val baseDensity = LocalDensity.current
    val effectiveDensity = if (largeFont) {
        Density(density = baseDensity.density, fontScale = 2.0f)
    } else {
        baseDensity
    }
    val baseContext = LocalContext.current
    val baseConfig = LocalConfiguration.current
    val targetLocale = remember(banglaPreview) {
        if (banglaPreview) Locale.forLanguageTag("bn") else Locale.ENGLISH
    }
    val localizedConfig = remember(baseConfig, targetLocale) {
        Configuration(baseConfig).apply { setLocale(targetLocale) }
    }
    val localizedContext = remember(baseContext, localizedConfig) {
        baseContext.createConfigurationContext(localizedConfig)
    }

    CompositionLocalProvider(
        LocalDensity provides effectiveDensity,
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedConfig,
        LocalResources provides localizedContext.resources
    ) {
        FarmBookTheme(
            darkTheme = darkTheme,
            highSunMode = highSun,
            isBangla = banglaPreview,
            formatConfig = FormatConfig(isBangla = banglaPreview, useBengaliDigits = banglaPreview)
        ) {
            DesignGalleryContent(
                darkTheme = darkTheme,
                onDarkThemeChange = { darkTheme = it },
                highSun = highSun,
                onHighSunChange = { highSun = it },
                largeFont = largeFont,
                onLargeFontChange = { largeFont = it },
                banglaPreview = banglaPreview,
                onBanglaPreviewChange = { banglaPreview = it },
                onBackClick = onBackClick,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun DesignGalleryContent(
    darkTheme: Boolean,
    onDarkThemeChange: (Boolean) -> Unit,
    highSun: Boolean,
    onHighSunChange: (Boolean) -> Unit,
    largeFont: Boolean,
    onLargeFontChange: (Boolean) -> Unit,
    banglaPreview: Boolean,
    onBanglaPreviewChange: (Boolean) -> Unit,
    onBackClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val snackbarState = rememberFarmSnackbarState()
    var showSheet by remember { mutableStateOf(false) }
    var selectedPeriod by remember { mutableStateOf(ChartPeriod.D30) }
    var eggsCount by remember { mutableIntStateOf(420) }
    var demoWeightKg by remember { mutableDoubleStateOf(312.4) }
    var demoWeightUnit by remember { mutableStateOf<TapeUnit>(TapeUnit.Kg) }
    var demoDeltaVisible by remember { mutableStateOf(false) }
    var demoGirthCm by remember { mutableDoubleStateOf(165.0) }
    var demoGirthUnit by remember { mutableStateOf<TapeUnit>(TapeUnit.Cm) }

    val snackbarMsg = stringResource(R.string.gallery_sample_snackbar_msg)
    val undoLabel = stringResource(R.string.action_undo)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = FarmTheme.colors.bg,
        snackbarHost = {
            FarmSnackbarHost(
                state = snackbarState,
                modifier = Modifier.navigationBarsPadding()
            )
        },
        topBar = {
            CollapsingAccentTopBar(
                title = stringResource(R.string.gallery_title),
                subtitle = stringResource(R.string.gallery_subtitle),
                projectType = ProjectModuleType.COW,
                onBackClick = onBackClick,
                actions = { OfflineChip() },
                expandedContent = {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs),
                        verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xxs)
                    ) {
                        FilterChip(
                            selected = darkTheme,
                            onClick = { onDarkThemeChange(!darkTheme) },
                            label = { Text(stringResource(R.string.gallery_toggle_dark)) }
                        )
                        FilterChip(
                            selected = highSun,
                            onClick = { onHighSunChange(!highSun) },
                            label = { Text(stringResource(R.string.gallery_toggle_high_sun)) }
                        )
                        FilterChip(
                            selected = largeFont,
                            onClick = { onLargeFontChange(!largeFont) },
                            label = { Text(stringResource(R.string.gallery_toggle_large_font)) }
                        )
                        FilterChip(
                            selected = banglaPreview,
                            onClick = { onBanglaPreviewChange(!banglaPreview) },
                            label = { Text(stringResource(R.string.language_option_bangla)) }
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("gallery_list"),
            contentPadding = PaddingValues(FarmTheme.spacing.screenPadding),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.md)
        ) {
            item(key = "tape_dial") {
                GallerySectionTitle(stringResource(R.string.gallery_section_tape_dial))
                Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
                TapeDial(
                    label = stringResource(R.string.gallery_tape_weight_label),
                    valueCanonical = demoWeightKg,
                    onValueCanonicalChange = { demoWeightKg = it },
                    previousCanonical = 309.0,
                    unit = demoWeightUnit,
                    onUnitChange = { demoWeightUnit = it },
                    accentColor = FarmTheme.colors.cow.accent,
                    onDragFinished = { demoDeltaVisible = true }
                )
                AnimatedVisibility(visible = demoDeltaVisible) {
                    val cfg = FarmTheme.formatConfig
                    val delta = demoWeightKg - 309.0
                    val dir = when {
                        delta > 0.05 -> DeltaDirection.GAIN
                        delta < -0.05 -> DeltaDirection.LOSS
                        else -> DeltaDirection.NEUTRAL
                    }
                    val weightUnit = if (demoWeightUnit == TapeUnit.Lb) WeightUnit.LB else WeightUnit.KG
                    val deltaLabel = formatSignedWeightDelta(delta, weightUnit, cfg).orEmpty()
                    val prevDateLabel = AppFormatter.formatDate(LocalDate.of(2026, 11, 12), cfg, DateStyle.SHORT)
                    Row(modifier = Modifier.padding(top = FarmTheme.spacing.xs)) {
                        DeltaPill(
                            text = deltaLabel,
                            direction = dir,
                            caption = stringResource(R.string.today_vs_prev_short, prevDateLabel)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
                TapeDial(
                    label = stringResource(R.string.gallery_tape_length_label),
                    valueCanonical = demoGirthCm,
                    onValueCanonicalChange = { demoGirthCm = it },
                    minCanonical = 80.0,
                    maxCanonical = 250.0,
                    unit = demoGirthUnit,
                    onUnitChange = { demoGirthUnit = it },
                    accentColor = FarmTheme.colors.cow.accent
                )
            }

            item(key = "tokens") {
                GallerySectionTitle(stringResource(R.string.gallery_section_tokens))
                Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
                TokensPreviewCard()
            }

            item(key = "type") {
                GallerySectionTitle(stringResource(R.string.gallery_section_type))
                Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
                TypographyPreviewCard()
            }

            item(key = "buttons") {
                GallerySectionTitle(stringResource(R.string.gallery_section_buttons))
                Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
                FarmCard {
                    PrimaryButton(
                        text = stringResource(R.string.gallery_sample_primary),
                        onClick = {},
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
                    SecondaryButton(
                        text = stringResource(R.string.gallery_sample_secondary),
                        onClick = {},
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item(key = "cards") {
                GallerySectionTitle(stringResource(R.string.gallery_section_cards))
                Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
                ) {
                    KpiTile(
                        label = "Latest weight",
                        value = "312.5 kg",
                        deltaText = "+3.4 kg",
                        deltaDirection = DeltaDirection.GAIN,
                        modifier = Modifier.weight(1f),
                        onClick = {}
                    )
                    KpiTile(
                        label = "Mortality",
                        value = "3.8%",
                        deltaText = "+1.1%",
                        deltaDirection = DeltaDirection.LOSS,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
                FarmCard {
                    VitalStrip(
                        readings = listOf(
                            VitalReading("DO", "5.8", VitalStatus.OK),
                            VitalReading("pH", "7.9", VitalStatus.OK),
                            VitalReading("Temp", "30°", VitalStatus.WARN),
                            VitalReading("NH3", "0.4", VitalStatus.ALERT)
                        )
                    )
                }
            }

            item(key = "projects") {
                GallerySectionTitle(stringResource(R.string.gallery_section_projects))
                Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
                ProjectCard(
                    name = "Dairy & Fattening Barn",
                    type = ProjectModuleType.COW,
                    kpiLabel = "Net profit this month",
                    kpiValue = "$1,840",
                    sparklinePoints = listOf(10f, 12f, 11f, 14f, 15f, 14f, 18f),
                    deltaText = "+14.2%",
                    deltaDirection = DeltaDirection.GAIN,
                    onClick = {}
                )
                Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
                UnitCard(
                    title = "Pond North-1",
                    subtitle = "Rohu & Catla · Day 48",
                    projectType = ProjectModuleType.FISH,
                    metricValue = "1,420 kg",
                    deltaText = "+110 kg",
                    deltaDirection = DeltaDirection.GAIN,
                    vitalReadings = listOf(
                        VitalReading("DO", "5.8", VitalStatus.OK),
                        VitalReading("Temp", "30°", VitalStatus.WARN)
                    ),
                    dueChipText = "Water test due today",
                    dueChipIsWarn = true,
                    onClick = {}
                )
            }

            item(key = "charts") {
                GallerySectionTitle(stringResource(R.string.gallery_section_charts))
                Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
                ChartCard(
                    title = "Herd weight trend",
                    selectedPeriod = selectedPeriod,
                    onPeriodSelected = { selectedPeriod = it },
                    onViewAsTableClick = {},
                    insight = "Gaining 0.62 kg/day, 12% above herd average."
                ) {
                    Sparkline(
                        points = listOf(220f, 232f, 245f, 260f, 272f, 290f, 312f),
                        lineColor = FarmTheme.colors.cow.accent,
                        fillColor = FarmTheme.colors.cow.accentSoft,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                    )
                }
                Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
                StepperRow(
                    label = "Good eggs",
                    value = eggsCount,
                    unit = "eggs",
                    onValueChange = { eggsCount = it }
                )
            }

            item(key = "popups") {
                GallerySectionTitle(stringResource(R.string.popup_gallery_title))
                Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
                PopupSystemGallerySection(snackbarState = snackbarState)
            }

            item(key = "states") {
                GallerySectionTitle(stringResource(R.string.gallery_section_states))
                Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
                FarmCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
                    ) {
                        SecondaryButton(
                            text = stringResource(R.string.gallery_open_sheet),
                            onClick = { showSheet = true },
                            modifier = Modifier.weight(1f)
                        )
                        SecondaryButton(
                            text = stringResource(R.string.gallery_trigger_undo),
                            onClick = {
                                snackbarState.show(
                                    message = snackbarMsg,
                                    tone = FarmSnackbarTone.SUCCESS,
                                    actionLabel = undoLabel,
                                    onAction = {}
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
                FarmCard {
                    EmptyState(
                        title = stringResource(R.string.gallery_empty_title),
                        message = stringResource(R.string.gallery_empty_message),
                        ctaText = stringResource(R.string.gallery_empty_cta),
                        onCtaClick = {}
                    )
                }
            }
        }
    }

    if (showSheet) {
        FarmSheet(
            title = stringResource(R.string.gallery_sheet_title),
            detent = FarmSheetDetent.COMPACT,
            onDismissRequest = { showSheet = false },
            primaryLabel = stringResource(R.string.action_close),
            onPrimaryClick = { showSheet = false }
        ) {
            Text(
                text = stringResource(R.string.gallery_sheet_body),
                style = FarmTheme.typography.body,
                color = FarmTheme.colors.inkMuted
            )
        }
    }
}

@Composable
private fun GallerySectionTitle(title: String) {
    Text(
        text = title,
        style = FarmTheme.typography.sectionTitle,
        color = FarmTheme.colors.ink
    )
}

@Composable
private fun TokensPreviewCard() {
    FarmCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
        ) {
            ColorSwatch("Brand", FarmTheme.colors.brand)
            ColorSwatch("Gain", FarmTheme.colors.gain)
            ColorSwatch("Loss", FarmTheme.colors.loss)
            ColorSwatch("Warn", FarmTheme.colors.warn)
            ProjectModuleType.entries.forEach { type ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(FarmTheme.shapes.chip)
                            .background(FarmTheme.projectAccent(type).accentSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        ProjectGlyph(type = type, size = 22.dp)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = type.name.lowercase().replaceFirstChar { it.uppercase() },
                        style = FarmTheme.typography.caption,
                        color = FarmTheme.colors.inkMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorSwatch(name: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(FarmTheme.shapes.chip)
                .background(color)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = name,
            style = FarmTheme.typography.caption,
            color = FarmTheme.colors.inkMuted
        )
    }
}

@Composable
private fun TypographyPreviewCard() {
    FarmCard {
        Text(
            text = "312.5 kg",
            style = FarmTheme.typography.heroNumber,
            color = FarmTheme.colors.ink
        )
        Text(text = "$1,840.50", style = FarmTheme.typography.kpi, color = FarmTheme.colors.brand)
        Text(
            text = "Screen title · 24/30",
            style = FarmTheme.typography.screenTitle,
            color = FarmTheme.colors.ink
        )
        Text(
            text = "Section title · 18/24",
            style = FarmTheme.typography.sectionTitle,
            color = FarmTheme.colors.ink
        )
        Text(
            text = "Body text · 16/24 Figtree",
            style = FarmTheme.typography.body,
            color = FarmTheme.colors.ink
        )
        Text(
            text = "Label · 14/20 · Tabular 012345",
            style = FarmTheme.typography.numericLabel,
            color = FarmTheme.colors.inkMuted
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DesignGalleryLightPreview() {
    FarmBookTheme {
        DesignGalleryScreen()
    }
}

@Preview(showBackground = true)
@Composable
private fun DesignGalleryDarkPreview() {
    FarmBookTheme(darkTheme = true) {
        DesignGalleryScreen()
    }
}

@Preview(showBackground = true, fontScale = 2.0f)
@Composable
private fun DesignGalleryLargeFontPreview() {
    FarmBookTheme {
        DesignGalleryScreen()
    }
}
