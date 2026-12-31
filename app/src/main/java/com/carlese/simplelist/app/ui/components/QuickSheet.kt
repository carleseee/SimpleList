package com.carlese.simplelist.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

internal data class QuickSheetEntry(
    val id: Any,
    val heightFraction: Float?,
    val onDismissRequest: () -> Unit,
    val content: @Composable ColumnScope.() -> Unit
)

/** Hosts an instant, in-window bottom sheet above the whole app shell. */
class QuickSheetHostState {
    internal var entry by mutableStateOf<QuickSheetEntry?>(null)
        private set

    internal fun show(entry: QuickSheetEntry) {
        this.entry = entry
    }

    internal fun dismiss(id: Any) {
        if (entry?.id == id) entry = null
    }
}

val LocalQuickSheetHost = staticCompositionLocalOf<QuickSheetHostState?> { null }

/**
 * Lightweight bottom sheet rendered inside the activity window (no extra dialog window,
 * no slide animation): tapping the FAB opens the form and the keyboard smoothly.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun QuickSheetHost(state: QuickSheetHostState) {
    val entry = state.entry ?: return
    val content = entry.content
    BackHandler(onBack = entry.onDismissRequest)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(Color.Black.copy(alpha = 0.32f))
                .pointerInput(entry.id) {
                    detectTapGestures(onTap = { entry.onDismissRequest() })
                }
        )
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (entry.heightFraction != null) {
                            Modifier.fillMaxHeight(entry.heightFraction)
                        } else {
                            Modifier
                        }
                    )
                    .navigationBarsPadding()
            ) {
                BottomSheetDefaults.DragHandle()
                content()
            }
        }
    }
}

/** Registers [content] in the root [QuickSheetHost] while this composable stays in composition. */
@Composable
fun QuickSheet(
    onDismissRequest: () -> Unit,
    heightFraction: Float? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val host = LocalQuickSheetHost.current ?: return
    val id = remember { Any() }
    val currentOnDismiss by rememberUpdatedState(onDismissRequest)
    val currentContent by rememberUpdatedState(content)
    DisposableEffect(host, id) {
        host.show(
            QuickSheetEntry(
                id = id,
                heightFraction = heightFraction,
                onDismissRequest = { currentOnDismiss() },
                content = { currentContent() }
            )
        )
        onDispose { host.dismiss(id) }
    }
}
