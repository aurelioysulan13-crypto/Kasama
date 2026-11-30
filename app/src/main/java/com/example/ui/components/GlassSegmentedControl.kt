package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GlassShapes
import com.example.ui.theme.KasamaMotion
import com.example.ui.theme.LocalKasamaTheme
import com.example.ui.theme.accentGlassTile
import com.example.ui.theme.glassPress
import com.example.ui.theme.glassTile

data class GlassSegmentOption<T>(
    val value: T,
    val label: String,
    val testTag: String? = null
)

@Composable
fun <T> GlassSegmentedControl(
    options: List<GlassSegmentOption<T>>,
    selectedValue: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    if (options.isEmpty()) return

    val theme = LocalKasamaTheme.current
    val trackShape = GlassShapes.Pill
    val selectedIndex = options.indexOfFirst { it.value == selectedValue }.coerceAtLeast(0)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .glassTile(dark = theme.dark, pressed = false, shape = trackShape)
            .padding(4.dp)
    ) {
        val segmentWidth = maxWidth / options.size
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = KasamaMotion.liquidSpring(),
            label = "segmentedIndicatorOffset"
        )

        // Sliding accent-tinted glass pill indicator
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .height(40.dp)
                .accentGlassTile(
                    dark = theme.dark,
                    accent = theme.accentColor,
                    pressed = false,
                    shape = trackShape
                )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { index, option ->
                val isSelected = index == selectedIndex
                val interactionSource = remember(option.value) { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()

                val textColor = when {
                    !enabled -> theme.textSecondary.copy(alpha = 0.5f)
                    isSelected && !theme.dark -> theme.accentColor
                    isSelected && theme.dark -> Color.White
                    else -> theme.textSecondary
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .then(
                            if (option.testTag != null) Modifier.testTag(option.testTag) else Modifier
                        )
                        .semantics { this.selected = isSelected }
                        .glassPress(
                            interactionSource = interactionSource,
                            shape = trackShape,
                            accentColor = theme.accentColor,
                            enabled = enabled,
                            role = Role.Tab,
                            onClick = { onSelect(option.value) }
                        )
                        .then(
                            if (isPressed && enabled && !isSelected) {
                                Modifier.glassTile(
                                    dark = theme.dark,
                                    pressed = true,
                                    shape = trackShape
                                )
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
