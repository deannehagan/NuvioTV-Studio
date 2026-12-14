package com.nuvio.tv.ui.screens.cast

import com.nuvio.tv.ui.theme.NuvioTheme
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.nuvio.tv.ui.util.contentTextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.nuvio.tv.domain.model.MetaPreview
import com.nuvio.tv.domain.model.TvAppearance
import com.nuvio.tv.domain.model.PersonDetail
import com.nuvio.tv.ui.components.PosterCardDefaults
import com.nuvio.tv.ui.components.rememberShimmerBrush
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import androidx.compose.ui.res.stringResource
import com.nuvio.tv.R
import kotlinx.coroutines.launch
import com.nuvio.tv.core.util.firstGraphemeOrNull
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.tv.material3.Icon

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun CastDetailScreen(
    viewModel: CastDetailViewModel = hiltViewModel(),
    onBackPress: () -> Unit,
    onNavigateToDetail: (itemId: String, itemType: String, addonBaseUrl: String?) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val watchedMovieIds by viewModel.watchedMovieIds.collectAsState()
    val watchedSeriesIds by viewModel.watchedSeriesIds.collectAsState()
    var isBiographyExpanded by rememberSaveable(viewModel.personId) { mutableStateOf(false) }

    BackHandler {
        if (isBiographyExpanded && uiState is CastDetailUiState.Success) {
            isBiographyExpanded = false
        } else {
            onBackPress()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NuvioTheme.colors.Background)
    ) {
        Crossfade(
            targetState = uiState,
            label = "CastDetailStateCrossfade"
        ) { state ->
            when (state) {
                is CastDetailUiState.Loading -> {
                    CastDetailSkeleton(personName = viewModel.personName)
                }
                is CastDetailUiState.Error -> {
                    CastDetailError(
                        message = state.message,
                        onRetry = { viewModel.retry() }
                    )
                }
                is CastDetailUiState.Success -> {
                    CastDetailContent(
                        person = state.personDetail,
                        tvAppearances = viewModel.tvAppearances.collectAsState().value,
                        onCreditFocused = viewModel::onCreditFocused,
                        isBiographyExpanded = isBiographyExpanded,
                        onBiographyExpandedChange = { isBiographyExpanded = it },
                        onNavigateToDetail = onNavigateToDetail,
                        posterOptions = viewModel.posterOptions,
                        posterCardCornerRadiusDp = viewModel.posterCardCornerRadiusDp.collectAsState().value,
                        isItemWatched = { item ->
                            if (item.apiType == "movie") item.id in watchedMovieIds
                            else item.id in watchedSeriesIds
                        }
                    )
                }
            }
        }

        val posterOptionsState by viewModel.posterOptions.state.collectAsState()
        com.nuvio.tv.ui.components.posteroptions.PosterOptionsHost(
            state = posterOptionsState,
            controller = viewModel.posterOptions,
            onNavigateToDetail = { id, type, addonBaseUrl ->
                onNavigateToDetail(id, type, addonBaseUrl.takeIf { it.isNotBlank() })
            }
        )
    }
}

private enum class FilmographyFilter { ALL, MOVIES, SERIES }

private val SidebarWidth = 300.dp
private val PanelShape = RoundedCornerShape(16.dp)
private val PillShape = RoundedCornerShape(999.dp)
private val PanelColor = Color.White.copy(alpha = 0.06f)
private val PanelEdge = Color.White.copy(alpha = 0.10f)

/**
 * Who the person is down the start side, and everything they have been in as a grid beside it.
 * [isBiographyExpanded] is the Overview tab.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun CastDetailContent(
    person: PersonDetail,
    tvAppearances: Map<String, TvAppearance?>,
    onCreditFocused: (String) -> Unit,
    isBiographyExpanded: Boolean,
    onBiographyExpandedChange: (Boolean) -> Unit,
    onNavigateToDetail: (itemId: String, itemType: String, addonBaseUrl: String?) -> Unit,
    posterOptions: com.nuvio.tv.ui.components.posteroptions.PosterOptionsController,
    posterCardCornerRadiusDp: Int = 12,
    isItemWatched: (MetaPreview) -> Boolean = { false }
) {
    val allCredits = remember(person.movieCredits, person.tvCredits) {
        (person.movieCredits + person.tvCredits).distinctBy { it.id }
    }
    val showFilmographyFilter = person.movieCredits.isNotEmpty() && person.tvCredits.isNotEmpty()
    var filter by rememberSaveable(person.tmdbId) { mutableStateOf(FilmographyFilter.ALL) }
    var newestFirst by rememberSaveable(person.tmdbId) { mutableStateOf(true) }
    var asList by rememberSaveable { mutableStateOf(false) }
    val visibleCredits = remember(allCredits, filter, newestFirst, person) {
        val filtered = when {
            !showFilmographyFilter || filter == FilmographyFilter.ALL -> allCredits
            filter == FilmographyFilter.MOVIES -> person.movieCredits.distinctBy { it.id }
            else -> person.tvCredits.distinctBy { it.id }
        }
        if (newestFirst) {
            filtered.sortedByDescending { releaseYearSortKey(it.releaseInfo) }
        } else {
            // Undated titles stay at the end either way round.
            filtered.sortedBy { releaseYearSortKey(it.releaseInfo).takeIf { year -> year > 0 } ?: Int.MAX_VALUE }
        }
    }

    var focusedCreditId by remember(person.tmdbId) { mutableStateOf<String?>(null) }
    val focusedSeries = visibleCredits.firstOrNull {
        it.id == focusedCreditId && it.apiType != "movie" && it.id in person.tvCreditIds
    }
    // Initial focus goes to the first poster once per screen visit, not on every filter change.
    val hasRequestedInitialFocus = remember { mutableStateOf(false) }
    val firstPosterFocusRequester = remember { FocusRequester() }

    // Focus restoration for the filmography grid
    var pendingRestoreItemId by rememberSaveable { mutableStateOf<String?>(null) }
    var restoreFocusToken by rememberSaveable { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, pendingRestoreItemId) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && pendingRestoreItemId != null) {
                restoreFocusToken += 1
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(NuvioTheme.colors.Background)) {
        HeroBackdrop(photo = person.profilePhoto, modifier = Modifier.align(Alignment.TopEnd))

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 36.dp, end = 32.dp, top = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            PersonSidebar(
                person = person,
                allCredits = allCredits,
                focusedSeries = focusedSeries.takeUnless { isBiographyExpanded },
                tvAppearances = tvAppearances,
                showReadMore = !isBiographyExpanded,
                onReadMore = {
                    // The grid gets first focus again when the viewer comes back to it.
                    hasRequestedInitialFocus.value = false
                    onBiographyExpandedChange(true)
                },
                modifier = Modifier.width(SidebarWidth).fillMaxHeight().padding(bottom = 24.dp)
            )

            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                Spacer(modifier = Modifier.height(48.dp))
                Row(
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.45f), PillShape)
                        .border(1.dp, PanelEdge, PillShape)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Pill(
                        text = stringResource(R.string.cast_detail_tab_overview),
                        selected = isBiographyExpanded,
                        onClick = {
                            hasRequestedInitialFocus.value = false
                            onBiographyExpandedChange(true)
                        }
                    )
                    Pill(
                        text = stringResource(R.string.cast_detail_filmography),
                        selected = !isBiographyExpanded,
                        onClick = { onBiographyExpandedChange(false) }
                    )
                }

                if (isBiographyExpanded) {
                    OverviewPanel(
                        biography = person.biography,
                        modifier = Modifier.padding(top = 16.dp, bottom = 24.dp)
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.cast_detail_filmography),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = NuvioTheme.colors.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        if (showFilmographyFilter) {
                            Pill(
                                text = when (filter) {
                                    FilmographyFilter.ALL -> stringResource(R.string.cast_detail_filter_all)
                                    FilmographyFilter.MOVIES -> stringResource(R.string.type_movies)
                                    FilmographyFilter.SERIES -> stringResource(R.string.type_series_plural)
                                },
                                trailingIcon = Icons.Default.KeyboardArrowDown,
                                outlined = true,
                                onClick = {
                                    filter = FilmographyFilter.entries[
                                        (filter.ordinal + 1) % FilmographyFilter.entries.size
                                    ]
                                }
                            )
                        }
                        Pill(
                            text = stringResource(R.string.cast_detail_sort_release),
                            trailingIcon = if (newestFirst) {
                                Icons.Default.ArrowDownward
                            } else {
                                Icons.Default.ArrowUpward
                            },
                            outlined = true,
                            onClick = { newestFirst = !newestFirst }
                        )
                        Pill(
                            icon = if (asList) Icons.Default.GridView else Icons.AutoMirrored.Filled.ViewList,
                            contentDescription = stringResource(
                                if (asList) R.string.cast_detail_view_grid else R.string.cast_detail_view_list
                            ),
                            outlined = true,
                            onClick = { asList = !asList }
                        )
                    }

                    Box(
                        modifier = Modifier.onFocusChanged {
                            if (!it.hasFocus) focusedCreditId = null
                        }
                    ) {
                        // A new filter or order starts from the top.
                        key(filter, newestFirst, asList) {
                            FilmographyGrid(
                                credits = visibleCredits,
                                asList = asList,
                                cornerRadius = posterCardCornerRadiusDp.dp,
                                firstItemFocusRequester = firstPosterFocusRequester,
                                hasRequestedInitialFocus = hasRequestedInitialFocus,
                                restoreItemId = pendingRestoreItemId,
                                restoreFocusToken = restoreFocusToken,
                                onRestoreFocusHandled = { pendingRestoreItemId = null },
                                onItemClick = { item ->
                                    pendingRestoreItemId = item.id
                                    onNavigateToDetail(item.id, item.apiType, null)
                                },
                                onItemLongPress = { item -> posterOptions.show(item, null) },
                                onItemFocused = { item ->
                                    focusedCreditId = item.id
                                    if (item.apiType != "movie") onCreditFocused(item.id)
                                },
                                isItemWatched = isItemWatched
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun releaseYearSortKey(releaseInfo: String?): Int {
    return releaseInfo
        ?.trim()
        ?.take(4)
        ?.toIntOrNull()
        ?: 0
}

/** The portrait again, large and faded into the top corner behind the tabs. */
@Composable
private fun HeroBackdrop(photo: String?, modifier: Modifier = Modifier) {
    if (photo.isNullOrBlank()) return
    val background = NuvioTheme.colors.Background
    Box(modifier = modifier.padding(end = 40.dp).width(320.dp).height(260.dp)) {
        AsyncImage(
            model = photo,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            alpha = 0.55f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to background,
                        0.35f to Color.Transparent,
                        0.65f to Color.Transparent,
                        1f to background
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(0.35f to Color.Transparent, 1f to background))
        )
    }
}

/** A rounded button used for the tabs, the filter, the sort order and the layout toggle. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun Pill(
    onClick: () -> Unit,
    text: String? = null,
    selected: Boolean = false,
    outlined: Boolean = false,
    icon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    contentDescription: String? = null
) {
    Card(
        onClick = onClick,
        shape = CardDefaults.shape(PillShape),
        colors = CardDefaults.colors(
            containerColor = when {
                selected -> Color.White
                outlined -> PanelColor
                else -> Color.Transparent
            },
            contentColor = if (selected) Color.Black else Color.White,
            focusedContainerColor = Color.White,
            focusedContentColor = Color.Black
        ),
        border = CardDefaults.border(
            border = Border(BorderStroke(1.dp, if (outlined) PanelEdge else Color.Transparent), shape = PillShape),
            focusedBorder = Border(NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs), shape = PillShape)
        ),
        scale = CardDefaults.scale(focusedScale = 1f, pressedScale = 1f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (text == null) 10.dp else 16.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = contentDescription, modifier = Modifier.size(18.dp))
            }
            if (text != null) {
                Text(text = text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
            if (trailingIcon != null) {
                Icon(imageVector = trailingIcon, contentDescription = null, modifier = Modifier.size(14.dp))
            }
        }
    }
}

/** Portrait and name, the facts card, and the biography (or a focused series' episodes). */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun PersonSidebar(
    person: PersonDetail,
    allCredits: List<MetaPreview>,
    focusedSeries: MetaPreview?,
    tvAppearances: Map<String, TvAppearance?>,
    showReadMore: Boolean,
    onReadMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    var biographyTruncated by remember(person.tmdbId) { mutableStateOf(false) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val avatarShape = RoundedCornerShape(20.dp)
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(avatarShape)
                    .background(NuvioTheme.colors.SurfaceVariant)
                    .border(1.dp, PanelEdge, avatarShape),
                contentAlignment = Alignment.Center
            ) {
                if (!person.profilePhoto.isNullOrBlank()) {
                    AsyncImage(
                        model = person.profilePhoto,
                        contentDescription = person.name,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = person.name.firstGraphemeOrNull()?.uppercase() ?: "?",
                        style = MaterialTheme.typography.headlineLarge,
                        color = NuvioTheme.colors.TextTertiary
                    )
                }
            }
            Column(modifier = Modifier.padding(start = 16.dp)) {
                Text(
                    text = person.name,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        textDirection = person.name.contentTextDirection()
                    ),
                    color = NuvioTheme.colors.TextPrimary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                knownForLabel(person.knownFor)?.let { role ->
                    Text(
                        text = role,
                        style = MaterialTheme.typography.bodyMedium,
                        color = NuvioTheme.colors.TextSecondary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        FactsCard(person = person, allCredits = allCredits)

        val biography = person.biography?.takeIf { it.isNotBlank() }
        if (focusedSeries != null || biography != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .background(PanelColor, PanelShape)
                    .border(1.dp, PanelEdge, PanelShape)
                    .padding(16.dp)
            ) {
                if (focusedSeries != null) {
                    SeriesAppearance(series = focusedSeries, tvAppearances = tvAppearances)
                } else if (biography != null) {
                    Text(
                        text = stringResource(R.string.cast_detail_biography),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = NuvioTheme.colors.TextPrimary
                    )
                    Text(
                        text = biography,
                        style = MaterialTheme.typography.bodySmall.copy(
                            lineHeight = 18.sp,
                            textDirection = biography.contentTextDirection()
                        ),
                        color = NuvioTheme.colors.TextSecondary,
                        overflow = TextOverflow.Ellipsis,
                        onTextLayout = { biographyTruncated = it.hasVisualOverflow },
                        modifier = Modifier.weight(1f, fill = false).padding(top = 8.dp)
                    )
                    if (biographyTruncated && showReadMore) {
                        Box(modifier = Modifier.padding(top = 10.dp)) {
                            Pill(
                                text = stringResource(R.string.cast_detail_read_more),
                                trailingIcon = Icons.Default.KeyboardArrowDown,
                                outlined = true,
                                onClick = onReadMore
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun knownForLabel(department: String?): String? = when (department) {
    null -> null
    "Acting" -> stringResource(R.string.cast_role_actor)
    "Directing" -> stringResource(R.string.cast_role_director)
    "Writing" -> stringResource(R.string.cast_role_writer)
    "Production" -> stringResource(R.string.cast_role_producer)
    else -> department
}

@Composable
private fun FactsCard(person: PersonDetail, allCredits: List<MetaPreview>) {
    val ageFormat = stringResource(R.string.cast_detail_age)
    val born = person.birthday?.let { birthday ->
        val date = formatDateForDisplay(birthday) ?: birthday
        val age = calculateAge(birthday, person.deathday)
        // For someone who has died the age belongs on the line with that date.
        if (age != null && person.deathday == null) "$date (${ageFormat.format(age)})" else date
    }
    val died = person.deathday?.let { deathday ->
        val date = formatDateForDisplay(deathday) ?: deathday
        val age = person.birthday?.let { calculateAge(it, deathday) }
        if (age != null) "$date (${ageFormat.format(age)})" else date
    }
    val firstYear = allCredits.map { releaseYearSortKey(it.releaseInfo) }.filter { it > 0 }.minOrNull()
    val credits = if (allCredits.isEmpty()) {
        null
    } else {
        listOfNotNull(
            stringResource(R.string.cast_detail_credits_value, allCredits.size),
            firstYear?.let { stringResource(R.string.cast_detail_since, it.toString()) }
        ).joinToString(" • ")
    }
    if (born == null && died == null && person.placeOfBirth == null && credits == null) return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(PanelColor, PanelShape)
            .border(1.dp, PanelEdge, PanelShape)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        born?.let { FactRow(Icons.Default.Cake, stringResource(R.string.cast_detail_label_born), it) }
        died?.let { FactRow(Icons.Default.Event, stringResource(R.string.cast_detail_label_died), it) }
        person.placeOfBirth?.let {
            FactRow(Icons.Default.Place, stringResource(R.string.cast_detail_label_birthplace), it)
        }
        credits?.let { FactRow(Icons.Default.Movie, stringResource(R.string.cast_detail_label_credits), it) }
    }
}

@Composable
private fun FactRow(icon: ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = NuvioTheme.colors.TextTertiary,
            modifier = Modifier.padding(top = 1.dp).size(14.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = NuvioTheme.colors.TextSecondary,
            modifier = Modifier.padding(start = 10.dp).width(72.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = NuvioTheme.colors.TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

/** The whole biography; up and down scroll it. */
@Composable
private fun OverviewPanel(biography: String?, modifier: Modifier = Modifier) {
    if (biography.isNullOrBlank()) return
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    var isFocused by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { focusRequester.requestFocusAfterFrames() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.45f), PanelShape)
            .border(1.dp, if (isFocused) Color.White.copy(alpha = 0.5f) else PanelEdge, PanelShape)
            .focusRequester(focusRequester)
            .onFocusChanged { isFocused = it.isFocused }
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val step = when (event.key) {
                    Key.DirectionDown -> if (scrollState.value < scrollState.maxValue) 160f else 0f
                    Key.DirectionUp -> if (scrollState.value > 0) -160f else 0f
                    else -> 0f
                }
                if (step != 0f) coroutineScope.launch { scrollState.animateScrollBy(step) }
                step != 0f
            }
            .focusable()
            .padding(20.dp)
    ) {
        Text(
            text = biography,
            style = MaterialTheme.typography.bodyMedium.copy(
                lineHeight = 22.sp,
                textDirection = biography.contentTextDirection()
            ),
            color = NuvioTheme.colors.TextSecondary,
            modifier = Modifier.verticalScroll(scrollState)
        )
    }
}

/** The episodes of the focused series this person is in; shown where the biography sits. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SeriesAppearance(
    series: MetaPreview,
    tvAppearances: Map<String, TvAppearance?>
) {
    val appearance = tvAppearances[series.id]
    val seasonFormat = stringResource(R.string.episodes_season)
    val role = appearance?.characters?.joinToString(", ").orEmpty()
    Text(
        text = stringResource(R.string.cast_detail_in_series, series.name),
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = NuvioTheme.colors.TextPrimary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
    if (role.isNotBlank()) {
        Text(
            text = role,
            style = MaterialTheme.typography.bodySmall,
            color = NuvioTheme.colors.TextTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
    val summary = when {
        appearance != null -> formatTvAppearance(appearance) { seasonFormat.format(it) }
            .ifEmpty { stringResource(R.string.cast_detail_no_episodes) }
        series.id in tvAppearances -> stringResource(R.string.cast_detail_episodes_unavailable)
        else -> stringResource(R.string.cast_detail_loading_episodes)
    }
    Text(
        text = summary,
        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
        color = NuvioTheme.colors.TextSecondary,
        maxLines = 10,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun FilmographyGrid(
    credits: List<MetaPreview>,
    asList: Boolean,
    cornerRadius: Dp,
    firstItemFocusRequester: FocusRequester,
    hasRequestedInitialFocus: androidx.compose.runtime.MutableState<Boolean>,
    restoreItemId: String?,
    restoreFocusToken: Int,
    onRestoreFocusHandled: () -> Unit,
    onItemClick: (MetaPreview) -> Unit,
    onItemLongPress: (MetaPreview) -> Unit,
    onItemFocused: (MetaPreview) -> Unit,
    isItemWatched: (MetaPreview) -> Boolean
) {
    val restoreFocusRequester = remember { FocusRequester() }
    var restorePending by remember { mutableStateOf(false) }
    val gridState = rememberLazyGridState()

    LaunchedEffect(restoreFocusToken) {
        if (restoreFocusToken <= 0 || restoreItemId == null) {
            restorePending = false
            return@LaunchedEffect
        }
        val targetIndex = credits.indexOfFirst { it.id == restoreItemId }
        if (targetIndex < 0) {
            restorePending = false
            onRestoreFocusHandled()
            return@LaunchedEffect
        }
        restorePending = true
        if (gridState.layoutInfo.visibleItemsInfo.none { it.index == targetIndex }) {
            gridState.scrollToItem(targetIndex)
        }
        restoreFocusRequester.requestFocusAfterFrames()
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(if (asList) 1 else 4),
        state = gridState,
        modifier = Modifier
            .fillMaxSize()
            .focusRestorer { if (restorePending) restoreFocusRequester else firstItemFocusRequester },
        // Room for the focus ring, which is drawn outside the card.
        contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 32.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(if (asList) 6.dp else 14.dp)
    ) {
        itemsIndexed(
            items = credits,
            key = { _, item -> item.id + item.name }
        ) { index, item ->
            val isRestoreTarget = item.id == restoreItemId
            val isFirstItem = index == 0
            val requester = when {
                isRestoreTarget -> restoreFocusRequester
                isFirstItem -> firstItemFocusRequester
                else -> null
            }
            CreditCard(
                item = item,
                asList = asList,
                cornerRadius = cornerRadius,
                isWatched = isItemWatched(item),
                onClick = { onItemClick(item) },
                onLongClick = { onItemLongPress(item) },
                modifier = Modifier
                    .then(if (requester != null) Modifier.focusRequester(requester) else Modifier)
                    .onFocusChanged {
                        if (it.isFocused) {
                            onItemFocused(item)
                            if (isRestoreTarget && restoreFocusToken > 0) {
                                onRestoreFocusHandled()
                                restorePending = false
                            }
                        }
                    }
                    .then(
                        if (isFirstItem) {
                            Modifier.onGloballyPositioned {
                                if (!hasRequestedInitialFocus.value) {
                                    hasRequestedInitialFocus.value = true
                                    runCatching { firstItemFocusRequester.requestFocus() }
                                }
                            }
                        } else {
                            Modifier
                        }
                    )
            )
        }
    }
}

/** Artwork with title, year, kind and rating: a tile in the grid, a line in the list. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun CreditCard(
    item: MetaPreview,
    asList: Boolean,
    cornerRadius: Dp,
    isWatched: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(cornerRadius)
    val kind = stringResource(if (item.apiType == "movie") R.string.type_movie else R.string.type_series)
    val subtitle = listOfNotNull(item.releaseInfo?.takeIf { it.isNotBlank() }, kind).joinToString(" • ")
    val rating = item.imdbRating?.takeIf { it > 0f }?.let { String.format(Locale.getDefault(), "%.1f", it) }

    @Composable
    fun Artwork(artworkModifier: Modifier) {
        Box(modifier = artworkModifier.clip(shape).background(NuvioTheme.colors.SurfaceVariant)) {
            if (!item.poster.isNullOrBlank()) {
                AsyncImage(
                    model = item.poster,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (isWatched) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .background(Color.Black.copy(alpha = 0.7f), PillShape)
                        .padding(3.dp)
                        .size(12.dp)
                )
            }
        }
    }

    @Composable
    fun Labels(labelModifier: Modifier) {
        Row(modifier = labelModifier, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = NuvioTheme.colors.TextPrimary,
                    maxLines = if (asList) 1 else 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = NuvioTheme.colors.TextTertiary,
                    maxLines = 1
                )
            }
            if (rating != null) {
                Row(
                    modifier = Modifier
                        .padding(start = 4.dp)
                        .background(Color(0xFF3A2E17), PillShape)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = Color(0xFFFFD36B),
                        modifier = Modifier.size(10.dp)
                    )
                    Text(text = rating, style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
            }
        }
    }

    val border = CardDefaults.border(
        focusedBorder = Border(NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs), shape = shape)
    )
    val colors = CardDefaults.colors(
        containerColor = Color.Transparent,
        focusedContainerColor = if (asList) Color.White.copy(alpha = 0.10f) else Color.Transparent
    )

    if (asList) {
        Card(
            onClick = onClick,
            onLongClick = onLongClick,
            modifier = modifier.fillMaxWidth(),
            shape = CardDefaults.shape(shape),
            colors = colors,
            border = border,
            scale = CardDefaults.scale(focusedScale = 1f, pressedScale = 1f)
        ) {
            Row(modifier = Modifier.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Artwork(Modifier.size(56.dp))
                Labels(Modifier.weight(1f).padding(start = 12.dp, end = 6.dp))
            }
        }
    } else {
        Column {
            Card(
                onClick = onClick,
                onLongClick = onLongClick,
                modifier = modifier.fillMaxWidth().aspectRatio(1f),
                shape = CardDefaults.shape(shape),
                colors = colors,
                border = border,
                scale = CardDefaults.scale(focusedScale = 1.04f, pressedScale = 1f)
            ) {
                Artwork(Modifier.fillMaxSize())
            }
            Labels(Modifier.fillMaxWidth().padding(top = 6.dp))
        }
    }
}

// ─── Loading / Error States ───

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun CastDetailSkeleton(personName: String) {
    val shimmerBrush = rememberShimmerBrush()

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(NuvioTheme.colors.Background)
            .padding(start = 36.dp, end = 32.dp, top = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Column(
            modifier = Modifier.width(SidebarWidth),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(92.dp).clip(RoundedCornerShape(20.dp)).background(shimmerBrush))
                Text(
                    text = personName,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = NuvioTheme.colors.TextPrimary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 16.dp)
                )
            }
            Box(modifier = Modifier.fillMaxWidth().height(90.dp).clip(PanelShape).background(shimmerBrush))
            Box(modifier = Modifier.fillMaxWidth().height(220.dp).clip(PanelShape).background(shimmerBrush))
        }
        Column(modifier = Modifier.weight(1f)) {
            Spacer(modifier = Modifier.height(48.dp))
            Box(modifier = Modifier.width(220.dp).height(36.dp).clip(PillShape).background(shimmerBrush))
            Spacer(modifier = Modifier.height(64.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                repeat(4) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(PosterCardDefaults.Style.cornerRadius))
                            .background(shimmerBrush)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun CastDetailError(
    message: String,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NuvioTheme.colors.Background),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(R.string.cast_detail_error),
                style = MaterialTheme.typography.titleLarge,
                color = NuvioTheme.colors.TextPrimary
            )
            Spacer(modifier = Modifier.height(NuvioTheme.spacing.sm))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = NuvioTheme.colors.TextSecondary
            )
            Spacer(modifier = Modifier.height(NuvioTheme.spacing.xl))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.colors(
                    containerColor = NuvioTheme.colors.Secondary,
                    contentColor = NuvioTheme.colors.OnSecondary,
                    focusedContainerColor = NuvioTheme.colors.SecondaryVariant,
                    focusedContentColor = NuvioTheme.colors.OnSecondaryVariant
                )
            ) {
                Text(stringResource(R.string.cast_detail_retry))
            }
        }
    }
}

// ─── Utility ───

private fun calculateAge(birthday: String, deathday: String?): Int? {
    val birth = parseDateFlexible(birthday) ?: return null
    val end = deathday?.let { parseDateFlexible(it) } ?: Date()

    val birthCal = Calendar.getInstance().apply { time = birth }
    val endCal = Calendar.getInstance().apply { time = end }

    var age = endCal.get(Calendar.YEAR) - birthCal.get(Calendar.YEAR)
    val endMonth = endCal.get(Calendar.MONTH)
    val birthMonth = birthCal.get(Calendar.MONTH)
    val endDay = endCal.get(Calendar.DAY_OF_MONTH)
    val birthDay = birthCal.get(Calendar.DAY_OF_MONTH)

    if (endMonth < birthMonth || (endMonth == birthMonth && endDay < birthDay)) {
        age--
    }
    return age.takeIf { it >= 0 }
}

private fun parseDateFlexible(date: String?): Date? {
    val raw = date?.trim()?.takeIf { it.isNotBlank() } ?: return null
    val patterns = arrayOf("yyyy-MM-dd", "dd-MM-yyyy")
    for (pattern in patterns) {
        try {
            val sdf = SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }
            return sdf.parse(raw)
        } catch (_: Exception) {
            // try next
        }
    }
    return null
}

private fun formatDateForDisplay(date: String?): String? {
    val parsed = parseDateFlexible(date) ?: return null
    return try {
        val locale = Locale.getDefault()
        SimpleDateFormat(android.text.format.DateFormat.getBestDateTimePattern(locale, "dMMMy"), locale).format(parsed)
    } catch (_: Exception) {
        null
    }
}
