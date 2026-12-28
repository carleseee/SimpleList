package com.carlese.simplelist.app.ui.components

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.ui.graphics.vector.ImageVector
import com.carlese.simplelist.app.R

enum class AppSection(
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    LISTS(R.string.nav_lists, Icons.Rounded.Checklist, Icons.AutoMirrored.Rounded.FormatListBulleted),
    TODOS(R.string.nav_todos, Icons.Rounded.CheckCircle, Icons.Rounded.TaskAlt),
    NOTES(R.string.nav_notes, Icons.AutoMirrored.Rounded.StickyNote2, Icons.Rounded.Description)
}
