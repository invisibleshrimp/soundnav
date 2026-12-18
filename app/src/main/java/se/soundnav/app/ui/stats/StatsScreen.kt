package se.soundnav.app.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.DayOfWeek
import java.time.LocalDate
import se.soundnav.app.AppContainer
import se.soundnav.app.R
import se.soundnav.app.data.audiobookshelf.AbsListeningItemStat
import se.soundnav.app.data.audiobookshelf.AbsListeningSessionStat
import se.soundnav.app.data.local.LocalListeningItemStat
import se.soundnav.app.data.local.LocalListeningSessionStat
import se.soundnav.app.data.network.model.Album
import se.soundnav.app.ui.common.ReportScrollToTop
import se.soundnav.app.ui.player.LocalMiniPlayerOverlap
import se.soundnav.app.ui.theme.SoundnavPurpleLight
import se.soundnav.app.ui.theme.statsChartPalette

private data class RecentListeningDay(
    val dayOfWeek: DayOfWeek,
    val date: LocalDate,
    val seconds: Long,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    container: AppContainer,
    viewModel: StatsViewModel = viewModel(factory = StatsViewModelFactory(container)),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val pullRefreshState = rememberPullToRefreshState()
    val miniPlayerOverlap = LocalMiniPlayerOverlap.current
    val bottomContentPadding = 24.dp + miniPlayerOverlap
    ReportScrollToTop(listState = listState)
    // Source filter pills: all enabled sources, or just one of them.
    var sourceFilter by rememberSaveable { mutableStateOf(StatsSourceFilter.ALL) }
    val enabledSources = buildList {
        if (uiState.showSoundnavStats) add(StatsSourceFilter.SOUNDNAV)
        if (uiState.showAudiobookStats) add(StatsSourceFilter.AUDIOBOOKS)
        if (uiState.showMusicStats) add(StatsSourceFilter.MUSIC)
    }
    val activeFilter = sourceFilter.takeIf { it == StatsSourceFilter.ALL || it in enabledSources }
        ?: StatsSourceFilter.ALL
    val showSoundnavSection = uiState.showSoundnavStats &&
        (activeFilter == StatsSourceFilter.ALL || activeFilter == StatsSourceFilter.SOUNDNAV)
    val showAudiobookSection = uiState.showAudiobookStats &&
        (activeFilter == StatsSourceFilter.ALL || activeFilter == StatsSourceFilter.AUDIOBOOKS)
    val showMusicSection = uiState.showMusicStats &&
        (activeFilter == StatsSourceFilter.ALL || activeFilter == StatsSourceFilter.MUSIC)

    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = { viewModel.refresh() },
        state = pullRefreshState,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = pullRefreshState,
                isRefreshing = uiState.isRefreshing,
                containerColor = MaterialTheme.colorScheme.surface,
                color = SoundnavPurpleLight,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        },
        modifier = Modifier.fillMaxSize(),
    ) {
        when {
            uiState.isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SoundnavPurpleLight)
                }
            }
            !uiState.showAudiobookStats && !uiState.showMusicStats && !uiState.showSoundnavStats -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    StatsHintCard(stringResource(R.string.stats_sections_disabled))
                }
            }
            else -> {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp,
                        bottom = bottomContentPadding,
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item {
                        Text(
                            text = stringResource(R.string.stats_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    if (enabledSources.size > 1) {
                        item(key = "stats-source-filter") {
                            StatsSourcePills(
                                sources = enabledSources,
                                selected = activeFilter,
                                onSelected = { sourceFilter = it },
                            )
                        }
                    }

                    if (showSoundnavSection) {
                        item {
                            StatsSectionHeader(stringResource(R.string.stats_section_soundnav))
                        }
                        val local = uiState.soundnavStats
                        when {
                            local == null ||
                                (
                                    local.totalTimeSeconds <= 0L &&
                                        local.topItems.isEmpty() &&
                                        local.recentSessions.isEmpty()
                                    ) -> {
                                item {
                                    StatsHintCard(stringResource(R.string.stats_soundnav_empty))
                                }
                            }
                            else -> {
                                item {
                                    StatsHintCard(stringResource(R.string.stats_soundnav_hint))
                                }
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        StatsMetricCard(
                                            label = stringResource(R.string.stats_total_time),
                                            value = formatListeningDuration(local.totalTimeSeconds),
                                            modifier = Modifier.weight(1f),
                                        )
                                        StatsMetricCard(
                                            label = stringResource(R.string.stats_today),
                                            value = formatListeningDuration(local.todaySeconds),
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                                item {
                                    StatsPanel(title = stringResource(R.string.stats_last_7_days)) {
                                        val recentDays = buildRecentListeningDays(local.daysSeconds)
                                        val max = recentDays.maxOf { it.seconds }.coerceAtLeast(1L)
                                        recentDays.forEach { day ->
                                            DayOfWeekBar(
                                                day = localizedRecentDayLabel(day),
                                                seconds = day.seconds,
                                                fraction = day.seconds.toFloat() / max.toFloat(),
                                            )
                                        }
                                    }
                                }
                                if (local.hourOfDayMedianSeconds.any { it > 0L }) {
                                    item {
                                        StatsPanel(title = stringResource(R.string.stats_listening_hours)) {
                                            Text(
                                                text = stringResource(R.string.stats_listening_hours_hint),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            HourOfDayColumnChart(
                                                hourSeconds = local.hourOfDayMedianSeconds,
                                            )
                                        }
                                    }
                                }
                                if (local.topItems.isNotEmpty()) {
                                    item {
                                        StatsPanel(title = stringResource(R.string.stats_top_titles)) {
                                            local.topItems.take(8).forEach { item ->
                                                LocalListeningItemRow(item)
                                            }
                                        }
                                    }
                                }
                                if (local.recentSessions.isNotEmpty()) {
                                    item {
                                        StatsPanel(title = stringResource(R.string.stats_recent_sessions)) {
                                            local.recentSessions.take(8).forEach { session ->
                                                LocalSessionRow(session)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (showAudiobookSection) {
                        item {
                            StatsSectionHeader(stringResource(R.string.stats_section_audiobooks))
                        }
                        when {
                            !uiState.audiobookConfigured -> {
                                item {
                                    StatsHintCard(stringResource(R.string.stats_audiobooks_not_configured))
                                }
                            }
                            uiState.audiobookError != null -> {
                                item {
                                    StatsHintCard(uiState.audiobookError.orEmpty())
                                }
                            }
                            uiState.audiobookStats != null -> {
                                val abs = uiState.audiobookStats!!
                                val recentDays = buildRecentListeningDays(
                                    daysSeconds = abs.daysSeconds,
                                    todaySeconds = abs.todaySeconds,
                                )
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        StatsMetricCard(
                                            label = stringResource(R.string.stats_total_time),
                                            value = formatListeningDuration(abs.totalTimeSeconds),
                                            modifier = Modifier.weight(1f),
                                        )
                                        StatsMetricCard(
                                            label = stringResource(R.string.stats_today),
                                            value = formatListeningDuration(abs.todaySeconds),
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                                item {
                                    StatsPanel(title = stringResource(R.string.stats_last_7_days)) {
                                        val max = recentDays.maxOf { it.seconds }.coerceAtLeast(1L)
                                        recentDays.forEach { day ->
                                            DayOfWeekBar(
                                                day = localizedRecentDayLabel(day),
                                                seconds = day.seconds,
                                                fraction = day.seconds.toFloat() / max.toFloat(),
                                            )
                                        }
                                    }
                                }
                                if (abs.topItems.isNotEmpty()) {
                                    item {
                                        StatsPanel(title = stringResource(R.string.stats_top_titles)) {
                                            abs.topItems.take(8).forEach { item ->
                                                ListeningItemRow(item)
                                            }
                                        }
                                    }
                                }
                                if (uiState.showRecentSessions && abs.recentSessions.isNotEmpty()) {
                                    item {
                                        StatsPanel(title = stringResource(R.string.stats_recent_sessions)) {
                                            abs.recentSessions.take(8).forEach { session ->
                                                RecentSessionRow(session)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (showMusicSection) {
                        item {
                            StatsSectionHeader(stringResource(R.string.stats_section_music))
                        }
                        when {
                            !uiState.musicConfigured -> {
                                item {
                                    StatsHintCard(stringResource(R.string.stats_music_not_configured))
                                }
                            }
                            uiState.musicError != null -> {
                                item {
                                    StatsHintCard(uiState.musicError.orEmpty())
                                }
                            }
                            uiState.musicStats != null -> {
                                val music = uiState.musicStats!!
                                item {
                                    StatsHintCard(stringResource(R.string.stats_music_limited_hint))
                                }
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        StatsMetricCard(
                                            label = stringResource(R.string.stats_starred_songs),
                                            value = music.starredSongCount.toString(),
                                            modifier = Modifier.weight(1f),
                                        )
                                        StatsMetricCard(
                                            label = stringResource(R.string.stats_starred_albums),
                                            value = music.starredAlbumCount.toString(),
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                                if (music.mostPlayedAlbums.isNotEmpty()) {
                                    item {
                                        StatsPanel(title = stringResource(R.string.stats_most_played_albums)) {
                                            music.mostPlayedAlbums.forEach { album ->
                                                AlbumStatRow(album)
                                            }
                                        }
                                    }
                                }
                                if (music.recentlyPlayedAlbums.isNotEmpty()) {
                                    item {
                                        StatsPanel(title = stringResource(R.string.stats_recently_played_albums)) {
                                            music.recentlyPlayedAlbums.forEach { album ->
                                                AlbumStatRow(album, showPlayCount = false)
                                            }
                                        }
                                    }
                                }
                                if (
                                    music.mostPlayedAlbums.isEmpty() &&
                                    music.recentlyPlayedAlbums.isEmpty() &&
                                    music.starredSongCount == 0 &&
                                    music.starredAlbumCount == 0
                                ) {
                                    item {
                                        StatsHintCard(stringResource(R.string.stats_music_empty))
                                    }
                                }
                            }
                        }
                    }

                }
            }
        }
    }
}

/** Which statistics source(s) the Stats page shows. */
private enum class StatsSourceFilter { ALL, SOUNDNAV, AUDIOBOOKS, MUSIC }

@Composable
private fun StatsSourcePills(
    sources: List<StatsSourceFilter>,
    selected: StatsSourceFilter,
    onSelected: (StatsSourceFilter) -> Unit,
) {
    val options = listOf(StatsSourceFilter.ALL) + sources
    androidx.compose.foundation.lazy.LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        items(options.size) { index ->
            val option = options[index]
            se.soundnav.app.ui.common.FilterSelectionPill(
                label = stringResource(
                    when (option) {
                        StatsSourceFilter.ALL -> R.string.library_source_all
                        StatsSourceFilter.SOUNDNAV -> R.string.stats_section_soundnav
                        StatsSourceFilter.AUDIOBOOKS -> R.string.settings_title_audiobooks
                        StatsSourceFilter.MUSIC -> R.string.settings_title_music
                    },
                ),
                selected = option == selected,
                onClick = { onSelected(option) },
            )
        }
    }
}

@Composable
private fun StatsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(top = 4.dp),
    )
}

@Composable
private fun StatsMetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .padding(horizontal = 14.dp, vertical = 14.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun StatsPanel(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        content()
    }
}

@Composable
private fun StatsHintCard(message: String) {
    Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .padding(14.dp),
    )
}

@Composable
private fun DayOfWeekBar(
    day: String,
    seconds: Long,
    fraction: Float,
) {
    val chartPalette = statsChartPalette()
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = day,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = formatListeningDuration(seconds),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(chartPalette.peakFill),
            )
        }
    }
}

@Composable
private fun HourOfDayColumnChart(
    hourSeconds: List<Long>,
    modifier: Modifier = Modifier,
) {
    val values = remember(hourSeconds) {
        (0 until 24).map { hour -> hourSeconds.getOrElse(hour) { 0L } }
    }
    val maxSeconds = values.maxOrNull()?.coerceAtLeast(1L) ?: 1L
    val peakHour = values.indices.maxByOrNull { values[it] } ?: 0
    val chartHeight = 96.dp
    val chartPalette = statsChartPalette()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            values.forEachIndexed { hour, seconds ->
                val fraction = (seconds.toFloat() / maxSeconds.toFloat()).coerceIn(0f, 1f)
                val barHeight = (chartHeight.value * fraction).dp.coerceAtLeast(
                    if (seconds > 0L) 3.dp else 0.dp,
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = chartHeight),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(barHeight)
                            .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                            .background(
                                if (hour == peakHour && seconds > 0L) {
                                    chartPalette.peakFill
                                } else {
                                    chartPalette.fill
                                },
                            ),
                    )
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf(0, 6, 12, 18, 23).forEachIndexed { index, hour ->
                if (index > 0) Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "%02d".format(hour),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
        if (values[peakHour] > 0L) {
            Text(
                text = stringResource(
                    R.string.stats_listening_hours_peak,
                    "%02d:00".format(peakHour),
                    formatListeningDuration(values[peakHour]),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LocalListeningItemRow(item: LocalListeningItemStat) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            item.subtitle?.takeIf { it.isNotBlank() }?.let { subtitle ->
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = formatListeningDuration(item.timeListeningSeconds),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LocalSessionRow(session: LocalListeningSessionStat) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = session.title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitle = listOfNotNull(
                session.subtitle?.takeIf { it.isNotBlank() },
                session.date,
            ).joinToString(" · ")
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = formatListeningDuration(session.timeListeningSeconds),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ListeningItemRow(item: AbsListeningItemStat) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            item.author?.takeIf { it.isNotBlank() }?.let { author ->
                Text(
                    text = author,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = formatListeningDuration(item.timeListeningSeconds),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RecentSessionRow(session: AbsListeningSessionStat) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = session.title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitle = listOfNotNull(
                session.author?.takeIf { it.isNotBlank() },
                session.date,
                session.mediaPlayer?.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = formatListeningDuration(session.timeListeningSeconds),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AlbumStatRow(album: Album, showPlayCount: Boolean = true) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = album.displayTitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            album.artist?.takeIf { it.isNotBlank() }?.let { artist ->
                Text(
                    text = artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (showPlayCount && album.playCount > 0) {
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.stats_play_count, album.playCount),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun localizedWeekday(day: DayOfWeek): String {
    val res = when (day) {
        DayOfWeek.MONDAY -> R.string.stats_weekday_monday
        DayOfWeek.TUESDAY -> R.string.stats_weekday_tuesday
        DayOfWeek.WEDNESDAY -> R.string.stats_weekday_wednesday
        DayOfWeek.THURSDAY -> R.string.stats_weekday_thursday
        DayOfWeek.FRIDAY -> R.string.stats_weekday_friday
        DayOfWeek.SATURDAY -> R.string.stats_weekday_saturday
        DayOfWeek.SUNDAY -> R.string.stats_weekday_sunday
    }
    return stringResource(res)
}

@Composable
private fun localizedRecentDayLabel(day: RecentListeningDay): String {
    val weekday = localizedWeekday(day.dayOfWeek)
    val dateLabel = day.date.format(
        java.time.format.DateTimeFormatter.ofPattern("d MMM"),
    )
    return "$weekday · $dateLabel"
}

/** Last 7 calendar days ending today, matching Audiobookshelf's daily listening chart. */
private fun buildRecentListeningDays(
    daysSeconds: Map<String, Long>,
    todaySeconds: Long = 0L,
): List<RecentListeningDay> {
    val today = LocalDate.now()
    return (6 downTo 0).map { offset ->
        val date = today.minusDays(offset.toLong())
        var seconds = daysSeconds[date.toString()] ?: 0L
        if (offset == 0 && todaySeconds > seconds) {
            seconds = todaySeconds
        }
        RecentListeningDay(
            dayOfWeek = date.dayOfWeek,
            date = date,
            seconds = seconds,
        )
    }
}

private fun formatListeningDuration(totalSeconds: Long): String {
    val seconds = totalSeconds.coerceAtLeast(0L)
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    return when {
        hours > 0 -> "${hours}h ${minutes}m"
        minutes > 0 -> "${minutes}m"
        else -> "${seconds}s"
    }
}
