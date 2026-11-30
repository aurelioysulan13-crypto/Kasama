package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GlassShapes
import com.example.ui.theme.KasamaMotion
import com.example.ui.theme.LocalKasamaTheme
import com.example.ui.theme.accentGlassBottom
import com.example.ui.theme.accentGlassTop
import com.example.ui.theme.glassBottom
import com.example.ui.theme.glassDisc
import com.example.ui.theme.glassPress
import com.example.ui.theme.glassRim
import com.example.ui.theme.glassTop

@Composable
fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accessibilityLabel: String = "Toggle switch"
) {
    val theme = LocalKasamaTheme.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val trackShape = GlassShapes.Pill
    val thumbShape = GlassShapes.Disc

    val trackTop by animateColorAsState(
        targetValue = if (checked) {
            accentGlassTop(theme.dark, theme.accentColor, isPressed && enabled)
        } else {
            glassTop(theme.dark, isPressed && enabled)
        },
        animationSpec = if (checked) KasamaMotion.openTween() else KasamaMotion.closeTween(),
        label = "switchTrackTop"
    )
    val trackBottom by animateColorAsState(
        targetValue = if (checked) {
            accentGlassBottom(theme.dark, theme.accentColor, isPressed && enabled)
        } else {
            glassBottom(theme.dark, isPressed && enabled)
        },
        animationSpec = if (checked) KasamaMotion.openTween() else KasamaMotion.closeTween(),
        label = "switchTrackBottom"
    )

    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 0.dp,
        animationSpec = KasamaMotion.liquidSpring(),
        label = "switchThumbOffset"
    )

    Box(
        modifier = modifier
            .sizeIn(minWidth = 54.dp, minHeight = 48.dp)
            .semantics {
                contentDescription = accessibilityLabel
                toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
            }
            .glassPress(
                interactionSource = interactionSource,
                shape = trackShape,
                accentColor = theme.accentColor,
                enabled = enabled,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 54.dp, height = 32.dp)
                .background(Brush.verticalGradient(listOf(trackTop, trackBottom)), trackShape)
                .border(0.75.dp, glassRim(theme.dark), trackShape)
                .clip(trackShape)
                .padding(3.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(26.dp)
                    .glassDisc(
                        dark = theme.dark,
                        pressed = isPressed && enabled,
                        shape = thumbShape
                    )
            )
        }
    }
}
