package com.example.ui.screens.teacher

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Grade
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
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
import com.example.data.remote.UserProfile
import com.example.ui.components.GlassBackdrop
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonStyle
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassOverlayHost
import com.example.ui.components.GlassTopBar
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
import dev.chrisbanes.haze.hazeSource

private enum class TeacherTab(
    val label: String,
    val icon: ImageVector,
    val comingSoonDetail: String,
    val testTag: String
) {
    CLASSES(
        label = "Classes",
        icon = Icons.Outlined.CalendarMonth,
        comingSoonDetail = "Teaching schedules across sections and grade levels will live here.",
        testTag = "teacher_tab_classes"
    ),
    ATTENDANCE(
        label = "Attendance",
        icon = Icons.Outlined.Checklist,
        comingSoonDetail = "Daily attendance tracking for each class section will live here.",
        testTag = "teacher_tab_attendance"
    ),
    WORK(
        label = "Work",
        icon = Icons.Outlined.AssignmentTurnedIn,
        comingSoonDetail = "Classwork, assignments, and submission tracking will live here.",
        testTag = "teacher_tab_work"
    ),
    GRADES(
        label = "Grades",
        icon = Icons.Outlined.Grade,
        comingSoonDetail = "Grade recording and section performance summaries will live here.",
        testTag = "teacher_tab_grades"
    ),
    MORE(
        label = "More",
        icon = Icons.Outlined.MoreHoriz,
        comingSoonDetail = "Teacher workspace preferences and additional tools will live here.",
        testTag = "teacher_tab_more"
    )
}

@Composable
fun TeacherPlaceholderShell(
    profile: UserProfile,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    val density = LocalDensity.current
    var selectedTab by rememberSaveable { mutableStateOf(TeacherTab.CLASSES) }
    var topBarHeightDp by remember { mutableStateOf(96.dp) }
    var bottomBarHeightDp by remember { mutableStateOf(96.dp) }

    val screenPadding = PaddingValues(
        start = 16.dp,
        end = 16.dp,
        top = topBarHeightDp + 16.dp,
        bottom = bottomBarHeightDp + 20.dp
    )

    GlassOverlayHost(modifier = modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = theme.hazeState)
            ) {
                GlassBackdrop()

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp)
                        .align(Alignment.TopCenter),
                    contentPadding = screenPadding,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item(key = "teacher_coming_soon_${selectedTab.name}") {
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("teacher_coming_soon_card")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .glassDisc(
                                            dark = theme.dark,
                                            accentTint = theme.accentColor
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = selectedTab.icon,
                                        contentDescription = null,
                                        tint = theme.accentColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Text(
                                    text = "Coming soon",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = theme.textPrimary
                                )
                                Text(
                                    text = selectedTab.comingSoonDetail,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = theme.textSecondary
                                )
                            }
                        }
                    }

                    if (selectedTab == TeacherTab.MORE) {
                        item(key = "teacher_account_card") {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .glassDisc(dark = theme.dark),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Person,
                                                contentDescription = null,
                                                tint = theme.accentColor,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = profile.displayName?.takeIf { it.isNotBlank() }
                                                    ?: profile.email?.takeIf { it.isNotBlank() }
                                                    ?: "Signed-in teacher",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = theme.textPrimary
                                            )
                                            if (!profile.email.isNullOrBlank()) {
                                                Text(
                                                    text = profile.email,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = theme.textSecondary
                                                )
                                            }
                                            Text(
                                                text = profile.school.ifBlank { "School not set yet" },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = theme.textSecondary
                                            )
                                        }
                                        GlassChip(
                                            label = "Teacher",
                                            selected = true,
                                            onClick = {}
                                        )
                                    }

                                    GlassButton(
                                        onClick = onSignOut,
                                        style = GlassButtonStyle.Secondary,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("teacher_sign_out_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.Logout,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text("Sign out")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            GlassTopBar(
                title = selectedTab.label,
                subtitle = profile.school.takeIf { it.isNotBlank() } ?: "Teacher workspace",
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .onSizeChanged { size ->
                        topBarHeightDp = with(density) { size.height.toDp() }
                    }
            )

            TeacherBottomNavBar(
                tabs = TeacherTab.entries,
                selectedTab = selectedTab,
                onTabSelected = { selectedTab = it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 600.dp)
                    .onSizeChanged { size ->
                        bottomBarHeightDp = with(density) { size.height.toDp() }
                    }
            )
        }
    }
}

@Composable
private fun TeacherBottomNavBar(
    tabs: List<TeacherTab>,
    selectedTab: TeacherTab,
    onTabSelected: (TeacherTab) -> Unit,
    modifier: Modifier = Modifier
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
                label = "teacherNavActiveDiscOffset"
            )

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
                        label = "teacherNavTint_${tab.name}"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag(tab.testTag)
                            .semantics {
                                contentDescription = "${tab.label} tab"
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
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = null,
                            tint = if (isPressed) theme.accentColor else itemColor,
                            modifier = Modifier.size(20.dp)
                        )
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
