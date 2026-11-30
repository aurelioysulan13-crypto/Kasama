package com.example.ui.components

import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GlassShapes
import com.example.ui.theme.LocalKasamaTheme
import com.example.ui.theme.glassPress
import com.example.ui.theme.glassTile
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs

@Composable
fun GlassDatePickerSheet(
    visible: Boolean,
    title: String,
    initialDate: LocalDate,
    onDismissRequest: () -> Unit,
    onConfirm: (LocalDate) -> Unit
) {
    val theme = LocalKasamaTheme.current
    val currentYear = LocalDate.now().year
    val years = remember(currentYear) { ((currentYear - 1)..(currentYear + 5)).toList() }
    val months = remember { Month.entries }

    val initYearIndex = years.indexOf(initialDate.year).coerceAtLeast(0)
    val initMonthIndex = (initialDate.monthValue - 1).coerceIn(0, 11)
    val initDayIndex = (initialDate.dayOfMonth - 1).coerceIn(0, initialDate.lengthOfMonth() - 1)

    val monthListState = rememberLazyListState(initialFirstVisibleItemIndex = initMonthIndex)
    val dayListState = rememberLazyListState(initialFirstVisibleItemIndex = initDayIndex)
    val yearListState = rememberLazyListState(initialFirstVisibleItemIndex = initYearIndex)

    LaunchedEffect(visible, initialDate) {
        if (visible) {
            monthListState.scrollToItem(initMonthIndex)
            dayListState.scrollToItem(initDayIndex)
            yearListState.scrollToItem(initYearIndex)
        }
    }

    val selectedMonthIndex by remember {
        derivedStateOf { centerVisibleIndex(monthListState, initMonthIndex) }
    }
    val selectedYearIndex by remember {
        derivedStateOf { centerVisibleIndex(yearListState, initYearIndex) }
    }

    val selectedYear = years[selectedYearIndex.coerceIn(0, years.lastIndex)]
    val selectedMonth = months[selectedMonthIndex.coerceIn(0, months.lastIndex)]
    val maxDaysInMonth = YearMonth.of(selectedYear, selectedMonth).lengthOfMonth()
    val days = remember(maxDaysInMonth) { (1..maxDaysInMonth).toList() }

    val selectedDayIndex by remember {
        derivedStateOf { centerVisibleIndex(dayListState, initDayIndex).coerceIn(0, days.lastIndex) }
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
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Month wheel
            DateWheelContainer(
                items = months.map { it.getDisplayName(TextStyle.SHORT, Locale.getDefault()) },
                listState = monthListState,
                selectedIndex = selectedMonthIndex,
                modifier = Modifier
                    .weight(1.2f)
                    .testTag("date_picker_month_wheel")
            )

            // Day wheel
            DateWheelContainer(
                items = days.map { it.toString() },
                listState = dayListState,
                selectedIndex = selectedDayIndex,
                modifier = Modifier
                    .weight(0.9f)
                    .testTag("date_picker_day_wheel")
            )

            // Year wheel
            DateWheelContainer(
                items = years.map { it.toString() },
                listState = yearListState,
                selectedIndex = selectedYearIndex,
                modifier = Modifier
                    .weight(1f)
                    .testTag("date_picker_year_wheel")
            )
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
                    val day = days[selectedDayIndex.coerceIn(0, days.lastIndex)]
                    onConfirm(LocalDate.of(selectedYear, selectedMonth, day))
                },
                style = GlassButtonStyle.Primary,
                modifier = Modifier
                    .weight(1f)
                    .testTag("date_picker_confirm")
            ) {
                Text("Set date")
            }
        }
    }
}

private fun centerVisibleIndex(listState: LazyListState, fallback: Int): Int {
    val layoutInfo = listState.layoutInfo
    val center = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
    return layoutInfo.visibleItemsInfo.minByOrNull { item ->
        abs((item.offset + item.size / 2) - center)
    }?.index ?: fallback
}

@Composable
private fun DateWheelContainer(
    items: List<String>,
    listState: LazyListState,
    selectedIndex: Int,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    val scope = rememberCoroutineScope()
    val snapBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    Box(
        modifier = modifier.height(220.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.TileSmall)
        )
        LazyColumn(
            state = listState,
            flingBehavior = snapBehavior,
            contentPadding = PaddingValues(vertical = 88.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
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
                        fontSize = if (isSelected) 20.sp else 15.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) theme.textPrimary else theme.textSecondary.copy(alpha = 0.55f)
                    )
                }
            }
        }
    }
}
