package com.farmbook.app.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.farmbook.app.R
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType

/**
 * Formula and metric explainer bottom sheet ("How is FCR / ADG / B:C calculated?").
 */
@Composable
fun InfoSheet(
    title: String,
    explanation: String,
    formulaText: String,
    onDismiss: () -> Unit,
    exampleTitle: String? = null,
    exampleBody: String? = null,
    projectType: ProjectModuleType? = null
) {
    FarmSheet(
        title = title,
        projectType = projectType,
        detent = FarmSheetDetent.HALF,
        onDismissRequest = onDismiss,
        primaryLabel = stringResource(R.string.popup_got_it),
        onPrimaryClick = onDismiss
    ) {
        Text(
            text = explanation,
            style = FarmTheme.typography.body,
            color = FarmTheme.colors.ink
        )
        Surface(
            shape = FarmTheme.shapes.card,
            color = FarmTheme.colors.surfaceAlt,
            border = BorderStroke(FarmTheme.spacing.hairline, FarmTheme.colors.line),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = formulaText,
                style = FarmTheme.typography.sectionTitle,
                color = FarmTheme.colors.ink,
                modifier = Modifier.padding(FarmTheme.spacing.md)
            )
        }
        if (!exampleTitle.isNullOrBlank() && !exampleBody.isNullOrBlank()) {
            Surface(
                shape = FarmTheme.shapes.card,
                color = FarmTheme.colors.surface,
                border = BorderStroke(FarmTheme.spacing.hairline, FarmTheme.colors.line),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(FarmTheme.spacing.md),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = exampleTitle,
                        style = FarmTheme.typography.label,
                        color = FarmTheme.colors.inkMuted
                    )
                    Text(
                        text = exampleBody,
                        style = FarmTheme.typography.body,
                        color = FarmTheme.colors.ink
                    )
                }
            }
        }
    }
}
