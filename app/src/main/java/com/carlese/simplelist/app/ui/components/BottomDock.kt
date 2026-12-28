package com.carlese.simplelist.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carlese.simplelist.app.R
import com.carlese.simplelist.app.ui.theme.LocalDispensaAccent

/**
 * Floating bottom navigation dock (icon beside label, neutral theme colours)
 * with the single black "+" button on the same row, pushed to the right.
 */
@Composable
fun BottomDock(
    selected: AppSection,
    onSelect: (AppSection) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        if (maxWidth >= 384.dp) {
            DockPill(
                selected = selected,
                onSelect = onSelect,
                modifier = Modifier.align(Alignment.Center)
            )
            AddButton(
                onAdd = onAdd,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = 11.dp)
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                DockPill(selected = selected, onSelect = onSelect)
                Spacer(modifier = Modifier.width(10.dp))
                AddButton(onAdd = onAdd)
            }
        }
    }
}

@Composable
private fun DockPill(
    selected: AppSection,
    onSelect: (AppSection) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalDispensaAccent.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 5.dp,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppSection.entries.forEach { section ->
                val active = section == selected
                Surface(
                    onClick = { onSelect(section) },
                    shape = RoundedCornerShape(21.dp),
                    color = if (active) accent.copy(alpha = 0.14f) else Color.Transparent,
                    contentColor = if (active) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("bottom_tab_${section.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (active) section.selectedIcon else section.unselectedIcon,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(section.labelRes),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.5.sp,
                                letterSpacing = 0.sp
                            ),
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddButton(
    onAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onAdd,
        modifier = modifier
            .size(56.dp)
            .testTag("main_add_fab"),
        shape = CircleShape,
        color = Color(0xFF0F172A),
        contentColor = Color.White,
        shadowElevation = 6.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.action_add),
                modifier = Modifier.size(28.dp)
            )
        }
    }
}
