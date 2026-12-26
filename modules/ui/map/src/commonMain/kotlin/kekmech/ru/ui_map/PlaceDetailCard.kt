package kekmech.ru.ui_map

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_map_shared.Location
import kekmech.ru.feature_map_shared.MapMarker
import kekmech.ru.feature_map_shared.MarkerType
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.map_detail_close_cd
import kekmech.ru.res_strings_cmp.map_detail_free_rooms
import kekmech.ru.res_strings_cmp.map_detail_open_navigator
import kekmech.ru.res_strings_cmp.map_detail_type_building
import kekmech.ru.res_strings_cmp.map_detail_type_food
import kekmech.ru.res_strings_cmp.map_detail_type_hostel
import kekmech.ru.res_strings_cmp.map_detail_type_other
import kekmech.ru.res_strings_cmp.map_detail_type_structure
import org.jetbrains.compose.resources.stringResource

private val CardCornerRadius = 16.dp
private val CardBorderWidth = 1.dp
private val CardShadowElevation = 4.dp
private val TagCornerRadius = 6.dp
private val TypeDotSize = 8.dp
private val CloseButtonSize = 48.dp
private val CloseIconSize = 20.dp
private val ActionButtonMinHeight = 48.dp
private val ActionButtonCornerRadius = 12.dp
private val ContentSpacing = 4.dp
private val HeaderTopPadding = 8.dp
private val SectionSpacing = 12.dp
private val ActionSpacing = 8.dp

private const val CLOSE_ICON_VIEWPORT = 24f
private const val CLOSE_ICON_STROKE_WIDTH = 1.9f
private const val MIN_LATITUDE = -90.0
private const val MAX_LATITUDE = 90.0
private const val MIN_LONGITUDE = -180.0
private const val MAX_LONGITUDE = 180.0
private const val YANDEX_MAPS_ZOOM = 17

private val CardShape = RoundedCornerShape(CardCornerRadius)
private val TagShape = RoundedCornerShape(TagCornerRadius)
private val ActionButtonShape = RoundedCornerShape(ActionButtonCornerRadius)

/**
 * Detail card for a selected campus map [marker].
 *
 * Displays marker category, optional tag, place name, optional address, a close action,
 * an optional free-rooms action when [marker] has a building identifier, and an external
 * navigator link pointing to Yandex Maps.
 */
@Composable
public fun PlaceDetailCard(
    marker: MapMarker,
    onClose: () -> Unit,
    onOpenFreeRooms: ((buildingOid: Long) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val uriHandler = LocalUriHandler.current
    val tag = marker.tag?.trim()?.takeIf { it.isNotEmpty() }
    val address = marker.address.trim().takeIf { it.isNotEmpty() }
    val buildingOid = marker.buildingOid
    val navigatorUri = remember(marker.location) { buildYandexMapsUri(marker.location) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CardShape,
        color = colorScheme.surface,
        contentColor = colorScheme.onSurface,
        border = BorderStroke(CardBorderWidth, colorScheme.outlineVariant),
        shadowElevation = CardShadowElevation,
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = HeaderTopPadding, end = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(SectionSpacing),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = HeaderTopPadding),
                    verticalArrangement = Arrangement.spacedBy(ContentSpacing),
                ) {
                    MarkerCategoryRow(
                        type = marker.type,
                        tag = tag,
                    )
                    Text(
                        text = marker.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (address != null) {
                        Text(
                            text = address,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                val closeCd = stringResource(Res.string.map_detail_close_cd)
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(CloseButtonSize)
                        .semantics { contentDescription = closeCd },
                ) {
                    Icon(
                        imageVector = CloseIcon,
                        contentDescription = null,
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(CloseIconSize),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(ActionSpacing),
            ) {
                if (buildingOid != null && onOpenFreeRooms != null) {
                    Button(
                        onClick = { onOpenFreeRooms(buildingOid) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = ActionButtonMinHeight),
                        shape = ActionButtonShape,
                    ) {
                        Text(
                            text = stringResource(Res.string.map_detail_free_rooms),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        navigatorUri?.let { uri ->
                            runCatching { uriHandler.openUri(uri) }
                        }
                    },
                    enabled = navigatorUri != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = ActionButtonMinHeight),
                    shape = ActionButtonShape,
                    border = BorderStroke(CardBorderWidth, colorScheme.outlineVariant),
                ) {
                    Text(
                        text = stringResource(Res.string.map_detail_open_navigator),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun MarkerCategoryRow(
    type: MarkerType,
    tag: String?,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(TypeDotSize)
                .background(type.pinColor(), CircleShape),
        )
        Text(
            text = type.detailLabel(),
            style = MaterialTheme.typography.labelMedium,
            color = colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (tag != null) {
            Surface(
                shape = TagShape,
                color = colorScheme.secondaryContainer,
                contentColor = colorScheme.onSecondaryContainer,
                tonalElevation = 0.dp,
            ) {
                Text(
                    text = tag,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun MarkerType.detailLabel(): String = when (this) {
    MarkerType.BUILDING -> stringResource(Res.string.map_detail_type_building)
    MarkerType.FOOD -> stringResource(Res.string.map_detail_type_food)
    MarkerType.HOSTEL -> stringResource(Res.string.map_detail_type_hostel)
    MarkerType.STRUCTURE -> stringResource(Res.string.map_detail_type_structure)
    MarkerType.OTHER, MarkerType.UNDEFINED -> stringResource(Res.string.map_detail_type_other)
}

private fun buildYandexMapsUri(location: Location): String? {
    val lat = location.lat
    val lng = location.lng
    if (!lat.isFinite() || !lng.isFinite()) return null
    if (lat !in MIN_LATITUDE..MAX_LATITUDE || lng !in MIN_LONGITUDE..MAX_LONGITUDE) return null
    return "https://yandex.ru/maps/?pt=$lng,$lat&z=$YANDEX_MAPS_ZOOM&l=map"
}

private val CloseIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "PlaceDetailCard.Close",
        defaultWidth = CLOSE_ICON_VIEWPORT.dp,
        defaultHeight = CLOSE_ICON_VIEWPORT.dp,
        viewportWidth = CLOSE_ICON_VIEWPORT,
        viewportHeight = CLOSE_ICON_VIEWPORT,
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = CLOSE_ICON_STROKE_WIDTH,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(6f, 6f)
            lineTo(18f, 18f)
            moveTo(18f, 6f)
            lineTo(6f, 18f)
        }
    }.build()
}
