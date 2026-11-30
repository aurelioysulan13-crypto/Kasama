package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.example.ui.theme.KasamaColors
import com.example.ui.theme.KasamaMotion
import com.example.ui.theme.LocalKasamaTheme

@Immutable
internal data class SheetOverlayEntry(
    val id: String,
    val visible: Boolean,
    val onDismissRequest: () -> Unit,
    val title: String?,
    val content: @Composable ColumnScope.() -> Unit
)

@Immutable
internal data class DialogOverlayEntry(
    val id: String,
    val visible: Boolean,
    val onDismissRequest: () -> Unit,
    val title: String?,
    val content: @Composable ColumnScope.() -> Unit
)

@Stable
class GlassOverlayController {
    internal val sheets = mutableStateListOf<SheetOverlayEntry>()
    internal val dialogs = mutableStateListOf<DialogOverlayEntry>()

    internal fun upsertSheet(entry: SheetOverlayEntry) {
        val index = sheets.indexOfFirst { it.id == entry.id }
        if (index >= 0) {
            sheets[index] = entry
        } else {
            sheets.add(entry)
        }
    }

    internal fun removeSheet(id: String) {
        sheets.removeAll { it.id == id }
    }

    internal fun upsertDialog(entry: DialogOverlayEntry) {
        val index = dialogs.indexOfFirst { it.id == entry.id }
        if (index >= 0) {
            dialogs[index] = entry
        } else {
            dialogs.add(entry)
        }
    }

    internal fun removeDialog(id: String) {
        dialogs.removeAll { it.id == id }
    }
}

val LocalGlassOverlayController = staticCompositionLocalOf<GlassOverlayController?> { null }

@Composable
fun GlassOverlayHost(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val controller = remember { GlassOverlayController() }
    val theme = LocalKasamaTheme.current

    val anySheetOpen = controller.sheets.any { it.visible }
    val anyDialogOpen = controller.dialogs.any { it.visible }

    val underlayScale by animateFloatAsState(
        targetValue = if (anySheetOpen) 0.95f else 1f,
        animationSpec = if (anySheetOpen) KasamaMotion.openTween() else KasamaMotion.closeTween(),
        label = "sheetUnderlayScale"
    )

    val underlayBlur by animateDpAsState(
        targetValue = if (anySheetOpen) KasamaColors.SheetUnderlyingBlurRadius else 0.dp,
        animationSpec = if (anySheetOpen) KasamaMotion.openTween() else KasamaMotion.closeTween(),
        label = "sheetUnderlayBlur"
    )

    androidx.compose.runtime.CompositionLocalProvider(
        LocalGlassOverlayController provides controller
    ) {
        Box(modifier = modifier.fillMaxSize()) {
            // Underlying app shell zooms out 5% and blurs up to 12dp while a sheet is open
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = underlayScale
                        scaleY = underlayScale
                    }
                    .then(
                        if (underlayBlur > 0.5.dp) Modifier.blur(underlayBlur) else Modifier
                    ),
                content = content
            )

            // Scrim when any sheet or dialog is open
            AnimatedVisibility(
                visible = anySheetOpen || anyDialogOpen,
                enter = fadeIn(animationSpec = KasamaMotion.openTween()),
                exit = fadeOut(animationSpec = KasamaMotion.closeTween())
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(theme.scrimColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                controller.dialogs.lastOrNull { it.visible }?.onDismissRequest?.invoke()
                                    ?: controller.sheets.lastOrNull { it.visible }?.onDismissRequest?.invoke()
                            }
                        )
                )
            }

            // Sheets rising from bottom edge on OpenEase and sinking on CloseEase
            controller.sheets.forEach { sheet ->
                BackHandler(enabled = sheet.visible) {
                    sheet.onDismissRequest()
                }
                AnimatedVisibility(
                    visible = sheet.visible,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    enter = slideInVertically(
                        animationSpec = KasamaMotion.openTween(),
                        initialOffsetY = { fullHeight -> fullHeight }
                    ) + fadeIn(animationSpec = KasamaMotion.openTween()),
                    exit = slideOutVertically(
                        animationSpec = KasamaMotion.closeTween(),
                        targetOffsetY = { fullHeight -> fullHeight }
                    ) + fadeOut(animationSpec = KasamaMotion.closeTween())
                ) {
                    GlassSheetSurface(
                        title = sheet.title,
                        onDismissRequest = sheet.onDismissRequest,
                        content = sheet.content
                    )
                }
            }

            // Dialogs rising from bottom edge on OpenEase and sinking on CloseEase
            controller.dialogs.forEach { dialog ->
                BackHandler(enabled = dialog.visible) {
                    dialog.onDismissRequest()
                }
                AnimatedVisibility(
                    visible = dialog.visible,
                    modifier = Modifier.align(Alignment.Center),
                    enter = slideInVertically(
                        animationSpec = KasamaMotion.openTween(),
                        initialOffsetY = { fullHeight -> fullHeight / 2 }
                    ) + fadeIn(animationSpec = KasamaMotion.openTween()),
                    exit = slideOutVertically(
                        animationSpec = KasamaMotion.closeTween(),
                        targetOffsetY = { fullHeight -> fullHeight / 2 }
                    ) + fadeOut(animationSpec = KasamaMotion.closeTween())
                ) {
                    GlassDialogSurface(
                        title = dialog.title,
                        content = dialog.content
                    )
                }
            }
        }
    }
}
