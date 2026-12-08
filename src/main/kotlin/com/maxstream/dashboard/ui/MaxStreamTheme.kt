package com.maxstream.dashboard.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp

object MaxStreamColors {
    val Background = Color(0xFF0D0D0D)
    val BackgroundElevated = Color(0xFF1A1A1A)
    val BackgroundCard = Color(0xFF242424)
    val Border = Color(0xFF333333)
    val Primary = Color(0xFF8B5CF6)
    val PrimaryContainer = Color(0xFF2B1D4E)
    val Green = Color(0xFF22D37C)
    val GreenBg = Color(0xFF153A2C)
    val Gold = Color(0xFFE8A91C)
    val GoldBg = Color(0xFF3D2D1A)
    val Red = Color(0xFFEF4444)
    val RedBg = Color(0xFF3B1818)
    val TextPrimary = Color(0xFFF5F5F5)
    val TextSecondary = Color(0xFFA3A3A3)
}

private val MaxStreamDarkScheme = darkColorScheme(
    primary = MaxStreamColors.Primary,
    onPrimary = Color.White,
    secondary = MaxStreamColors.Green,
    onSecondary = Color(0xFF111111),
    background = MaxStreamColors.Background,
    onBackground = MaxStreamColors.TextPrimary,
    surface = MaxStreamColors.BackgroundElevated,
    onSurface = MaxStreamColors.TextPrimary,
    surfaceVariant = MaxStreamColors.BackgroundCard,
    onSurfaceVariant = MaxStreamColors.TextSecondary,
    outline = MaxStreamColors.Border,
    error = MaxStreamColors.Red,
)

@Composable
fun MaxStreamTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MaxStreamDarkScheme,
        content = content,
    )
}

@Composable
fun MaxSectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = MaxStreamColors.TextSecondary,
        modifier = modifier.padding(vertical = 4.dp),
    )
}

@Composable
fun MaxSurfaceCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaxStreamColors.BackgroundElevated,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaxStreamColors.Border.copy(alpha = 0.7f)),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            content = content,
        )
    }
}

@Composable
fun MaxInfoBadge(
    text: String,
    containerColor: Color = MaxStreamColors.BackgroundCard,
    contentColor: Color = MaxStreamColors.TextPrimary,
) {
    Box(
        modifier = Modifier
            .background(containerColor, RoundedCornerShape(999.dp))
            .padding(horizontal = 12.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = contentColor,
        )
    }
}

@Composable
fun MaxPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(42.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaxStreamColors.Primary,
            contentColor = Color.White,
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
    ) {
        Text(text = text, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun MaxSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = MaxStreamColors.TextPrimary,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(42.dp),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaxStreamColors.Border),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = tint),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(text = text, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun MaxInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String = "",
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = if (placeholder.isNotBlank()) {
            { Text(placeholder, color = MaxStreamColors.TextSecondary.copy(alpha = 0.6f)) }
        } else null,
        singleLine = singleLine,
        visualTransformation = visualTransformation,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaxStreamColors.Primary,
            unfocusedBorderColor = MaxStreamColors.Border,
            focusedContainerColor = MaxStreamColors.BackgroundCard,
            unfocusedContainerColor = MaxStreamColors.BackgroundCard,
            focusedTextColor = MaxStreamColors.TextPrimary,
            unfocusedTextColor = MaxStreamColors.TextPrimary,
            focusedLabelColor = MaxStreamColors.Primary,
            unfocusedLabelColor = MaxStreamColors.TextSecondary,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
fun MaxStatCard(
    title: String,
    value: String,
    subtitle: String,
    accent: Color = MaxStreamColors.Primary,
    modifier: Modifier = Modifier,
) {
    MaxSurfaceCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaxStreamColors.TextSecondary,
            )
            Box(
                modifier = Modifier
                    .background(accent.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = "LIVE",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = MaxStreamColors.TextPrimary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaxStreamColors.TextSecondary,
        )
    }
}
