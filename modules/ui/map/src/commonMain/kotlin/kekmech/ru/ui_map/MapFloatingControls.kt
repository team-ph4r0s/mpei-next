package kekmech.ru.ui_map

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.map_control_locate_me_cd
import kekmech.ru.res_strings_cmp.map_control_location_active_state
import kekmech.ru.res_strings_cmp.map_control_location_none_state
import kekmech.ru.res_strings_cmp.map_control_location_unavailable_cd
import kekmech.ru.res_strings_cmp.map_control_offline_cached_state
import kekmech.ru.res_strings_cmp.map_control_offline_download_cd
import kekmech.ru.res_strings_cmp.map_control_offline_not_cached_state
import kekmech.ru.res_strings_cmp.map_control_recenter_cd
import kekmech.ru.res_strings_cmp.map_control_switch_to_satellite_cd
import kekmech.ru.res_strings_cmp.map_control_switch_to_scheme_cd
import kekmech.ru.res_strings_cmp.map_control_zoom_in_cd
import kekmech.ru.res_strings_cmp.map_control_zoom_out_cd
import kekmech.ru.res_strings_cmp.map_layer_satellite
import kekmech.ru.res_strings_cmp.map_layer_scheme
import kekmech.ru.res_strings_cmp.map_offline_title
import org.jetbrains.compose.resources.stringResource

private val ControlSize = 44.dp
private val ControlCornerRadius = 12.dp
private val ControlSpacing = 8.dp
private val ControlBorderWidth = 1.dp
private val ControlShadowElevation = 2.dp
private val IconSize = 22.dp
private val OfflineBadgeSize = 8.dp
private val OfflineBadgeStroke = 1.5.dp
private val OfflineBadgeOffsetX = (-7).dp
private val OfflineBadgeOffsetY = 7.dp

private const val ICON_VIEWPORT = 24f
private const val ICON_STROKE_WIDTH = 1.85f
private const val ACTIVE_BORDER_ALPHA = 0.5f
private const val DISABLED_ICON_ALPHA = 0.42f
private const val DARK_LUMINANCE_THRESHOLD = 0.5f

private val OfflineCachedColorLight = Color(0xFF16A34A)
private val OfflineCachedColorDark = Color(0xFF22C55E)
private val ControlShape = RoundedCornerShape(ControlCornerRadius)

/**
 * Minimalist vertical floating controls overlay for the campus map.
 *
 * Groups zoom in/out inside a compact hairline-divided capsule followed by
 * recenter campus, layer toggle (scheme/satellite), offline map download
 * (with an availability badge when cached), and locate-me actions.
 */
@Composable
public fun MapFloatingControls(
    isSatellite: Boolean,
    isOfflineCached: Boolean,
    hasLocation: Boolean,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onRecenter: () -> Unit,
    onToggleLayer: () -> Unit,
    onOpenOffline: () -> Unit,
    onLocateMe: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.surface.luminance() < DARK_LUMINANCE_THRESHOLD
    val offlineBadgeColor = if (isDark) OfflineCachedColorDark else OfflineCachedColorLight

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(ControlSpacing),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ZoomCapsule(
            onZoomIn = onZoomIn,
            onZoomOut = onZoomOut,
        )

        MapControlButton(
            icon = RecenterIcon,
            description = stringResource(Res.string.map_control_recenter_cd),
            onClick = onRecenter,
        )

        MapControlButton(
            icon = LayersIcon,
            description = stringResource(
                if (isSatellite) {
                    Res.string.map_control_switch_to_scheme_cd
                } else {
                    Res.string.map_control_switch_to_satellite_cd
                },
            ),
            stateLabel = stringResource(
                if (isSatellite) {
                    Res.string.map_layer_satellite
                } else {
                    Res.string.map_layer_scheme
                },
            ),
            containerColor = if (isSatellite) colorScheme.primaryContainer else colorScheme.surface,
            contentColor = if (isSatellite) colorScheme.onPrimaryContainer else colorScheme.onSurface,
            borderColor = if (isSatellite) {
                colorScheme.primary.copy(alpha = ACTIVE_BORDER_ALPHA)
            } else {
                colorScheme.outlineVariant
            },
            onClick = onToggleLayer,
        )

        MapControlButton(
            icon = DownloadIcon,
            description = stringResource(
                if (isOfflineCached) {
                    Res.string.map_offline_title
                } else {
                    Res.string.map_control_offline_download_cd
                },
            ),
            stateLabel = stringResource(
                if (isOfflineCached) {
                    Res.string.map_control_offline_cached_state
                } else {
                    Res.string.map_control_offline_not_cached_state
                },
            ),
            onClick = onOpenOffline,
            badge = if (isOfflineCached) {
                {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = OfflineBadgeOffsetX, y = OfflineBadgeOffsetY)
                            .size(OfflineBadgeSize)
                            .background(offlineBadgeColor, CircleShape)
                            .border(OfflineBadgeStroke, colorScheme.surface, CircleShape),
                    )
                }
            } else {
                null
            },
        )

        MapControlButton(
            icon = LocateIcon,
            description = stringResource(
                if (hasLocation) {
                    Res.string.map_control_locate_me_cd
                } else {
                    Res.string.map_control_location_unavailable_cd
                },
            ),
            stateLabel = stringResource(
                if (hasLocation) {
                    Res.string.map_control_location_active_state
                } else {
                    Res.string.map_control_location_none_state
                },
            ),
            contentColor = if (hasLocation) {
                colorScheme.primary
            } else {
                colorScheme.onSurfaceVariant.copy(alpha = DISABLED_ICON_ALPHA)
            },
            borderColor = if (hasLocation) {
                colorScheme.primary.copy(alpha = ACTIVE_BORDER_ALPHA)
            } else {
                colorScheme.outlineVariant
            },
            onClick = onLocateMe,
        )
    }
}

@Composable
private fun ZoomCapsule(
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.width(ControlSize),
        shape = ControlShape,
        color = colorScheme.surface,
        contentColor = colorScheme.onSurface,
        border = BorderStroke(ControlBorderWidth, colorScheme.outlineVariant),
        shadowElevation = ControlShadowElevation,
        tonalElevation = 0.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            CapsuleIconSlot(
                icon = ZoomInIcon,
                description = stringResource(Res.string.map_control_zoom_in_cd),
                tint = colorScheme.onSurface,
                onClick = onZoomIn,
            )
            HorizontalDivider(
                thickness = ControlBorderWidth,
                color = colorScheme.outlineVariant,
            )
            CapsuleIconSlot(
                icon = ZoomOutIcon,
                description = stringResource(Res.string.map_control_zoom_out_cd),
                tint = colorScheme.onSurface,
                onClick = onZoomOut,
            )
        }
    }
}

@Composable
private fun CapsuleIconSlot(
    icon: ImageVector,
    description: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(ControlSize)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(IconSize),
        )
    }
}

@Composable
private fun MapControlButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    stateLabel: String? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    badge: (@Composable BoxScope.() -> Unit)? = null,
) {
    Surface(
        modifier = Modifier.size(ControlSize),
        shape = ControlShape,
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(ControlBorderWidth, borderColor),
        shadowElevation = ControlShadowElevation,
        tonalElevation = 0.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(role = Role.Button, onClick = onClick)
                .semantics {
                    contentDescription = description
                    if (stateLabel != null) {
                        stateDescription = stateLabel
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(IconSize),
            )
            badge?.invoke(this)
        }
    }
}

private val ZoomInIcon: ImageVector by lazy {
    mapControlIcon("ZoomIn") {
        strokePath {
            segment(6f, 12f, 18f, 12f)
            segment(12f, 6f, 12f, 18f)
        }
    }
}

private val ZoomOutIcon: ImageVector by lazy {
    mapControlIcon("ZoomOut") {
        strokePath {
            segment(6f, 12f, 18f, 12f)
        }
    }
}

private val RecenterIcon: ImageVector by lazy {
    mapControlIcon("Recenter") {
        strokePath {
            circle(12f, 12f, 6.2f)
            segment(12f, 2.5f, 12f, 5.8f)
            segment(12f, 18.2f, 12f, 21.5f)
            segment(2.5f, 12f, 5.8f, 12f)
            segment(18.2f, 12f, 21.5f, 12f)
        }
        path(fill = SolidColor(Color.Black), stroke = null) {
            circle(12f, 12f, 2.0f)
        }
    }
}

private val LayersIcon: ImageVector by lazy {
    mapControlIcon("Layers") {
        strokePath {
            moveTo(12f, 4f)
            lineTo(20f, 8.5f)
            lineTo(12f, 13f)
            lineTo(4f, 8.5f)
            close()
            moveTo(4f, 12.5f)
            lineTo(12f, 17f)
            lineTo(20f, 12.5f)
            moveTo(4f, 16.5f)
            lineTo(12f, 21f)
            lineTo(20f, 16.5f)
        }
    }
}

private val DownloadIcon: ImageVector by lazy {
    mapControlIcon("Download") {
        strokePath {
            segment(12f, 4f, 12f, 14.5f)
            moveTo(8f, 10.5f)
            lineTo(12f, 14.5f)
            lineTo(16f, 10.5f)
            moveTo(4.5f, 15.5f)
            lineTo(4.5f, 17.5f)
            arcTo(
                horizontalEllipseRadius = 2f,
                verticalEllipseRadius = 2f,
                theta = 0f,
                isMoreThanHalf = false,
                isPositiveArc = false,
                x1 = 6.5f,
                y1 = 19.5f,
            )
            lineTo(17.5f, 19.5f)
            arcTo(
                horizontalEllipseRadius = 2f,
                verticalEllipseRadius = 2f,
                theta = 0f,
                isMoreThanHalf = false,
                isPositiveArc = false,
                x1 = 19.5f,
                y1 = 17.5f,
            )
            lineTo(19.5f, 15.5f)
        }
    }
}

private val LocateIcon: ImageVector by lazy {
    mapControlIcon("Locate") {
        strokePath {
            moveTo(20f, 4f)
            lineTo(13.2f, 20f)
            lineTo(10.6f, 13.4f)
            lineTo(4f, 10.8f)
            close()
        }
    }
}

private fun mapControlIcon(
    name: String,
    block: ImageVector.Builder.() -> Unit,
): ImageVector = ImageVector.Builder(
    name = "MapFloatingControls.$name",
    defaultWidth = ICON_VIEWPORT.dp,
    defaultHeight = ICON_VIEWPORT.dp,
    viewportWidth = ICON_VIEWPORT,
    viewportHeight = ICON_VIEWPORT,
).apply(block).build()

private fun ImageVector.Builder.strokePath(
    pathBuilder: PathBuilder.() -> Unit,
) {
    path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = ICON_STROKE_WIDTH,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathBuilder = pathBuilder,
    )
}

private fun PathBuilder.segment(x1: Float, y1: Float, x2: Float, y2: Float) {
    moveTo(x1, y1)
    lineTo(x2, y2)
}

private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
    moveTo(cx - r, cy)
    arcTo(
        horizontalEllipseRadius = r,
        verticalEllipseRadius = r,
        theta = 0f,
        isMoreThanHalf = true,
        isPositiveArc = true,
        x1 = cx + r,
        y1 = cy,
    )
    arcTo(
        horizontalEllipseRadius = r,
        verticalEllipseRadius = r,
        theta = 0f,
        isMoreThanHalf = true,
        isPositiveArc = true,
        x1 = cx - r,
        y1 = cy,
    )
    close()
}
