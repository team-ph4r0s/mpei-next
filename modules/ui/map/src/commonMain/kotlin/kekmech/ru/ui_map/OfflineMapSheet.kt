package kekmech.ru.ui_map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.map_action_retry
import kekmech.ru.res_strings_cmp.map_offline_action_cancel
import kekmech.ru.res_strings_cmp.map_offline_action_clear_cache
import kekmech.ru.res_strings_cmp.map_offline_action_download
import kekmech.ru.res_strings_cmp.map_offline_action_update
import kekmech.ru.res_strings_cmp.map_offline_attribution
import kekmech.ru.res_strings_cmp.map_offline_coverage
import kekmech.ru.res_strings_cmp.map_offline_downloaded
import kekmech.ru.res_strings_cmp.map_offline_downloaded_before_error
import kekmech.ru.res_strings_cmp.map_offline_downloaded_session
import kekmech.ru.res_strings_cmp.map_offline_error_default
import kekmech.ru.res_strings_cmp.map_offline_layer
import kekmech.ru.res_strings_cmp.map_offline_progress_state
import kekmech.ru.res_strings_cmp.map_offline_saved_on_device
import kekmech.ru.res_strings_cmp.map_offline_saved_tiles
import kekmech.ru.res_strings_cmp.map_offline_size_kb
import kekmech.ru.res_strings_cmp.map_offline_size_mb
import kekmech.ru.res_strings_cmp.map_offline_size_mb_decimal
import kekmech.ru.res_strings_cmp.map_offline_tiles_estimate
import kekmech.ru.res_strings_cmp.map_offline_title
import org.jetbrains.compose.resources.stringResource

private val SheetHorizontalPadding = 20.dp
private val SheetBottomPadding = 24.dp
private val SectionSpacing = 16.dp
private val ItemSpacing = 8.dp
private val SummarySpacing = 6.dp
private val ButtonMinHeight = 48.dp

private const val TABULAR_NUMERALS = "tnum"
private const val BYTES_PER_KB = 1024L
private const val BYTES_PER_MB = 1024L * 1024L
private const val TENTHS_FACTOR = 10L

/**
 * Modal bottom sheet presenting Lefortovo campus offline map coverage, current cache usage,
 * download progress controls, and map data attribution.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun OfflineMapSheet(
    state: OfflineDownloadState,
    cachedBytes: Long,
    estimatedTileCount: Int,
    layerName: String,
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onClearCache: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colorScheme = MaterialTheme.colorScheme

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colorScheme.surface,
        contentColor = colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = SheetHorizontalPadding)
                .padding(bottom = SheetBottomPadding),
            verticalArrangement = Arrangement.spacedBy(SectionSpacing),
        ) {
            SheetHeader(layerName = layerName)

            OfflineSummarySection(
                estimatedTileCount = estimatedTileCount,
                cachedBytes = cachedBytes,
            )

            HorizontalDivider(color = colorScheme.outlineVariant)

            OfflineStateSection(
                state = state,
                cachedBytes = cachedBytes,
                onStartDownload = onStartDownload,
                onCancelDownload = onCancelDownload,
                onClearCache = onClearCache,
            )

            HorizontalDivider(color = colorScheme.outlineVariant)

            Text(
                text = stringResource(Res.string.map_offline_attribution),
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SheetHeader(layerName: String) {
    val colorScheme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(Res.string.map_offline_title),
            style = typography.titleLarge,
            color = colorScheme.onSurface,
        )
        if (layerName.isNotBlank()) {
            Text(
                text = stringResource(Res.string.map_offline_layer, layerName),
                style = typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun OfflineSummarySection(
    estimatedTileCount: Int,
    cachedBytes: Long,
) {
    val colorScheme = MaterialTheme.colorScheme
    val tabularBody = MaterialTheme.typography.bodyMedium.copy(
        fontFeatureSettings = TABULAR_NUMERALS,
    )
    Column(verticalArrangement = Arrangement.spacedBy(SummarySpacing)) {
        Text(
            text = stringResource(Res.string.map_offline_coverage),
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onSurface,
        )
        Text(
            text = stringResource(Res.string.map_offline_tiles_estimate, estimatedTileCount),
            style = tabularBody,
            color = colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(Res.string.map_offline_saved_on_device, formatByteSize(cachedBytes)),
            style = tabularBody,
            color = colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun OfflineStateSection(
    state: OfflineDownloadState,
    cachedBytes: Long,
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onClearCache: () -> Unit,
) {
    when (state) {
        is OfflineDownloadState.Idle -> IdleActions(
            hasCache = cachedBytes > 0L,
            onStartDownload = onStartDownload,
            onClearCache = onClearCache,
        )

        is OfflineDownloadState.Downloading -> DownloadingContent(
            state = state,
            onCancelDownload = onCancelDownload,
        )

        is OfflineDownloadState.Completed -> CompletedContent(
            state = state,
            onStartDownload = onStartDownload,
            onClearCache = onClearCache,
        )

        is OfflineDownloadState.Error -> ErrorContent(
            state = state,
            onStartDownload = onStartDownload,
        )
    }
}

@Composable
private fun IdleActions(
    hasCache: Boolean,
    onStartDownload: () -> Unit,
    onClearCache: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ItemSpacing)) {
        Button(
            onClick = onStartDownload,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = ButtonMinHeight),
        ) {
            Text(text = stringResource(Res.string.map_offline_action_download))
        }
        if (hasCache) {
            OutlinedButton(
                onClick = onClearCache,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ButtonMinHeight),
            ) {
                Text(text = stringResource(Res.string.map_offline_action_clear_cache))
            }
        }
    }
}

@Composable
private fun DownloadingContent(
    state: OfflineDownloadState.Downloading,
    onCancelDownload: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val tabularBody = MaterialTheme.typography.bodyMedium.copy(
        fontFeatureSettings = TABULAR_NUMERALS,
    )
    val progress = if (state.total > 0) {
        (state.done.toFloat() / state.total.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val progressStateDescription = stringResource(
        Res.string.map_offline_progress_state,
        state.done,
        state.total,
    )

    Column(verticalArrangement = Arrangement.spacedBy(ItemSpacing)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${state.done} / ${state.total}",
                style = tabularBody,
                color = colorScheme.onSurface,
            )
            Text(
                text = stringResource(Res.string.map_offline_downloaded, formatByteSize(state.bytes)),
                style = tabularBody,
                color = colorScheme.onSurfaceVariant,
            )
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    stateDescription = progressStateDescription
                },
        )
        OutlinedButton(
            onClick = onCancelDownload,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = ButtonMinHeight),
        ) {
            Text(text = stringResource(Res.string.map_offline_action_cancel))
        }
    }
}

@Composable
private fun CompletedContent(
    state: OfflineDownloadState.Completed,
    onStartDownload: () -> Unit,
    onClearCache: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography

    Column(verticalArrangement = Arrangement.spacedBy(ItemSpacing)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(Res.string.map_offline_saved_tiles, state.total),
                style = typography.titleSmall.copy(fontFeatureSettings = TABULAR_NUMERALS),
                color = colorScheme.primary,
            )
            if (state.bytes > 0L) {
                Text(
                    text = stringResource(Res.string.map_offline_downloaded_session, formatByteSize(state.bytes)),
                    style = typography.bodySmall.copy(fontFeatureSettings = TABULAR_NUMERALS),
                    color = colorScheme.onSurfaceVariant,
                )
            }
        }
        Button(
            onClick = onStartDownload,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = ButtonMinHeight),
        ) {
            Text(text = stringResource(Res.string.map_offline_action_update))
        }
        OutlinedButton(
            onClick = onClearCache,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = ButtonMinHeight),
        ) {
            Text(text = stringResource(Res.string.map_offline_action_clear_cache))
        }
    }
}

@Composable
private fun ErrorContent(
    state: OfflineDownloadState.Error,
    onStartDownload: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val errorText = state.message.ifBlank { stringResource(Res.string.map_offline_error_default) }

    Column(verticalArrangement = Arrangement.spacedBy(ItemSpacing)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = errorText,
                style = typography.bodyMedium,
                color = colorScheme.error,
            )
            if (state.total > 0) {
                Text(
                    text = stringResource(Res.string.map_offline_downloaded_before_error, state.done, state.total),
                    style = typography.bodySmall.copy(fontFeatureSettings = TABULAR_NUMERALS),
                    color = colorScheme.onSurfaceVariant,
                )
            }
        }
        Button(
            onClick = onStartDownload,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = ButtonMinHeight),
        ) {
            Text(text = stringResource(Res.string.map_action_retry))
        }
    }
}

@Composable
private fun formatByteSize(bytes: Long): String {
    if (bytes <= 0L) return stringResource(Res.string.map_offline_size_mb, 0)
    if (bytes < BYTES_PER_MB) {
        val kb = ((bytes + BYTES_PER_KB - 1L) / BYTES_PER_KB).coerceAtLeast(1L)
        if (kb >= BYTES_PER_KB) return stringResource(Res.string.map_offline_size_mb, 1)
        return stringResource(Res.string.map_offline_size_kb, kb)
    }
    val tenths = (bytes * TENTHS_FACTOR + BYTES_PER_MB / 2L) / BYTES_PER_MB
    val whole = tenths / TENTHS_FACTOR
    val frac = tenths % TENTHS_FACTOR
    return if (frac == 0L) {
        stringResource(Res.string.map_offline_size_mb, whole)
    } else {
        stringResource(Res.string.map_offline_size_mb_decimal, whole, frac)
    }
}
