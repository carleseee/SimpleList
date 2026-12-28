package com.carlese.simplelist.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.carlese.simplelist.app.data.model.SharedMember

/** Circular member avatar: Google profile photo when available, initials otherwise. */
@Composable
fun MemberAvatar(
    member: SharedMember,
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        if (!member.photoUrl.isNullOrBlank()) {
            AsyncImage(
                model = member.photoUrl,
                contentDescription = member.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = member.displayName.trim().firstOrNull()?.uppercase() ?: "?",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

/** Overlapping row of member profile avatars, with no text, for shared items. */
@Composable
fun MemberAvatarStack(
    members: List<SharedMember>,
    modifier: Modifier = Modifier,
    avatarSize: Dp = 24.dp
) {
    if (members.isEmpty()) return
    val stepDp = avatarSize * 0.72f
    Layout(
        content = {
            members.forEach { member ->
                MemberAvatar(
                    member = member,
                    size = avatarSize,
                    modifier = Modifier.border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                )
            }
        },
        modifier = modifier
    ) { measurables, constraints ->
        val placeables = measurables.map {
            it.measure(constraints.copy(minWidth = 0, minHeight = 0))
        }
        val step = stepDp.roundToPx()
        val width = if (placeables.isEmpty()) 0
        else placeables.first().width + step * (placeables.size - 1)
        val height = placeables.maxOfOrNull { it.height } ?: 0
        layout(width, height) {
            placeables.forEachIndexed { index, placeable ->
                placeable.placeRelative(x = index * step, y = 0)
            }
        }
    }
}
