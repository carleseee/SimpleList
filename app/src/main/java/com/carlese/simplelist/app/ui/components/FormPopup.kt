package com.carlese.simplelist.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/**
 * Shared creation/edit sheet. The old centered dialog is now a true
 * ModalBottomSheet, so every "add" flow enters from the bottom of the screen.
 * With [instant] the sheet starts already expanded so there is no slide-in
 * animation and the keyboard can appear immediately without lag.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormPopup(
    onDismissRequest: () -> Unit,
    heightFraction: Float? = null,
    instant: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val sheetState = if (instant) {
        val density = LocalDensity.current
        remember {
            SheetState(
                skipPartiallyExpanded = true,
                positionalThreshold = { with(density) { 56.dp.toPx() } },
                velocityThreshold = { with(density) { 125.dp.toPx() } },
                initialValue = SheetValue.Expanded
            )
        }
    } else {
        rememberModalBottomSheetState(skipPartiallyExpanded = true)
    }
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (heightFraction != null) {
                        Modifier.fillMaxHeight(heightFraction)
                    } else {
                        Modifier
                    }
                )
                .imePadding()
        ) {
            content()
        }
    }
}
