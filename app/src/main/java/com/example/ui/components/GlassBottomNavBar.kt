package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.navigation.KasamaTab
import com.example.ui.theme.GlassShapes
import com.example.ui.theme.KasamaColors
import com.example.ui.theme.KasamaMotion
import com.example.ui.theme.LocalKasamaTheme
import com.example.ui.theme.glassDisc
import com.example.ui.theme.glassPress
import com.example.ui.theme.glassRim
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

@Composable
fun GlassBottomNavBar(
    tabs: List<KasamaTab>,
    selectedTab: KasamaTab,
    onTabSelected: (KasamaTab) -> Unit,
    modifier: Modifier = Modifier,
    tasksBadgeCount: Int = 0
) {
    val theme = LocalKasamaTheme.current
    val navShape = GlassShapes.NavBar
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(navShape)
                .hazeEffect(
                    state = theme.hazeState,
                    style = HazeStyle(
                        backgroundColor = theme.backdropColor,
                        blurRadius = KasamaColors.BarBackdropBlurRadius,
                        tint = HazeTint(theme.panelTint)
                    )
                )
                .border(0.75.dp, glassRim(theme.dark), navShape)
                .padding(horizontal = 4.dp)
        ) {
            val slotWidth = maxWidth / tabs.size
            val discSize = 54.dp
            val targetOffsetX = slotWidth * selectedIndex + (slotWidth - discSize) / 2f

            val animatedOffsetX by animateDpAsState(
                targetValue = targetOffsetX,
                animationSpec = KasamaMotion.liquidSpring(),
                label = "navActiveDiscOffset"
            )

            // Sliding circular glass disc with accent tint
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = animatedOffsetX)
                    .size(discSize)
                    .glassDisc(
                        dark = theme.dark,
                        pressed = false,
                        accentTint = theme.accentColor,
                        shape = GlassShapes.Disc
                    )
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val interactionSource = remember(tab) { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()

                    val itemColor by animateColorAsState(
                        targetValue = when {
                            isSelected && !theme.dark -> theme.accentColor
                            isSelected && theme.dark -> Color.White
                            else -> theme.textSecondary
                        },
                        animationSpec = if (isSelected) KasamaMotion.openTween() else KasamaMotion.closeTween(),
                        label = "navItemTint_${tab.name}"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag(tab.testTag)
                            .semantics {
                                contentDescription = tab.contentDescription
                                selected = isSelected
                            }
                            .glassPress(
                                interactionSource = interactionSource,
                                shape = GlassShapes.Disc,
                                accentColor = theme.accentColor,
                                role = Role.Tab,
                                onClick = { onTabSelected(tab) }
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            KasamaTabIcon(
                                tab = tab,
                                tint = if (isPressed) theme.accentColor else itemColor,
                                size = 20.dp,
                                strokeWidth = 1.9.dp
                            )
                            if (tab == KasamaTab.TASKS && tasksBadgeCount > 0) {
                                val badgeText = if (tasksBadgeCount > 99) "99+" else tasksBadgeCount.toString()
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 9.dp, y = (-5).dp)
                                        .size(width = if (tasksBadgeCount > 9) 20.dp else 16.dp, height = 16.dp)
                                        .background(
                                            color = theme.accentColor.copy(alpha = if (theme.dark) 0.92f else 0.95f),
                                            shape = GlassShapes.Disc
                                        )
                                        .border(0.75.dp, Color.White.copy(alpha = 0.72f), GlassShapes.Disc)
                                        .testTag("tasks_nav_badge"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = badgeText,
                                        fontSize = 9.sp,
                                        lineHeight = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = tab.label,
                            fontFamily = FontFamily.Default,
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = itemColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
            }
        }
    }
}
