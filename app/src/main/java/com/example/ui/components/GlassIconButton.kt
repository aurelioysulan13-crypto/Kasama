package com.example.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GlassShapes
import com.example.ui.theme.LocalKasamaTheme
import com.example.ui.theme.glassDisc
import com.example.ui.theme.glassPress

@Composable
fun GlassIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentTinted: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val theme = LocalKasamaTheme.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val shape = GlassShapes.Disc

    val iconTint = when {
        !enabled -> theme.textSecondary.copy(alpha = 0.5f)
        accentTinted && !theme.dark -> theme.accentColor
        else -> theme.textPrimary
    }

    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .semantics { this.contentDescription = contentDescription }
            .glassPress(
                interactionSource = interactionSource,
                shape = shape,
                accentColor = theme.accentColor,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .glassDisc(
                    dark = theme.dark,
                    pressed = isPressed && enabled,
                    accentTint = if (accentTinted) theme.accentColor else null,
                    shape = shape
                ),
            contentAlignment = Alignment.Center
        ) {
            CompositionLocalProvider(LocalContentColor provides iconTint) {
                content()
            }
        }
    }
}
