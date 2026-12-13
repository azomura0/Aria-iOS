package ru.muz.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import java.time.LocalDate
import kotlinx.coroutines.launch
import ru.muz.download.TrackTransfer
import ru.muz.stats.ListeningStats
import ru.muz.stats.ListeningStatsSnapshot
import ru.muz.stats.TrackStat

@Composable
internal fun StatisticsScreen(
    stats: ListeningStatsSnapshot,
    padding: PaddingValues,
    source: ListeningStats? = null,
    onPlayTracks: (List<TrackStat>, Int) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navigation: (@Composable () -> Unit)? = if (LocalNavMenu.current != null) { { NavMenuButton() } } else null
    SharedStatisticsScreen(
        stats, padding, source, onPlayTracks, navigation,
        artwork = { url, modifier, radius -> Artwork(url, modifier, radius) },
        onExport = { json -> scope.launch {
            TrackTransfer.shareExport(context, "Aria статистика ${LocalDate.now()}.json",
                "application/json", json.toByteArray(), "Сохранить статистику")
        } },
        shareContent = { data, dismiss -> StatsShareDialog(data, dismiss) },
    )
}
