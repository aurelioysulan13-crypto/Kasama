package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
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
fun GlassDialog(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val controller = LocalGlassOverlayController.current
    val dialogId = remember { UUID.randomUUID().toString() }

    if (controller != null) {
        val entry = DialogOverlayEntry(
            id = dialogId,
            visible = visible,
            onDismissRequest = onDismissRequest,
            title = title,
            content = content
        )
        SideEffect {
            controller.upsertDialog(entry)
        }
        DisposableEffect(dialogId) {
            onDispose {
                controller.removeDialog(dialogId)
            }
        }
    } else if (visible) {
        GlassDialogSurface(
            title = title,
            content = content
        )
    }
}

@Composable
internal fun GlassDialogSurface(
    title: String?,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val theme = LocalKasamaTheme.current
    val shape = GlassShapes.Card
    val baseFill = if (theme.dark) Color(0xD9242426) else Color(0xF0EFF0F3)

    Column(
        modifier = modifier
            .padding(horizontal = 24.dp)
            .fillMaxWidth()
            .widthIn(max = 460.dp)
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
            .padding(24.dp)
    ) {
        if (!title.isNullOrBlank()) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = theme.textPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
        content()
    }
}
