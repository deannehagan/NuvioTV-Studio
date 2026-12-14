package com.nuvio.tv.ui.screens.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.ui.components.LoadingIndicator
import com.nuvio.tv.ui.screens.player.autosync.AutoSyncState
import com.nuvio.tv.ui.screens.player.autosync.AutoSyncSyncedSubtitle
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.delay

private const val SYNC_PILL_SUCCESS_MS = 4_000L
private const val SYNC_PILL_ERROR_MS = 8_000L

/** How long the pill stays up for [state]; null while it lasts as long as the state does. */
internal fun subtitleSyncPillTimeoutMs(state: AutoSyncState): Long? = when (state) {
    AutoSyncState.IN_PROGRESS -> null
    AutoSyncState.SYNCED, AutoSyncState.NOT_NEEDED -> SYNC_PILL_SUCCESS_MS
    AutoSyncState.NO_FIT, AutoSyncState.NO_REFERENCE, AutoSyncState.FAILED -> SYNC_PILL_ERROR_MS
    AutoSyncState.DISABLED -> 0L
}

/**
 * Small status pill for subtitle auto-sync, so its outcome is visible without opening the
 * subtitle menu. Stays composed while [hidden] so a finished result is not announced twice.
 */
@Composable
internal fun SubtitleSyncStatusPill(
    subtitleUrl: String?,
    hidden: Boolean,
    modifier: Modifier = Modifier
) {
    val status by AutoSyncSyncedSubtitle.status.collectAsState()
    val current = status?.takeIf { subtitleUrl != null && it.url == subtitleUrl }
    var expired by remember(current) { mutableStateOf(false) }

    LaunchedEffect(current) {
        val timeoutMs = current?.let { subtitleSyncPillTimeoutMs(it.state) } ?: return@LaunchedEffect
        delay(timeoutMs)
        expired = true
    }

    // Keeps the last message on screen while the pill fades out.
    var shownState by remember { mutableStateOf(AutoSyncState.IN_PROGRESS) }
    val visible = !hidden && current != null && !expired && current.state != AutoSyncState.DISABLED
    if (visible) current?.let { shownState = it.state }

    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut(), modifier = modifier) {
        Row(
            modifier = Modifier
                .background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(999.dp))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val label = when (shownState) {
                AutoSyncState.IN_PROGRESS -> R.string.subtitle_sync_pill_syncing
                AutoSyncState.SYNCED -> R.string.subtitle_sync_pill_synced
                AutoSyncState.NOT_NEEDED -> R.string.subtitle_sync_pill_in_sync
                AutoSyncState.NO_FIT -> R.string.subtitle_sync_pill_no_fit
                AutoSyncState.NO_REFERENCE -> R.string.subtitle_sync_pill_no_reference
                AutoSyncState.FAILED, AutoSyncState.DISABLED -> R.string.subtitle_sync_pill_failed
            }
            when (shownState) {
                AutoSyncState.IN_PROGRESS -> LoadingIndicator(modifier = Modifier.size(16.dp))
                else -> {
                    val (icon, tint) = when (shownState) {
                        AutoSyncState.SYNCED, AutoSyncState.NOT_NEEDED ->
                            Icons.Default.Check to NuvioTheme.colors.Success
                        AutoSyncState.NO_FIT -> Icons.Default.PriorityHigh to NuvioTheme.colors.Warning
                        else -> Icons.Default.Close to NuvioTheme.colors.Error
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = stringResource(label),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White
            )
        }
    }
}
