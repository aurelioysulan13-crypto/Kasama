package com.example.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GlassShapes
import com.example.ui.theme.LocalKasamaTheme
import com.example.ui.theme.accentGlassTile
import com.example.ui.theme.glassPress
import com.example.ui.theme.glassTile

enum class GlassButtonStyle {
    Primary,
    Secondary
}

@Composable
fun GlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: GlassButtonStyle = GlassButtonStyle.Primary,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val theme = LocalKasamaTheme.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val shape = GlassShapes.TileSmall

    val tileModifier = when (style) {
        GlassButtonStyle.Primary -> Modifier.accentGlassTile(
            dark = theme.dark,
            accent = theme.accentColor,
            pressed = isPressed && enabled,
            shape = shape
        )
        GlassButtonStyle.Secondary -> Modifier.glassTile(
            dark = theme.dark,
            pressed = isPressed && enabled,
            shape = shape
        )
    }

    val contentColor = when {
        !enabled -> theme.textSecondary.copy(alpha = 0.5f)
        style == GlassButtonStyle.Primary && !theme.dark -> theme.accentColor
        style == GlassButtonStyle.Primary && theme.dark -> Color.White
        else -> theme.textPrimary
    }

    Row(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .glassPress(
                interactionSource = interactionSource,
                shape = shape,
                accentColor = theme.accentColor,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .then(tileModifier)
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompositionLocalProvider(
            LocalContentColor provides contentColor,
            LocalTextStyle provides MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.SemiBold,
                color = contentColor
            )
        ) {
            content()
        }
    }
}
