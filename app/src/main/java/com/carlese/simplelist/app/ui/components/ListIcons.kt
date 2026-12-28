package com.carlese.simplelist.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BeachAccess
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OutdoorGrill
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.SoupKitchen
import androidx.compose.material.icons.rounded.SportsBasketball
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.carlese.simplelist.app.R
import com.carlese.simplelist.app.ui.theme.LocalDispensaAccent
import com.carlese.simplelist.app.ui.theme.LocalOnDispensaAccent

const val MAX_LIST_ICON_KEY_LENGTH = 24

fun sanitizeListIconKey(raw: String?): String = raw.orEmpty().trim().take(MAX_LIST_ICON_KEY_LENGTH)

data class ListIconOption(val key: String, val icon: ImageVector)

/** Material-style baby bottle icon (nipple, cap, bottle body with measurement marks). */
private val BabyBottleIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "BabyBottle",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        // Nipple
        path(fill = SolidColor(Color.Black)) {
            moveTo(10.3f, 2.4f)
            curveTo(10.3f, 1.6f, 10.9f, 1f, 11.7f, 1f)
            lineTo(12.3f, 1f)
            curveTo(13.1f, 1f, 13.7f, 1.6f, 13.7f, 2.4f)
            lineTo(13.7f, 4.1f)
            lineTo(10.3f, 4.1f)
            close()
        }
        // Bottle cap
        path(fill = SolidColor(Color.Black)) {
            moveTo(9.3f, 4.1f)
            lineTo(14.7f, 4.1f)
            curveTo(15.4f, 4.1f, 16f, 4.7f, 16f, 5.4f)
            lineTo(16f, 6.4f)
            curveTo(16f, 6.9f, 15.6f, 7.3f, 15.1f, 7.3f)
            lineTo(8.9f, 7.3f)
            curveTo(8.4f, 7.3f, 8f, 6.9f, 8f, 6.4f)
            lineTo(8f, 5.4f)
            curveTo(8f, 4.7f, 8.6f, 4.1f, 9.3f, 4.1f)
            close()
        }
        // Bottle body outline
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.6f,
            strokeLineCap = StrokeCap.Round
        ) {
            moveTo(10.2f, 8.2f)
            lineTo(13.8f, 8.2f)
            curveTo(15f, 8.2f, 16f, 9.2f, 16f, 10.4f)
            lineTo(16f, 20.2f)
            curveTo(16f, 21.75f, 14.75f, 23f, 13.2f, 23f)
            lineTo(10.8f, 23f)
            curveTo(9.25f, 23f, 8f, 21.75f, 8f, 20.2f)
            lineTo(8f, 10.4f)
            curveTo(8f, 9.2f, 9f, 8.2f, 10.2f, 8.2f)
            close()
        }
        // Measurement marks
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.3f,
            strokeLineCap = StrokeCap.Round
        ) {
            moveTo(10.4f, 11.6f)
            lineTo(13.2f, 11.6f)
            moveTo(10.4f, 14.5f)
            lineTo(12.4f, 14.5f)
            moveTo(10.4f, 17.4f)
            lineTo(13.2f, 17.4f)
        }
    }.build()
}

/** Curated set of stylized icons that can be assigned to lists and to-do lists. */
object ListIcons {
    val options: List<ListIconOption> = listOf(
        ListIconOption("cart", Icons.Rounded.ShoppingCart),
        ListIconOption("food", Icons.Rounded.Restaurant),
        ListIconOption("music", Icons.Rounded.MusicNote),
        ListIconOption("travel", Icons.Rounded.Flight),
        ListIconOption("luggage", Icons.Rounded.Luggage),
        ListIconOption("beach", Icons.Rounded.BeachAccess),
        ListIconOption("sport", Icons.Rounded.SportsSoccer),
        ListIconOption("fitness", Icons.Rounded.FitnessCenter),
        ListIconOption("basketball", Icons.Rounded.SportsBasketball),
        ListIconOption("work", Icons.Rounded.Work),
        ListIconOption("home", Icons.Rounded.Home),
        ListIconOption("school", Icons.Rounded.School),
        ListIconOption("book", Icons.Rounded.MenuBook),
        ListIconOption("movie", Icons.Rounded.Movie),
        ListIconOption("games", Icons.Rounded.SportsEsports),
        ListIconOption("pets", Icons.Rounded.Pets),
        ListIconOption("plants", Icons.Rounded.LocalFlorist),
        ListIconOption("gifts", Icons.Rounded.CardGiftcard),
        ListIconOption("health", Icons.Rounded.LocalHospital),
        ListIconOption("bills", Icons.Rounded.ReceiptLong),
        ListIconOption("party", Icons.Rounded.Celebration),
        ListIconOption("coffee", Icons.Rounded.LocalCafe),
        ListIconOption("cooking", Icons.Rounded.SoupKitchen),
        ListIconOption("car", Icons.Rounded.DirectionsCar),
        ListIconOption("bike", Icons.Rounded.DirectionsBike),
        ListIconOption("tech", Icons.Rounded.Devices),
        ListIconOption("cleaning", Icons.Rounded.CleaningServices),
        ListIconOption("kids", BabyBottleIcon),
        ListIconOption("favorites", Icons.Rounded.Favorite),
        ListIconOption("star", Icons.Rounded.Star),
        ListIconOption("camping", Icons.Rounded.Terrain),
        ListIconOption("grill", Icons.Rounded.OutdoorGrill),
        ListIconOption("savings", Icons.Rounded.Savings)
    )

    private val byKey: Map<String, ImageVector> by lazy { options.associate { it.key to it.icon } }

    fun iconFor(key: String?, fallback: ImageVector): ImageVector =
        key?.takeIf { it.isNotBlank() }?.let { byKey[it] } ?: fallback
}

@Composable
fun ListIconPicker(
    selectedKey: String,
    defaultIcon: ImageVector,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.icon_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ListIconChoice(
                key = "",
                icon = defaultIcon,
                selected = selectedKey.isBlank(),
                label = stringResource(R.string.icon_default),
                onSelect = onSelect
            )
            ListIcons.options.forEach { option ->
                ListIconChoice(
                    key = option.key,
                    icon = option.icon,
                    selected = selectedKey == option.key,
                    label = null,
                    onSelect = onSelect
                )
            }
        }
    }
}

@Composable
private fun ListIconChoice(
    key: String,
    icon: ImageVector,
    selected: Boolean,
    label: String?,
    onSelect: (String) -> Unit
) {
    Surface(
        onClick = { onSelect(key) },
        shape = RoundedCornerShape(12.dp),
        color = if (selected) LocalDispensaAccent.current else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            1.dp,
            if (selected) LocalDispensaAccent.current else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .size(46.dp)
            .testTag("list_icon_option_${key.ifBlank { "default" }}")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) LocalOnDispensaAccent.current else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
