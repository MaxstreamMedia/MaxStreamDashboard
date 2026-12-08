package com.maxstream.dashboard.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Immutable
data class MaxPalette(
    val name: String,
    val accent: Color,
    val onAccent: Color,
    val focusBackground: Color,
    val background: Color,
    val surface: Color,
    val card: Color,
    val outline: Color = Color(0xFF252A2A),
    val textPrimary: Color = Color(0xFFF5F7F8),
    val textMuted: Color = Color(0xFF969CA3),
    val green: Color = Color(0xFF22D37C),
    val greenBg: Color = Color(0xFF153A2C),
    val gold: Color = Color(0xFFE8A91C),
    val goldBg: Color = Color(0xFF3D2D1A),
    val red: Color = Color(0xFFE36A8A),
    val redBg: Color = Color(0xFF3A1A26),
)

object MaxPalettes {
    val White = MaxPalette(
        name = "White",
        accent = Color(0xFFF5F5F5),
        onAccent = Color(0xFF111111),
        focusBackground = Color(0xFF303030),
        background = Color(0xFF0D0D0D),
        surface = Color(0xFF1A1A1A),
        card = Color(0xFF222222),
    )
    val ArcticBlue = MaxPalette(
        name = "Arctic Blue",
        accent = Color(0xFF498DF2),
        onAccent = Color.White,
        focusBackground = Color(0xFF1B3357),
        background = Color(0xFF0B0E14),
        surface = Color(0xFF141A24),
        card = Color(0xFF1C2432),
    )
    val Jade = MaxPalette(
        name = "Jade",
        accent = Color(0xFF22D37C),
        onAccent = Color(0xFF111111),
        focusBackground = Color(0xFF153A2C),
        background = Color(0xFF0B0F0D),
        surface = Color(0xFF131D19),
        card = Color(0xFF1A2822),
    )
    val Gold = MaxPalette(
        name = "Gold",
        accent = Color(0xFFE8A91C),
        onAccent = Color(0xFF111111),
        focusBackground = Color(0xFF3D2D1A),
        background = Color(0xFF0F0E0B),
        surface = Color(0xFF1D1A14),
        card = Color(0xFF262116),
    )
    val Violet = MaxPalette(
        name = "Violet",
        accent = Color(0xFF8B5CF6),
        onAccent = Color.White,
        focusBackground = Color(0xFF2B1D4E),
        background = Color(0xFF0D0B12),
        surface = Color(0xFF171422),
        card = Color(0xFF211C30),
    )

    val all = listOf(White, ArcticBlue, Jade, Gold, Violet)
}

val LocalMaxPalette = staticCompositionLocalOf { MaxPalettes.White }

private val JetBrainsSans: FontFamily by lazy {
    runCatching {
        FontFamily(
            Font(resource = "fonts/jetbrains_sans_regular.ttf", weight = FontWeight.Normal),
            Font(resource = "fonts/jetbrains_sans_semibold.ttf", weight = FontWeight.SemiBold),
            Font(resource = "fonts/jetbrains_sans_bold.ttf", weight = FontWeight.Bold),
        )
    }.getOrDefault(FontFamily.SansSerif)
}

@Composable
fun MaxStreamTheme(
    palette: MaxPalette = MaxPalettes.White,
    content: @Composable () -> Unit,
) {
    val scheme = darkColorScheme(
        primary = palette.accent,
        onPrimary = palette.onAccent,
        primaryContainer = palette.focusBackground,
        onPrimaryContainer = palette.textPrimary,
        secondary = palette.accent,
        onSecondary = palette.onAccent,
        background = palette.background,
        onBackground = palette.textPrimary,
        surface = palette.surface,
        onSurface = palette.textPrimary,
        surfaceVariant = palette.card,
        onSurfaceVariant = palette.textMuted,
        outline = palette.outline,
        outlineVariant = palette.outline,
        error = palette.red,
    )

    val typography = Typography(
        displayLarge = TextStyle(fontFamily = JetBrainsSans, fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold),
        headlineMedium = TextStyle(fontFamily = JetBrainsSans, fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold),
        headlineSmall = TextStyle(fontFamily = JetBrainsSans, fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold),
        titleLarge = TextStyle(fontFamily = JetBrainsSans, fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
        titleMedium = TextStyle(fontFamily = JetBrainsSans, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
        bodyLarge = TextStyle(fontFamily = JetBrainsSans, fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Normal),
        bodyMedium = TextStyle(fontFamily = JetBrainsSans, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal),
        bodySmall = TextStyle(fontFamily = JetBrainsSans, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal),
        labelLarge = TextStyle(fontFamily = JetBrainsSans, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold),
        labelMedium = TextStyle(fontFamily = JetBrainsSans, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold),
        labelSmall = TextStyle(fontFamily = JetBrainsSans, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium),
    )

    CompositionLocalProvider(LocalMaxPalette provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            typography = typography,
            content = content,
        )
    }
}

@Composable
fun MaxSectionLabel(text: String, modifier: Modifier = Modifier) {
    val palette = LocalMaxPalette.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = palette.textMuted,
        fontWeight = FontWeight.Bold,
        modifier = modifier.padding(top = 6.dp, bottom = 2.dp),
    )
}

@Composable
fun MaxSurfaceCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalMaxPalette.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = palette.surface,
        shape = RoundedCornerShape(24.dp),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            content = content,
        )
    }
}

@Composable
fun MaxSidebarItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalMaxPalette.current
    val background = if (selected) palette.accent.copy(alpha = 0.08f) else Color.Transparent
    val iconChip = if (selected) palette.accent.copy(alpha = 0.15f) else Color.Transparent
    val contentColor = if (selected) palette.textPrimary else palette.textMuted
    val itemShape = RoundedCornerShape(10.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .clip(itemShape)
            .background(background, itemShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            modifier = Modifier.size(34.dp),
            color = iconChip,
            shape = RoundedCornerShape(8.dp),
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (selected) palette.accent else palette.textMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = contentColor,
        )
    }
}

@Composable
fun MaxInfoBadge(
    text: String,
    containerColor: Color = LocalMaxPalette.current.card,
    contentColor: Color = LocalMaxPalette.current.textPrimary,
) {
    Box(
        modifier = Modifier
            .background(containerColor, RoundedCornerShape(999.dp))
            .padding(horizontal = 12.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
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
    val palette = LocalMaxPalette.current
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.accent,
            contentColor = palette.onAccent,
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun MaxSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = LocalMaxPalette.current.textPrimary,
) {
    val palette = LocalMaxPalette.current
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(44.dp),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, palette.outline),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = tint),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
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
    val palette = LocalMaxPalette.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = if (placeholder.isNotBlank()) {
            { Text(placeholder, color = palette.textMuted.copy(alpha = 0.6f)) }
        } else null,
        singleLine = singleLine,
        visualTransformation = visualTransformation,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = palette.accent,
            unfocusedBorderColor = palette.outline,
            focusedContainerColor = palette.card,
            unfocusedContainerColor = palette.card,
            focusedTextColor = palette.textPrimary,
            unfocusedTextColor = palette.textPrimary,
            focusedLabelColor = palette.accent,
            unfocusedLabelColor = palette.textMuted,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
fun MaxStatCard(
    title: String,
    value: String,
    subtitle: String,
    accent: Color = LocalMaxPalette.current.accent,
    modifier: Modifier = Modifier,
) {
    val palette = LocalMaxPalette.current
    MaxSurfaceCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = palette.textMuted,
            )
            Box(
                modifier = Modifier
                    .background(accent.copy(alpha = 0.16f), RoundedCornerShape(999.dp))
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
            style = MaterialTheme.typography.displayLarge,
            color = palette.textPrimary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textMuted,
        )
    }
}
