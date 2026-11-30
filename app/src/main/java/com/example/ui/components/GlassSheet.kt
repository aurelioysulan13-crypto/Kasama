package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GlassShapes
import com.example.ui.theme.LocalKasamaTheme
import com.example.ui.theme.glassBottom
import com.example.ui.theme.glassRim
import com.example.ui.theme.glassTop
import java.util.UUID

@Composable
fun GlassSheet(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val controller = LocalGlassOverlayController.current
    val sheetId = remember { UUID.randomUUID().toString() }

    if (controller != null) {
        val entry = SheetOverlayEntry(
            id = sheetId,
            visible = visible,
            onDismissRequest = onDismissRequest,
            title = title,
            content = content
        )
        SideEffect {
            controller.upsertSheet(entry)
        }
        DisposableEffect(sheetId) {
            onDispose {
                controller.removeSheet(sheetId)
            }
        }
    } else if (visible) {
        GlassSheetSurface(
            title = title,
            onDismissRequest = onDismissRequest,
            content = content
        )
    }
}

@Composable
internal fun GlassSheetSurface(
    title: String?,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val theme = LocalKasamaTheme.current
    val shape = GlassShapes.SheetTop
    val baseFill = if (theme.dark) Color(0xCC242426) else Color(0xEBEFF0F3)

    Column(
        modifier = modifier
            .statusBarsPadding()
            .padding(top = 12.dp)
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .background(baseFill, shape)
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
            .clip(shape)
            .imePadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        // Drag handle pill
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .width(40.dp)
                .height(4.dp)
                .clip(GlassShapes.Pill)
                .background(theme.textSecondary.copy(alpha = 0.35f))
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (!title.isNullOrBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = theme.textPrimary
                )
                GlassIconButton(
                    onClick = onDismissRequest,
                    contentDescription = "Close sheet"
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        content()
        Spacer(modifier = Modifier.height(8.dp))
    }
}
