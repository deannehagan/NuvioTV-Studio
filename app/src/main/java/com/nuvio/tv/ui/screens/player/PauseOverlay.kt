package com.nuvio.tv.ui.screens.player

import com.nuvio.tv.ui.screens.player.xray.XRayUiState
import com.nuvio.tv.ui.screens.player.xray.XRayStatus
import com.nuvio.tv.ui.screens.player.xray.XRayModels
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.tv.material3.Border
import com.nuvio.tv.ui.theme.NuvioTheme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.lazy.LazyRow
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import androidx.compose.ui.platform.LocalContext
import com.nuvio.tv.domain.model.MetaCastMember
import androidx.compose.ui.res.stringResource
import com.nuvio.tv.R
import com.nuvio.tv.ui.util.contentTextDirection
import com.nuvio.tv.ui.util.localizeEpisodeTitle
import com.nuvio.tv.ui.util.toAbsoluteAlignment

@Composable
internal fun PauseOverlay(
    visible: Boolean,
    onClose: () -> Unit,
    title: String,
    logo: String?,
    episodeTitle: String?,
    season: Int?,
    episode: Int?,
    year: String?,
    type: String?,
    description: String?,
    xray: XRayUiState,
    castFocusRequester: FocusRequester,
    onFocusChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    runtimeMinutes: Int? = null,
    topEndContent: (@Composable () -> Unit)? = null
) {
    var selectedCastMember by remember { mutableStateOf<MetaCastMember?>(null) }
    var returningFromDetail by remember { mutableStateOf(false) }
    // A resumed or dismissed overlay starts over on the metadata page next time.
    LaunchedEffect(visible) { if (!visible) selectedCastMember = null }

    PlayerOverlayScaffold(
        visible = visible,
        onDismiss = onClose,
        modifier = modifier,
        captureKeys = false,
        dismissOnBackgroundClick = true,
        scrim = PlayerOverlayScrim.BOTTOM,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 40.dp,
            end = 40.dp,
            top = 28.dp,
            bottom = 36.dp
        ),
        topEndContent = topEndContent
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(max = 720.dp)
                .onFocusChanged { onFocusChanged(it.hasFocus) },
            verticalArrangement = Arrangement.Bottom
        ) {
            if (selectedCastMember != null) {
                CastDetailView(
                    member = selectedCastMember!!,
                    focusRequester = castFocusRequester,
                    onBack = {
                        returningFromDetail = true
                        selectedCastMember = null
                    }
                )
            } else {
                PauseMetadataView(
                    title = title,
                    logo = logo,
                    episodeTitle = episodeTitle,
                    season = season,
                    episode = episode,
                    year = year,
                    runtimeMinutes = runtimeMinutes,
                    type = type,
                    description = description,
                    xray = xray,
                    castFocusRequester = castFocusRequester,
                    onCastSelected = { selectedCastMember = it }
                )
                if (returningFromDetail) {
                    LaunchedEffect(Unit) {
                        returningFromDetail = false
                        castFocusRequester.requestFocusAfterFrames()
                    }
                }
            }
        }
    }
}

@Composable
private fun PauseMetadataView(
    title: String,
    logo: String?,
    episodeTitle: String?,
    season: Int?,
    episode: Int?,
    year: String?,
    runtimeMinutes: Int?,
    type: String?,
    description: String?,
    xray: XRayUiState,
    castFocusRequester: FocusRequester,
    onCastSelected: (MetaCastMember) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Bottom
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (!logo.isNullOrBlank()) {
                var logoFailed by remember(logo) { mutableStateOf(false) }
                if (!logoFailed) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(logo)
                            .memoryCacheKey(logo)
                            .crossfade(true)
                            .build(),
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        alignment = Alignment.BottomStart,
                        modifier = Modifier.height(76.dp).widthIn(max = 220.dp),
                        onError = { logoFailed = true }
                    )
                } else {
                    Text(
                        text = title,
                        modifier = Modifier.align(title.contentTextDirection().toAbsoluteAlignment()),
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Text(
                    text = title,
                    modifier = Modifier.align(title.contentTextDirection().toAbsoluteAlignment()),
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val episodeLabel = if (type in listOf("series", "tv") && season != null && episode != null) {
                stringResource(R.string.season_episode_format, season, episode)
            } else {
                null
            }
            val context = LocalContext.current
            val episodeLine = listOfNotNull(
                episodeLabel,
                episodeTitle?.takeIf { it.isNotBlank() }?.localizeEpisodeTitle(context)
            ).joinToString(" • ")
            if (episodeLine.isNotEmpty()) {
                Text(
                    text = episodeLine,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 56.dp)
                )
            }

            val runtimeLabel = runtimeMinutes?.takeIf { it > 0 }
                ?.let { stringResource(R.string.pause_runtime_minutes, it) }
            val metadataLine = listOfNotNull(year?.takeIf { it.isNotBlank() }, runtimeLabel)
                .joinToString(" • ")
            if (metadataLine.isNotEmpty()) {
                Text(
                    text = metadataLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.5f),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (!description.isNullOrBlank()) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        textDirection = description.contentTextDirection()
                    ),
                    color = Color.White.copy(alpha = 0.7f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 440.dp).padding(top = 6.dp)
                )
            }

            if (xray.cast.isNotEmpty()) {
                Spacer(modifier = Modifier.height(24.dp))
                XRayCastSection(
                    xray = xray,
                    focusRequester = castFocusRequester,
                    onCastSelected = onCastSelected
                )
            }
        }
    }
}

@Composable
private fun XRayCastSection(
    xray: XRayUiState,
    focusRequester: FocusRequester,
    onCastSelected: (MetaCastMember) -> Unit
) {
    Text(
        text = stringResource(
            when (xray.status) {
                XRayStatus.IN_SCENE -> R.string.xray_in_scene
                XRayStatus.SCANNING -> R.string.xray_scanning
                else -> R.string.pause_cast_label
            }
        ),
        style = MaterialTheme.typography.titleSmall,
        color = Color.White,
        modifier = Modifier.padding(start = 4.dp)
    )

    Spacer(modifier = Modifier.height(10.dp))

    val actionLabel = when (xray.status) {
        XRayStatus.AVAILABLE -> stringResource(R.string.xray_enable, XRayModels.downloadSizeMb)
        XRayStatus.DOWNLOADING ->
            stringResource(R.string.xray_downloading, (xray.downloadProgress * 100).toInt())
        XRayStatus.DOWNLOAD_FAILED -> stringResource(R.string.xray_download_failed)
        else -> null
    }
    val people = remember(xray.cast) { mergePauseCast(xray.cast) }

    // Cast or button can be replaced under the focus when matching or a download finishes, and
    // the remote goes dead if focus is left on nothing.
    var hasFocus by remember { mutableStateOf(false) }
    val hadFocus = remember(people, actionLabel == null) { hasFocus }
    LaunchedEffect(people, actionLabel == null) {
        if (hadFocus) focusRequester.requestFocusAfterFrames()
    }

    Column(modifier = Modifier.onFocusChanged { hasFocus = it.hasFocus }) {
        // Room for the focused chip to grow without the row cutting it off.
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                horizontal = 10.dp,
                vertical = 4.dp
            )
        ) {
            itemsIndexed(people, key = { index, member -> member.tmdbId ?: "$index:${member.name}" }) { index, member ->
                CastChip(
                    member = member,
                    // Faces and characters are what "in this scene" is for; otherwise names alone.
                    detailed = xray.status == XRayStatus.IN_SCENE,
                    onClick = { onCastSelected(member) },
                    modifier = if (index == 0) Modifier.focusRequester(focusRequester) else Modifier
                )
            }
        }

        // Below the cast, so the focus target stays put when this button comes and goes.
        if (actionLabel != null) {
            Card(
                onClick = xray.onDownload,
                colors = CardDefaults.colors(
                    containerColor = Color.White.copy(alpha = 0.1f),
                    focusedContainerColor = Color.White.copy(alpha = 0.18f)
                ),
                shape = CardDefaults.shape(shape = RoundedCornerShape(999.dp)),
                modifier = Modifier.padding(top = NuvioTheme.spacing.md)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
    }
}

/** A translucent pill: the actor's name, with photo and character when [detailed]. */
@Composable
private fun CastChip(
    member: MetaCastMember,
    detailed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(999.dp)
    Card(
        onClick = onClick,
        modifier = modifier,
        colors = CardDefaults.colors(
            containerColor = Color.Black.copy(alpha = 0.35f),
            focusedContainerColor = Color.White.copy(alpha = 0.22f)
        ),
        border = CardDefaults.border(
            border = Border(BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)), shape = shape),
            focusedBorder = Border(BorderStroke(1.5.dp, Color.White.copy(alpha = 0.9f)), shape = shape)
        ),
        shape = CardDefaults.shape(shape = shape)
    ) {
        Row(
            modifier = if (detailed) {
                Modifier.padding(start = 4.dp, end = 14.dp, top = 4.dp, bottom = 4.dp)
            } else {
                Modifier.padding(horizontal = 18.dp, vertical = 7.dp)
            },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (detailed) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                ) {
                    if (!member.photo.isNullOrBlank()) {
                        AsyncImage(
                            model = member.photo,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
            // No max width here: this chip sits in a horizontally scrolling row, so a longer
            // name or character can just take more space instead of being cut off. The ellipsis
            // below is only a safety net for pathologically long text.
            Column(modifier = Modifier.widthIn(max = 260.dp)) {
                Text(
                    text = member.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                if (detailed && !member.character.isNullOrBlank()) {
                    Text(
                        text = member.character,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.65f),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun CastDetailView(
    member: MetaCastMember,
    focusRequester: FocusRequester,
    onBack: () -> Unit
) {
    LaunchedEffect(member) { focusRequester.requestFocusAfterFrames() }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Bottom
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .clickable(onClick = onBack)
                .semantics { role = Role.Button }
                .padding(bottom = 28.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = null,
                tint = NuvioTheme.colors.TextSecondary,
                modifier = Modifier.size(NuvioTheme.spacing.xl)
            )
            Spacer(modifier = Modifier.width(NuvioTheme.spacing.md))
            Text(
                text = stringResource(R.string.pause_back_to_details),
                style = MaterialTheme.typography.bodyMedium,
                color = NuvioTheme.colors.TextSecondary
            )
        }

        Row(
            verticalAlignment = Alignment.Top
        ) {
            if (!member.photo.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(member.photo)
                        .crossfade(true)
                        .build(),
                    contentDescription = member.name,
                    modifier = Modifier
                        .size(width = 160.dp, height = 240.dp)
                        .clip(RoundedCornerShape(NuvioTheme.radii.xl)),
                    contentScale = ContentScale.Crop
                )

                Spacer(modifier = Modifier.width(28.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = member.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (!member.character.isNullOrBlank()) {
                    Text(
                        text = stringResource(R.string.pause_as_character, member.character ?: ""),
                        style = MaterialTheme.typography.bodyLarge,
                        color = NuvioTheme.colors.TextSecondary,
                        modifier = Modifier.padding(top = NuvioTheme.spacing.sm),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Directors, writers and actors arrive as one list, so a person credited more than once (for example
 * a director who also acts) would get one chip per credit. Keep one entry per person, in first-seen
 * order, with their roles joined.
 */
internal fun mergePauseCast(cast: List<MetaCastMember>): List<MetaCastMember> {
    val merged = LinkedHashMap<String, MetaCastMember>()
    for (member in cast) {
        val key = member.tmdbId?.let { "tmdb:$it" } ?: "name:${member.name.trim().lowercase()}"
        val existing = merged[key]
        if (existing == null) {
            merged[key] = member
            continue
        }
        val roles = listOfNotNull(existing.character, member.character)
            .flatMap { it.split(" / ") }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
        merged[key] = existing.copy(
            character = roles.joinToString(" / ").ifEmpty { null },
            photo = existing.photo ?: member.photo
        )
    }
    return merged.values.toList()
}
