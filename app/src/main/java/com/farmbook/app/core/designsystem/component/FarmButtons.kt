package com.farmbook.app.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.farmbook.app.core.designsystem.theme.FarmBookTheme
import com.farmbook.app.core.designsystem.theme.FarmTheme

/**
 * Full-height (56dp) field-proof primary action button using brand or accent color.
 */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null,
    containerColor: Color = FarmTheme.colors.brand,
    contentColor: Color = FarmTheme.colors.onBrand
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = FarmTheme.spacing.primaryActionHeight),
        enabled = enabled && !loading,
        shape = FarmTheme.shapes.pill,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = FarmTheme.colors.surfaceAlt,
            disabledContentColor = FarmTheme.colors.inkMuted
        ),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
            focusedElevation = 0.dp,
            hoveredElevation = 0.dp
        )
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = contentColor
            )
            Spacer(modifier = Modifier.width(FarmTheme.spacing.xs))
        } else if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(FarmTheme.spacing.xs))
        }
        Text(
            text = text,
            style = FarmTheme.typography.label,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Tonal/outlined secondary action button meeting >=48dp touch target.
 */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = FarmTheme.spacing.minTouchTarget),
        enabled = enabled,
        shape = FarmTheme.shapes.pill,
        border = BorderStroke(FarmTheme.spacing.hairline, FarmTheme.colors.line),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = FarmTheme.colors.surface,
            contentColor = FarmTheme.colors.ink,
            disabledContentColor = FarmTheme.colors.inkMuted
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(FarmTheme.spacing.xs))
        }
        Text(
            text = text,
            style = FarmTheme.typography.label,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ButtonsLightPreview() {
    FarmBookTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PrimaryButton(
                text = "Save weight",
                onClick = {},
                modifier = Modifier.fillMaxWidth()
            )
            SecondaryButton(
                text = "I have a scale reading too",
                onClick = {},
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ButtonsDarkPreview() {
    FarmBookTheme(darkTheme = true) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PrimaryButton(
                text = "Save weight",
                onClick = {},
                modifier = Modifier.fillMaxWidth()
            )
            SecondaryButton(
                text = "I have a scale reading too",
                onClick = {},
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
