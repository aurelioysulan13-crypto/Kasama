package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GlassShapes
import com.example.ui.theme.KasamaColors
import com.example.ui.theme.KasamaMotion
import com.example.ui.theme.LocalKasamaTheme
import com.example.ui.theme.accentGlassTile
import com.example.ui.theme.glassBottom
import com.example.ui.theme.glassPress
import com.example.ui.theme.glassRim
import com.example.ui.theme.glassTop
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

@Composable
fun GlassSnackbar(
    visible: Boolean,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    val theme = LocalKasamaTheme.current
    val shape = GlassShapes.Card

    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = slideInVertically(
            animationSpec = KasamaMotion.openTween(),
            initialOffsetY = { it / 2 }
        ) + fadeIn(animationSpec = KasamaMotion.openTween()),
        exit = slideOutVertically(
            animationSpec = KasamaMotion.closeTween(),
            targetOffsetY = { it / 2 }
        ) + fadeOut(animationSpec = KasamaMotion.closeTween())
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .clip(shape)
                .hazeEffect(
                    state = theme.hazeState,
                    style = HazeStyle(
                        backgroundColor = theme.backdropColor,
                        blurRadius = KasamaColors.BarBackdropBlurRadius,
                        tint = HazeTint(theme.panelTint)
                    )
                )
                .background(
                    Brush.verticalGradient(
                        listOf(
                            glassTop(theme.dark, pressed = false),
                            glassBottom(theme.dark, pressed = false)
                        )
                    ),
                    shape
                )
                .border(0.75.dp, glassRim(theme.dark), shape)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = theme.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            if (!actionLabel.isNullOrBlank() && onActionClick != null) {
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val pillShape = GlassShapes.Pill
                val actionColor = if (theme.dark) Color.White else theme.accentColor

                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = actionColor,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 36.dp)
                        .minimumInteractiveComponentSize()
                        .glassPress(
                            interactionSource = interactionSource,
                            shape = pillShape,
                            accentColor = theme.accentColor,
                            role = Role.Button,
                            onClick = onActionClick
                        )
                        .accentGlassTile(
                            dark = theme.dark,
                            accent = theme.accentColor,
                            pressed = isPressed,
                            shape = pillShape
                        )
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
    }
}
