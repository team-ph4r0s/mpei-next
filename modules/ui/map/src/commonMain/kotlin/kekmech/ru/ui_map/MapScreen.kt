package kekmech.ru.ui_map

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_map_shared.APPEARANCE_HYBRID
import kekmech.ru.feature_map_shared.APPEARANCE_SCHEME
import kekmech.ru.feature_map_shared.DEFAULT_ZOOM
import kekmech.ru.feature_map_shared.MapCamera
import kekmech.ru.feature_map_shared.MapController
import kekmech.ru.feature_map_shared.MapMarker
import kekmech.ru.feature_map_shared.MapTabs
import kekmech.ru.feature_map_shared.MarkerType
import kekmech.ru.feature_map_shared.TileId
import kekmech.ru.feature_map_shared.WebMercator
import kekmech.ru.feature_map_shared.offsetByMeters
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.map_action_retry
import kekmech.ru.res_strings_cmp.map_detail_close_cd
import kekmech.ru.res_strings_cmp.map_layer_satellite
import kekmech.ru.res_strings_cmp.map_layer_scheme
import kekmech.ru.res_strings_cmp.map_offline_markers_notice
import kekmech.ru.res_strings_cmp.map_offline_unavailable
import kekmech.ru.res_strings_cmp.map_places_collapse_cd
import kekmech.ru.res_strings_cmp.map_places_collapsed
import kekmech.ru.res_strings_cmp.map_places_count
import kekmech.ru.res_strings_cmp.map_places_empty
import kekmech.ru.res_strings_cmp.map_places_expand_cd
import kekmech.ru.res_strings_cmp.map_places_expanded
import kekmech.ru.res_strings_cmp.map_search_clear_cd
import kekmech.ru.res_strings_cmp.map_search_placeholder
import kekmech.ru.res_strings_cmp.map_tab_buildings
import kekmech.ru.res_strings_cmp.map_tab_food
import kekmech.ru.res_strings_cmp.map_tab_hostels
import kekmech.ru.res_strings_cmp.map_tab_other
import kekmech.ru.res_strings_cmp.map_tab_structures
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import org.jetbrains.compose.resources.stringResource

private val SHEET_COLLAPSED_HEIGHT = 52.dp
private val SHEET_EXPANDED_HEIGHT = 240.dp
private val SHEET_HEADER_HEIGHT = 52.dp
private val DRAG_HANDLE_WIDTH = 36.dp
private val DRAG_HANDLE_HEIGHT = 4.dp
private val DRAG_HANDLE_RADIUS = 2.dp
private val SEARCH_CORNER_RADIUS = 12.dp
private val CONTROLS_MARGIN = 12.dp
private val BANNER_CORNER_RADIUS = 10.dp
private val CARD_CORNER_RADIUS = 12.dp
private val INLINE_ICON_SIZE = 18.dp
private val CHEVRON_ICON_SIZE = 20.dp
private val CLEAR_TOUCH_SIZE = 48.dp
private val MIN_TOUCH_TARGET = 48.dp

private const val ZOOM_STEP = 1.0
private const val WARMUP_WIDTH_PX = 1080f
private const val WARMUP_HEIGHT_PX = 1800f
private const val SHEET_ANIM_DURATION_MS = 220
private const val PANEL_ANIM_DURATION_MS = 180
private const val INFO_NOTICE_DURATION_MS = 2500L
private const val DARK_LUMINANCE_THRESHOLD = 0.5f
private const val ICON_VIEWPORT = 24f
private const val ICON_STROKE_WIDTH = 1.9f
private const val SECONDARY_TEXT_ALPHA = 0.8f

/** The map of the campus: search and category tabs on top, map viewport with floating controls, and collapsible places sheet / detail card below. */
@Composable
public fun MapScreen(
    controller: MapController,
    tileLoader: TileLoader,
    modifier: Modifier = Modifier,
    insets: WindowInsets = WindowInsets(0, 0, 0, 0),
    onEvent: (MapScreenEvent) -> Unit = {},
    onOpenFreeRooms: (Long) -> Unit = {},
    offlineDownloader: CampusOfflineDownloader? = null,
    diskCache: DiskTileCache? = null,
) {
    val state by controller.state.collectAsState()
    val mapState = remember { MapState() }
    val locationProvider = remember { MapLocationProvider() }
    var userLocation by remember { mutableStateOf(locationProvider.lastKnownLocation()) }
    var isListExpanded by rememberSaveable { mutableStateOf(false) }
    var showOfflineSheet by remember { mutableStateOf(false) }
    var infoNotice by remember { mutableStateOf<String?>(null) }

    val idleDownloadFlow = remember { MutableStateFlow<OfflineDownloadState>(OfflineDownloadState.Idle) }
    val downloadState by (offlineDownloader?.state ?: idleDownloadFlow).collectAsState()
    var cachedBytes by remember(diskCache) { mutableStateOf(diskCache?.sizeBytes() ?: 0L) }

    // the camera goes where the controller asks: a tap in the list, a link, the tap on the tab of the map
    LaunchedEffect(state.focus) {
        state.focus?.let { mapState.focusAt(it.location, DEFAULT_ZOOM) }
    }
    LaunchedEffect(controller) { controller.start() }
    LaunchedEffect(downloadState, diskCache) {
        cachedBytes = diskCache?.sizeBytes() ?: 0L
    }
    LaunchedEffect(state.query.isNotBlank()) {
        if (state.query.isNotBlank()) {
            isListExpanded = true
        }
    }
    LaunchedEffect(infoNotice) {
        if (infoNotice != null) {
            delay(INFO_NOTICE_DURATION_MS)
            infoNotice = null
        }
    }

    val appearance = MapAppearance.fromCode(state.appearance)
    LaunchedEffect(appearance, tileLoader) {
        warmupCampusTiles(appearance, tileLoader)
    }
    val visible = state.visible
    val isOfflineCached = cachedBytes > 0L || downloadState is OfflineDownloadState.Completed
    val offlineUnavailableText = stringResource(Res.string.map_offline_unavailable)
    val colorScheme = MaterialTheme.colorScheme
    // the theme of the app, not of the system: the app can be dark on a light phone
    val dark = colorScheme.background.luminance() < DARK_LUMINANCE_THRESHOLD

    val toggleAppearance: () -> Unit = {
        val next = if (appearance == MapAppearance.SCHEME) APPEARANCE_HYBRID else APPEARANCE_SCHEME
        controller.setAppearance(next)
        onEvent(MapScreenEvent.AppearanceChanged(next))
    }

    // the Surface gives the texts the colour of the theme: without it they are black on the dark background
    Surface(modifier.fillMaxSize(), color = colorScheme.background) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(insets)) {
            MapSearchAndTabs(
                query = state.query,
                selectedTab = state.tab,
                onQueryChange = controller::setQuery,
                onTabSelect = { tab ->
                    controller.selectTab(tab)
                    onEvent(MapScreenEvent.TabSelected(tab))
                },
            )
            Box(Modifier.weight(1f).fillMaxWidth()) {
                MpeiMap(
                    state = mapState,
                    markers = visible,
                    selected = state.selected,
                    appearance = appearance,
                    tileLoader = tileLoader,
                    onMarkerClick = { marker ->
                        controller.select(marker)
                        if (marker != null) {
                            onEvent(MapScreenEvent.PlaceSelected(marker))
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                    dark = dark,
                    userLocation = userLocation,
                )

                MapFloatingControls(
                    isSatellite = appearance == MapAppearance.HYBRID,
                    isOfflineCached = isOfflineCached,
                    hasLocation = userLocation != null,
                    onZoomIn = { mapState.zoomBy(ZOOM_STEP) },
                    onZoomOut = { mapState.zoomBy(-ZOOM_STEP) },
                    onRecenter = { mapState.recenterCampus() },
                    onToggleLayer = toggleAppearance,
                    onOpenOffline = {
                        if (offlineDownloader != null) {
                            cachedBytes = diskCache?.sizeBytes() ?: 0L
                            showOfflineSheet = true
                        } else {
                            infoNotice = offlineUnavailableText
                        }
                    },
                    onLocateMe = {
                        val refreshed = locationProvider.lastKnownLocation()
                        userLocation = refreshed
                        if (refreshed != null) {
                            mapState.focusAt(refreshed, DEFAULT_ZOOM)
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = CONTROLS_MARGIN),
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp, start = 16.dp, end = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (state.offline && !state.loading && state.error == null) {
                        MapStatusBanner(text = stringResource(Res.string.map_offline_markers_notice))
                    }
                    infoNotice?.let { message ->
                        MapStatusBanner(
                            text = message,
                            onClick = { infoNotice = null },
                        )
                    }
                }

                when {
                    state.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                    state.error != null -> MapErrorCard(
                        message = state.error.orEmpty(),
                        onRetry = {
                            controller.reload()
                            onEvent(MapScreenEvent.Reload)
                        },
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 24.dp),
                    )
                }
            }

            AnimatedContent(
                targetState = state.selected,
                contentKey = { it?.uid },
                transitionSpec = {
                    (fadeIn(tween(PANEL_ANIM_DURATION_MS)) + slideInVertically(tween(PANEL_ANIM_DURATION_MS)) { it / 4 })
                        .togetherWith(
                            fadeOut(tween(PANEL_ANIM_DURATION_MS)) + slideOutVertically(tween(PANEL_ANIM_DURATION_MS)) { it / 4 },
                        )
                },
                label = "mapBottomPanel",
            ) { selectedMarker ->
                if (selectedMarker != null) {
                    Column(Modifier.fillMaxWidth()) {
                        HorizontalDivider(color = colorScheme.outlineVariant)
                        PlaceDetailCard(
                            marker = selectedMarker,
                            onClose = { controller.select(null) },
                            onOpenFreeRooms = onOpenFreeRooms,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }
                } else {
                    PlacesSheet(
                        places = visible,
                        selected = null,
                        expanded = isListExpanded,
                        onToggleExpanded = { isListExpanded = !isListExpanded },
                        onClick = { place ->
                            controller.select(place, focus = true)
                            onEvent(MapScreenEvent.PlaceSelected(place))
                        },
                    )
                }
            }
        }
    }

    if (showOfflineSheet && offlineDownloader != null) {
        val primaryLayer = appearance.layers.first()
        val layerName = stringResource(
            if (appearance == MapAppearance.HYBRID) {
                Res.string.map_layer_satellite
            } else {
                Res.string.map_layer_scheme
            },
        )
        val estimatedTileCount = remember(offlineDownloader) { offlineDownloader.estimateTiles().size }
        OfflineMapSheet(
            state = downloadState,
            cachedBytes = cachedBytes,
            estimatedTileCount = estimatedTileCount,
            layerName = layerName,
            onStartDownload = { offlineDownloader.download(primaryLayer) },
            onCancelDownload = { offlineDownloader.cancel() },
            onClearCache = {
                offlineDownloader.clearCache()
                cachedBytes = diskCache?.sizeBytes() ?: 0L
            },
            onDismiss = { showOfflineSheet = false },
        )
    }
}

@Composable
private fun MapSearchAndTabs(
    query: String,
    selectedTab: MarkerType,
    onQueryChange: (String) -> Unit,
    onTabSelect: (MarkerType) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = colorScheme.surface,
        tonalElevation = 0.dp,
    ) {
        Column(Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text(stringResource(Res.string.map_search_placeholder)) },
                singleLine = true,
                shape = RoundedCornerShape(SEARCH_CORNER_RADIUS),
                leadingIcon = {
                    Icon(
                        imageVector = SearchIcon,
                        contentDescription = null,
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(INLINE_ICON_SIZE),
                    )
                },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        val clearSearchCd = stringResource(Res.string.map_search_clear_cd)
                        Box(
                            modifier = Modifier
                                .size(CLEAR_TOUCH_SIZE)
                                .clickable(role = Role.Button, onClick = { onQueryChange("") })
                                .semantics { contentDescription = clearSearchCd },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = ClearIcon,
                                contentDescription = null,
                                tint = colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(INLINE_ICON_SIZE),
                            )
                        }
                    }
                } else {
                    null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
            LazyRow(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(MapTabs) { tab ->
                    FilterChip(
                        selected = query.isBlank() && selectedTab == tab,
                        onClick = { onTabSelect(tab) },
                        label = { Text(tab.title()) },
                    )
                }
            }
            HorizontalDivider(color = colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun MapStatusBanner(
    text: String,
    onClick: (() -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val closeCd = if (onClick != null) stringResource(Res.string.map_detail_close_cd) else null
    val bannerModifier = Modifier
        .semantics(mergeDescendants = true) {
            liveRegion = LiveRegionMode.Polite
        }
        .let { base ->
            if (onClick != null) {
                base.clickable(
                    role = Role.Button,
                    onClickLabel = closeCd,
                    onClick = onClick,
                )
            } else {
                base
            }
        }
    Surface(
        shape = RoundedCornerShape(BANNER_CORNER_RADIUS),
        color = colorScheme.surface,
        contentColor = colorScheme.onSurface,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
        shadowElevation = 2.dp,
        tonalElevation = 0.dp,
        modifier = bannerModifier,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun MapErrorCard(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(CARD_CORNER_RADIUS),
        color = colorScheme.surface,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
        shadowElevation = 2.dp,
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = message,
                color = colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            Button(
                onClick = onRetry,
                modifier = Modifier.heightIn(min = MIN_TOUCH_TARGET),
            ) {
                Text(stringResource(Res.string.map_action_retry))
            }
        }
    }
}

@Composable
private fun PlacesSheet(
    places: List<MapMarker>,
    selected: MapMarker?,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onClick: (MapMarker) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val animatedHeight by animateDpAsState(
        targetValue = if (expanded) SHEET_EXPANDED_HEIGHT else SHEET_COLLAPSED_HEIGHT,
        animationSpec = tween(durationMillis = SHEET_ANIM_DURATION_MS),
        label = "placesSheetHeight",
    )
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = SHEET_ANIM_DURATION_MS),
        label = "placesSheetChevron",
    )

    val toggleCd = stringResource(
        if (expanded) Res.string.map_places_collapse_cd else Res.string.map_places_expand_cd,
    )
    val toggleState = stringResource(
        if (expanded) Res.string.map_places_expanded else Res.string.map_places_collapsed,
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(animatedHeight),
        color = colorScheme.surface,
        contentColor = colorScheme.onSurface,
        tonalElevation = 0.dp,
        shadowElevation = 4.dp,
    ) {
        Column(Modifier.fillMaxSize()) {
            HorizontalDivider(color = colorScheme.outlineVariant)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(SHEET_HEADER_HEIGHT)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = toggleCd,
                        onClick = onToggleExpanded,
                    )
                    .semantics(mergeDescendants = true) {
                        stateDescription = toggleState
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .width(DRAG_HANDLE_WIDTH)
                        .height(DRAG_HANDLE_HEIGHT)
                        .background(colorScheme.outlineVariant, RoundedCornerShape(DRAG_HANDLE_RADIUS)),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(Res.string.map_places_count, places.size),
                        style = MaterialTheme.typography.titleSmall,
                        color = colorScheme.onSurface,
                    )
                    Icon(
                        imageVector = ChevronUpIcon,
                        contentDescription = null,
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(CHEVRON_ICON_SIZE)
                            .graphicsLayer { rotationZ = chevronRotation },
                    )
                }
            }

            if (animatedHeight > SHEET_HEADER_HEIGHT) {
                HorizontalDivider(color = colorScheme.outlineVariant)
                if (places.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(Res.string.map_places_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                        items(places) { place ->
                            PlaceListRow(
                                place = place,
                                isSelected = place.uid == selected?.uid,
                                onClick = { onClick(place) },
                            )
                            HorizontalDivider(color = colorScheme.outlineVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaceListRow(
    place: MapMarker,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val containerColor = if (isSelected) colorScheme.secondaryContainer else colorScheme.surface
    val titleColor = if (isSelected) colorScheme.onSecondaryContainer else colorScheme.onSurface
    val addressColor = if (isSelected) {
        colorScheme.onSecondaryContainer.copy(alpha = SECONDARY_TEXT_ALPHA)
    } else {
        colorScheme.onSurfaceVariant
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MIN_TOUCH_TARGET)
            .background(containerColor)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {
                selected = isSelected
            }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = place.name,
            style = MaterialTheme.typography.titleSmall,
            color = titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (place.address.isNotBlank()) {
            Text(
                text = place.address,
                style = MaterialTheme.typography.bodySmall,
                color = addressColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MarkerType.title(): String = when (this) {
    MarkerType.FOOD -> stringResource(Res.string.map_tab_food)
    MarkerType.BUILDING -> stringResource(Res.string.map_tab_buildings)
    MarkerType.HOSTEL -> stringResource(Res.string.map_tab_hostels)
    MarkerType.STRUCTURE -> stringResource(Res.string.map_tab_structures)
    MarkerType.OTHER, MarkerType.UNDEFINED -> stringResource(Res.string.map_tab_other)
}

private val SearchIcon: ImageVector by lazy {
    mapScreenIcon("Search") {
        strokePath {
            moveTo(17.5f, 11f)
            arcTo(
                horizontalEllipseRadius = 6.5f,
                verticalEllipseRadius = 6.5f,
                theta = 0f,
                isMoreThanHalf = true,
                isPositiveArc = true,
                x1 = 4.5f,
                y1 = 11f,
            )
            arcTo(
                horizontalEllipseRadius = 6.5f,
                verticalEllipseRadius = 6.5f,
                theta = 0f,
                isMoreThanHalf = true,
                isPositiveArc = true,
                x1 = 17.5f,
                y1 = 11f,
            )
            close()
            moveTo(16f, 16f)
            lineTo(20f, 20f)
        }
    }
}

private val ClearIcon: ImageVector by lazy {
    mapScreenIcon("Clear") {
        strokePath {
            moveTo(7f, 7f)
            lineTo(17f, 17f)
            moveTo(17f, 7f)
            lineTo(7f, 17f)
        }
    }
}

private val ChevronUpIcon: ImageVector by lazy {
    mapScreenIcon("ChevronUp") {
        strokePath {
            moveTo(6.5f, 14.5f)
            lineTo(12f, 9f)
            lineTo(17.5f, 14.5f)
        }
    }
}

private fun mapScreenIcon(
    name: String,
    block: ImageVector.Builder.() -> Unit,
): ImageVector = ImageVector.Builder(
    name = "MapScreen.$name",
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

private fun warmupCampusTiles(appearance: MapAppearance, tileLoader: TileLoader) {
    val campusCenter = MapCamera().center
    val lowerZoom = DEFAULT_ZOOM - ZOOM_STEP
    for (layer in appearance.layers) {
        val center = campusCenter.offsetByMeters(layer.featuresEastMeters, layer.featuresNorthMeters)
        val ids = LinkedHashSet<TileId>()
        WebMercator.visibleTiles(center, DEFAULT_ZOOM, WARMUP_WIDTH_PX, WARMUP_HEIGHT_PX, layer.maxLevel)
            .forEach { ids += it.id }
        ids += computePrefetchTileIds(center, DEFAULT_ZOOM, WARMUP_WIDTH_PX, WARMUP_HEIGHT_PX, layer.maxLevel)
        if (lowerZoom >= 0.0) {
            WebMercator.visibleTiles(center, lowerZoom, WARMUP_WIDTH_PX, WARMUP_HEIGHT_PX, layer.maxLevel)
                .forEach { ids += it.id }
        }
        tileLoader.prefetch(layer, ids)
    }
}

/** What the student did on the map screen; the app can count it (analytics). */
public sealed interface MapScreenEvent {
    public data class TabSelected(val tab: MarkerType) : MapScreenEvent
    public data class PlaceSelected(val place: MapMarker) : MapScreenEvent
    public data class AppearanceChanged(val appearance: String) : MapScreenEvent
    public data object Reload : MapScreenEvent
}
