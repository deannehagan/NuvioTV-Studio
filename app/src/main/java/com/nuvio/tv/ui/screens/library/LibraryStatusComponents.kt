package com.nuvio.tv.ui.screens.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.nuvio.tv.R
import com.nuvio.tv.domain.model.LibraryEntry
import com.nuvio.tv.domain.model.WatchStatus
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.labelRes
import com.nuvio.tv.ui.util.localizedContentType
import java.util.Locale

/** The library sections as a row of chips, each with how many titles it holds. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun LibraryStatusRow(
    selected: WatchStatus?,
    counts: Map<WatchStatus, Int>,
    allLabel: String,
    onSelected: (WatchStatus?) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)) {
        items(listOf<WatchStatus?>(null) + WatchStatus.entries, key = { it?.key ?: "all" }) { status ->
            val isSelected = status == selected
            Button(
                onClick = { onSelected(status) },
                modifier = Modifier.semantics {
                    role = Role.Tab
                    this.selected = isSelected
                },
                colors = ButtonDefaults.colors(
                    containerColor = if (isSelected) NuvioTheme.colors.FocusBackground else NuvioTheme.colors.BackgroundCard,
                    contentColor = NuvioTheme.colors.TextPrimary
                )
            ) {
                val label = status?.let { stringResource(it.labelRes) } ?: allLabel
                Text(if (status == null) label else "$label  ${counts[status] ?: 0}")
            }
        }
    }
}

val WatchStatus.dotColor: Color
    get() = when (this) {
        WatchStatus.PLANNING -> Color(0xFF6EA8FE)
        WatchStatus.WATCHING -> Color(0xFFFFC857)
        WatchStatus.COMPLETED -> Color(0xFF5DD39E)
        WatchStatus.ON_HOLD -> Color(0xFFB39DDB)
        WatchStatus.DROPPED -> Color(0xFFF28B82)
    }

/** Title, "year • type • rating" and the section it is in. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun LibraryCardCaption(entry: LibraryEntry, status: WatchStatus?, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = entry.name,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = NuvioTheme.colors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        val details = listOfNotNull(
            entry.releaseInfo?.take(4)?.takeIf { it.isNotBlank() },
            localizedContentType(entry.type),
            entry.imdbRating?.takeIf { it > 0f }?.let { "★ " + String.format(Locale.getDefault(), "%.1f", it) }
        ).joinToString(" • ")
        Text(
            text = details,
            style = MaterialTheme.typography.labelSmall,
            color = NuvioTheme.colors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (status != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(status.dotColor))
                Text(
                    text = stringResource(status.labelRes),
                    style = MaterialTheme.typography.labelSmall,
                    color = NuvioTheme.colors.TextTertiary,
                    maxLines = 1
                )
            }
        }
    }
}

/** A title as a line of the list layout. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun LibraryListRow(
    entry: LibraryEntry,
    status: WatchStatus?,
    focusRequester: FocusRequester?,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    onLongPress: () -> Unit
) {
    val shape = RoundedCornerShape(NuvioTheme.radii.md)
    Surface(
        onClick = onClick,
        onLongClick = onLongPress,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged { if (it.isFocused) onFocused() },
        shape = ClickableSurfaceDefaults.shape(shape),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.01f),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = NuvioTheme.colors.BackgroundCard,
            focusedContainerColor = NuvioTheme.colors.BackgroundCard
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(NuvioTheme.spacing.hairline, NuvioTheme.colors.Border), shape = shape),
            focusedBorder = Border(NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs), shape = shape)
        )
    ) {
        Row(
            modifier = Modifier.padding(NuvioTheme.spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = entry.poster,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(48.dp)
                    .height(72.dp)
                    .clip(RoundedCornerShape(NuvioTheme.radii.sm))
                    .background(NuvioTheme.colors.Background)
            )
            LibraryCardCaption(entry = entry, status = status, modifier = Modifier.weight(1f))
        }
    }
}
