package com.example.ui.components

import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GlassShapes
import com.example.ui.theme.LocalKasamaTheme
import com.example.ui.theme.accentGlassTile
import com.example.ui.theme.glassPress
import com.example.ui.theme.glassTile
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun GlassTimePickerSheet(
    visible: Boolean,
    title: String,
    initialMinutes: Int,
    onDismissRequest: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val theme = LocalKasamaTheme.current
    val hours = remember { (1..12).toList() }
    val minutes = remember { (0..59).toList() }

    val clampedInit = initialMinutes.coerceIn(0, 1439)
    val initHour24 = clampedInit / 60
    val initMinute = clampedInit % 60
    val initIsPm = initHour24 >= 12
    val initHour12Index = (when (val h = initHour24 % 12) {
        0 -> 12
        else -> h
    }) - 1

    var isPm by remember(visible, initialMinutes) { mutableStateOf(initIsPm) }
    val hourListState = rememberLazyListState(initialFirstVisibleItemIndex = initHour12Index)
    val minuteListState = rememberLazyListState(initialFirstVisibleItemIndex = initMinute)

    LaunchedEffect(visible, initialMinutes) {
        if (visible) {
            isPm = initIsPm
            hourListState.scrollToItem(initHour12Index)
            minuteListState.scrollToItem(initMinute)
        }
    }

    val selectedHourIndex by remember {
        derivedStateOf {
            val layoutInfo = hourListState.layoutInfo
            val center = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
            layoutInfo.visibleItemsInfo.minByOrNull { item ->
                abs((item.offset + item.size / 2) - center)
            }?.index ?: initHour12Index
        }
    }

    val selectedMinuteIndex by remember {
        derivedStateOf {
            val layoutInfo = minuteListState.layoutInfo
            val center = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
            layoutInfo.visibleItemsInfo.minByOrNull { item ->
                abs((item.offset + item.size / 2) - center)
            }?.index ?: initMinute
        }
    }

    GlassSheet(
        visible = visible,
        onDismissRequest = onDismissRequest,
        title = title
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Hour wheel
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(220.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.TileSmall)
                )
                WheelColumn(
                    items = hours.map { it.toString() },
                    listState = hourListState,
                    selectedIndex = selectedHourIndex,
                    modifier = Modifier.testTag("time_picker_hour_wheel")
                )
            }

            Text(
                text = ":",
                style = MaterialTheme.typography.headlineLarge,
                color = theme.textPrimary
            )

            // Minute wheel
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(220.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.TileSmall)
                )
                WheelColumn(
                    items = minutes.map { it.toString().padStart(2, '0') },
                    listState = minuteListState,
                    selectedIndex = selectedMinuteIndex,
                    modifier = Modifier.testTag("time_picker_minute_wheel")
                )
            }

            // AM / PM vertical glass toggle
            Column(
                modifier = Modifier.width(72.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AmPmPill(
                    label = "AM",
                    selected = !isPm,
                    onClick = { isPm = false },
                    modifier = Modifier.testTag("time_picker_am")
                )
                AmPmPill(
                    label = "PM",
                    selected = isPm,
                    onClick = { isPm = true },
                    modifier = Modifier.testTag("time_picker_pm")
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassButton(
                onClick = onDismissRequest,
                style = GlassButtonStyle.Secondary,
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancel")
            }
            GlassButton(
                onClick = {
                    val hour12 = hours[selectedHourIndex.coerceIn(0, hours.lastIndex)]
                    val minute = minutes[selectedMinuteIndex.coerceIn(0, minutes.lastIndex)]
                    val hour24 = when {
                        !isPm && hour12 == 12 -> 0
                        isPm && hour12 == 12 -> 12
                        isPm -> hour12 + 12
                        else -> hour12
                    }
                    onConfirm(hour24 * 60 + minute)
                },
                style = GlassButtonStyle.Primary,
                modifier = Modifier
                    .weight(1f)
                    .testTag("time_picker_confirm")
            ) {
                Text("Set time")
            }
        }
    }
}

@Composable
private fun WheelColumn(
    items: List<String>,
    listState: androidx.compose.foundation.lazy.LazyListState,
    selectedIndex: Int,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    val scope = rememberCoroutineScope()
    val snapBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    LazyColumn(
        state = listState,
        flingBehavior = snapBehavior,
        contentPadding = PaddingValues(vertical = 88.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth()
    ) {
        items(count = items.size, key = { it }) { index ->
            val isSelected = index == selectedIndex
            val interactionSource = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .minimumInteractiveComponentSize()
                    .glassPress(
                        interactionSource = interactionSource,
                        shape = GlassShapes.TileSmall,
                        accentColor = theme.accentColor,
                        onClick = {
                            scope.launch {
                                listState.animateScrollToItem(index)
                            }
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = items[index],
                    fontSize = if (isSelected) 22.sp else 16.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isSelected) theme.textPrimary else theme.textSecondary.copy(alpha = 0.55f)
                )
            }
        }
    }
}

@Composable
private fun AmPmPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val shape = GlassShapes.Pill

    val tileModifier = if (selected) {
        Modifier.accentGlassTile(theme.dark, theme.accentColor, isPressed, shape)
    } else {
        Modifier.glassTile(theme.dark, isPressed, shape)
    }

    val textColor = when {
        selected && !theme.dark -> theme.accentColor
        selected && theme.dark -> Color.White
        else -> theme.textSecondary
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .minimumInteractiveComponentSize()
            .glassPress(
                interactionSource = interactionSource,
                shape = shape,
                accentColor = theme.accentColor,
                role = Role.RadioButton,
                onClick = onClick
            )
            .then(tileModifier),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = textColor
        )
    }
}
