package ru.muz.ios

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.VisualTransformation
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.muz.auth.TokenInput
import ru.muz.lyrics.Lyrics
import ru.muz.lyrics.romanized
import ru.muz.ui.SharedScreenHeader
import ru.muz.ui.SharedSectionTitle
import ru.muz.ui.staticScheme
import ru.muz.ui.sharedHomeSections
import ru.muz.settings.*
import ru.muz.stats.*
import ru.muz.player.PlayerState
import ru.muz.player.RepeatMode
import ru.muz.ui.*
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.isSystemInDarkTheme
import kotlinx.serialization.json.Json
import platform.UIKit.UIPasteboard
import platform.Foundation.NSUserDefaults
import kotlin.time.TimeSource

private enum class Page(val title: String, val tab: AppTab) {
    Home("Главная", AppTab.HOME), Library("Коллекция", AppTab.LIBRARY),
    Search("Поиск", AppTab.SEARCH), Stats("Статистика", AppTab.STATS),
    AriaWave("Волна Aria", AppTab.ARIA_WAVE);

    fun icon(active: Boolean) = when (this) {
        Home -> if (active) Icons.Rounded.Home else Icons.Outlined.Home
        Library -> if (active) Icons.Rounded.LibraryMusic else Icons.Outlined.LibraryMusic
        Search -> if (active) Icons.Rounded.Search else Icons.Outlined.Search
        Stats -> if (active) Icons.Rounded.BarChart else Icons.Outlined.BarChart
        AriaWave -> Icons.Rounded.GraphicEq
    }
}
private val preferencesJson = Json { ignoreUnknownKeys = true }
private const val settingsKey = "aria.settings"
private fun loadSettings(): AppSettings = NSUserDefaults.standardUserDefaults.stringForKey(settingsKey)?.let {
    runCatching { preferencesJson.decodeFromString<AppSettings>(it) }.getOrNull()
} ?: AppSettings()

@Composable
internal fun Aria(platform: Platform) {
    var token by remember { mutableStateOf(platform.readToken().orEmpty()) }
    var settings by remember { mutableStateOf(loadSettings()) }
    fun saveSettings(value: AppSettings) {
        settings = value
        NSUserDefaults.standardUserDefaults.setObject(preferencesJson.encodeToString(value), forKey = settingsKey)
    }
    val dark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        else -> true
    }
    val accent = when (settings.accentStyle) {
        AccentStyle.YELLOW -> 0xFFFFD33D.toInt()
        AccentStyle.ORANGE -> 0xFFFF8A3D.toInt()
        AccentStyle.PINK -> 0xFFFF6B9E.toInt()
        AccentStyle.BLUE -> 0xFF77B8FF.toInt()
        AccentStyle.GREEN -> 0xFF73DC8C.toInt()
        AccentStyle.CUSTOM -> settings.customAccent
    }
    val scheme = remember(dark, accent, settings.themeMode) {
        staticScheme(accent, dark).let {
            if (settings.themeMode == ThemeMode.AMOLED) it.copy(background = Color.Black, surface = Color.Black)
            else it
        }
    }
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(
            LocalPlayerDesign provides settings,
            LocalAppStyle provides settings.appStyle,
            LocalSeekStyle provides settings.seekStyle,
            LocalPlayShape provides settings.playShape,
            LocalReduceMotion provides settings.reduceMotion,
            LocalAnimateLoading provides settings.animateLoading,
            LocalPlayerTransitions provides settings.animatePlayerTransitions,
            LocalCornerRadiusScale provides settings.cornerRadiusPercent / 100f,
            LocalAriaLanguage provides settings.language,
        ) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                if (token.isEmpty()) {
                    Login(platform, settings, ::saveSettings) { token = it }
                } else {
                    val api = remember(token) { MusicApi(token, platform) }
                    Music(api, platform, settings, ::saveSettings) {
                        if (platform.writeToken("")) {
                            platform.stopAudio()
                            token = ""
                            true
                        } else false
                    }
                }
            }
        }
    }
}

@Composable
private fun Login(platform: Platform, settings: AppSettings, onSettings: (AppSettings) -> Unit, onLogin: (String) -> Unit) {
    var message by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    fun connect(extracted: String) {
        if (loading) return
        if (!TokenInput.looksValid(extracted)) {
            message = "Вставьте токен или адрес страницы после входа."
            return
        }
        scope.launch {
            loading = true
            message = ""
            try {
                MusicApi(extracted, platform).account()
                if (!platform.writeToken(extracted)) error("Не удалось сохранить токен в Keychain")
                onLogin(extracted)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                message = error.displayMessage()
            } finally {
                loading = false
            }
        }
    }
    SharedLoginScreen(
        busy = loading,
        message = message,
        onConnect = ::connect,
        language = if (settings.language == "en") "en" else "ru",
        onLanguage = { onSettings(settings.copy(language = it)) },
        open = { uriHandler.openUri(it) },
        clipboard = { UIPasteboard.generalPasteboard.string },
        logo = { LoginArtwork(it) },
        loading = { MuzLoadingIndicator(it, color = MaterialTheme.colorScheme.onPrimary) },
    )
}

@Composable
private fun Music(api: MusicApi, platform: Platform, settings: AppSettings, onSettings: (AppSettings) -> Unit, signOut: () -> Boolean) {
    var page by remember { mutableStateOf(Page.entries.firstOrNull { it.tab == settings.startTab && it.tab in settings.tabs } ?: Page.Home) }
    val tabs = settings.tabs.mapNotNull { tab -> Page.entries.firstOrNull { it.tab == tab } }.ifEmpty { listOf(Page.Home) }
    val scope = rememberCoroutineScope()
    var statistics by remember { mutableStateOf<ListeningStats?>(null) }
    var statSnapshot by remember { mutableStateOf(ListeningStatsSnapshot()) }
    var repeatMode by remember { mutableStateOf(RepeatMode.OFF) }
    var shuffle by remember { mutableStateOf(false) }
    var queueOpen by remember { mutableStateOf(false) }
    var playerMenu by remember { mutableStateOf(false) }
    var sleepUntil by remember { mutableStateOf<Long?>(null) }
    val playbackClock = remember { TimeSource.Monotonic.markNow() }
    val latestStats by androidx.compose.runtime.rememberUpdatedState(statistics)
    val latestSettings by androidx.compose.runtime.rememberUpdatedState(settings)
    val latestRepeat by androidx.compose.runtime.rememberUpdatedState(repeatMode)
    val latestShuffle by androidx.compose.runtime.rememberUpdatedState(shuffle)
    val latestSleep by androidx.compose.runtime.rememberUpdatedState(sleepUntil)
    val likedIds = remember { androidx.compose.runtime.mutableStateListOf<String>() }

    LaunchedEffect(api) {
        optional { api.account() }?.let { (uid, _) ->
            val store = ListeningStats(IOSStatsStore(uid))
            statistics = store
            statSnapshot = store.snapshot()
        }
    }
    LaunchedEffect(settings.playbackSpeedPercent) {
        platform.setSpeed(settings.playbackSpeedPercent / 100.0)
    }
    var source by remember { mutableStateOf("liked") }
    var searchKind by remember { mutableStateOf("tracks") }
    var searchResults by remember { mutableStateOf(SearchResults()) }
    var accountName by remember { mutableStateOf<String?>(null) }
    var wave by remember { mutableStateOf(emptyList<Track>()) }
    var recent by remember { mutableStateOf(emptyList<Track>()) }
    var chart by remember { mutableStateOf(emptyList<Track>()) }
    var homePlaylists by remember { mutableStateOf(emptyList<Playlist>()) }
    var playerOpen by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    var playlist by remember { mutableStateOf<Playlist?>(null) }
    var selectedAlbum by remember { mutableStateOf<Album?>(null) }
    var selectedArtist by remember { mutableStateOf<Artist?>(null) }
    var artistAlbums by remember { mutableStateOf(emptyList<Album>()) }
    var searchText by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var refresh by remember { mutableStateOf(0) }
    var songs by remember { mutableStateOf(emptyList<Track>()) }
    var playlists by remember { mutableStateOf(emptyList<Playlist>()) }
    var loading by remember { mutableStateOf(false) }
    var listError by remember { mutableStateOf("") }
    var playerError by remember { mutableStateOf("") }
    var queue by remember { mutableStateOf(emptyList<Track>()) }
    var index by remember { mutableStateOf(-1) }
    var playRequest by remember { mutableStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    var position by remember { mutableStateOf(0.0) }
    var showLyrics by remember { mutableStateOf(false) }
    var lyrics by remember { mutableStateOf(Lyrics.EMPTY) }
    var lyricsLoading by remember { mutableStateOf(false) }
    val track = queue.getOrNull(index)

    LaunchedEffect(page, source, playlist, selectedAlbum, selectedArtist, query, searchKind, refresh) {
        songs = emptyList()
        playlists = emptyList()
        listError = ""
        loading = true
        try {
            when (page) {
                Page.Home -> coroutineScope {
                    val account = async { optional { api.account() } }
                    val waveResult = async { optional { api.wave() } }
                    val chartResult = async { optional { api.chart() } }
                    val likes = async { account.await()?.let { optional { api.liked(it.first) } } }
                    val lists = async { account.await()?.let { optional { api.playlists(it.first) } } }
                    accountName = account.await()?.second
                    wave = waveResult.await().orEmpty()
                    chart = chartResult.await().orEmpty()
                    homePlaylists = lists.await().orEmpty()
                    recent = likes.await().orEmpty()
                    likedIds.clear()
                    likedIds.addAll(recent.map { it.id })
                    if (wave.isEmpty() && chart.isEmpty() && recent.isEmpty() && homePlaylists.isEmpty()) {
                        listError = "Не удалось загрузить рекомендации"
                    }
                }
                Page.Library -> {
                    val selected = playlist
                    when {
                        selectedAlbum != null -> songs = api.albumTracks(selectedAlbum!!)
                        selectedArtist != null -> {
                            songs = api.artistTracks(selectedArtist!!)
                            artistAlbums = api.artistAlbums(selectedArtist!!)
                        }
                        selected != null -> songs = api.playlist(selected)
                        source == "playlists" -> playlists = api.playlists(api.account().first)
                        else -> songs = api.liked(api.account().first)
                    }
                }
                Page.Search -> if (query.isNotBlank()) {
                    searchResults = api.search(query)
                    songs = if (searchKind == "tracks") searchResults.tracks else emptyList()
                } else searchResults = SearchResults()
                Page.Stats -> statSnapshot = statistics?.snapshot() ?: ListeningStatsSnapshot()
                Page.AriaWave -> songs = api.wave()
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            listError = error.displayMessage()
        } finally {
            loading = false
        }
    }

    LaunchedEffect(track, playRequest) {
        val current = track ?: return@LaunchedEffect
        platform.stopAudio()
        playerError = ""
        playing = false
        position = 0.0
        try {
            val url = platform.cachedAudioUrl(current.id) ?: api.stream(current)
            platform.loadAudio(url, current.title, current.artist, current.duration)
            var previousPosition = 0.0
            var counted = false
            while (true) {
                delay(120)
                if (platform.playbackFailed()) error("Не удалось воспроизвести трек")
                playing = platform.isPlaying()
                position = platform.position()
                val elapsed = position - previousPosition
                previousPosition = position
                if (!playing && counted) latestStats?.flush()
                if (latestSleep?.let { playbackClock.elapsedNow().inWholeMilliseconds >= it } == true) {
                    sleepUntil = null
                    platform.setPlaying(false)
                }
                val stats = latestStats
                if (!latestSettings.privateSession && stats != null && playing && elapsed > 0 && elapsed < 1.0) {
                    if (!counted) {
                        stats.recordStart(current.id, current.title, current.artist, current.cover)
                        counted = true
                    }
                    stats.addListening((elapsed * 1000).toLong(), current.id, current.title, current.artist)
                }
                if (platform.ended()) {
                    stats?.flush()
                    statSnapshot = stats?.snapshot() ?: ListeningStatsSnapshot()
                    when {
                        latestRepeat == RepeatMode.ONE -> playRequest++
                        latestShuffle && queue.size > 1 -> index = queue.indices.filter { it != index }.random()
                        index < queue.lastIndex -> index++
                        latestRepeat == RepeatMode.ALL -> index = 0
                        else -> continue
                    }
                    break
                }
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            platform.stopAudio()
            playerError = error.displayMessage()
        }
    }

    LaunchedEffect(track, showLyrics, settings.romanizeLyrics) {
        lyrics = Lyrics.EMPTY
        if (!showLyrics || track == null) return@LaunchedEffect
        lyricsLoading = true
        try {
            val loaded = api.lyrics(track)
            lyrics = if (settings.romanizeLyrics) loaded.romanized() else loaded
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            lyrics = Lyrics.EMPTY
        } finally {
            lyricsLoading = false
        }
    }

    fun play(tracks: List<Track>, song: Track?) {
        if (song == null) return
        queue = tracks
        index = tracks.indexOf(song)
        playRequest++
        if (settings.openPlayerOnTrack) {
            playerOpen = true
            showLyrics = settings.showLyricsByDefault
        }
    }
    fun togglePlayback() {
        if (playerError.isNotEmpty() || platform.ended()) playRequest++
        else platform.setPlaying(!playing)
    }
    fun openPlaylist(item: Playlist) {
        page = Page.Library
        playlist = item
        selectedAlbum = null
        selectedArtist = null
        source = "playlists"
    }

    if (settingsOpen) {
        IOSSettingsScreen(
            settings, onSettings, accountName, { settingsOpen = false },
            onExportCollection = {
                scope.launch {
                    try {
                        val tracks = api.liked(api.account().first)
                        platform.shareFile("aria-collection.csv", tracksToCsv(tracks))
                    } catch (error: Exception) {
                        listError = error.displayMessage()
                    }
                }
            },
            onSignOut = {
                settingsOpen = false
                if (!signOut()) listError = "Не удалось удалить токен из Keychain"
            },
        )
        return
    }

    if (playerOpen && track != null) {
        val state = PlayerState(
            mediaId = track.id, title = track.title, artist = track.artist, coverUrl = track.cover,
            positionMs = (position * 1000).toLong(), durationMs = (track.duration * 1000).toLong(),
            isPlaying = playing, shuffle = shuffle, repeat = repeatMode,
            sampledAtMs = playbackClockMs(), playbackSpeed = settings.playbackSpeedPercent / 100f,
        )
        val liked = track.id in likedIds
        Box(Modifier.fillMaxSize()) {
            if (settings.coverColorBackground) {
                MovingCoverBackground(MaterialTheme.colorScheme.primary, 0.62f,
                    pulse = if (settings.pulseBackground && playing) settings.pulseStrength / 100f else 0f, playing = playing)
            }
            Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                UnifiedPlayerHeader(showLyrics, if (sleepUntil != null) "Таймер сна" else null,
                    onBack = { playerOpen = false; showLyrics = false },
                    onMore = { playerMenu = true }, onCancelSleep = { sleepUntil = null })
                if (showLyrics) {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        if (lyricsLoading) CircularProgressIndicator(Modifier.align(Alignment.Center))
                        else ru.muz.lyrics.LyricsScreen(
                            lyrics, ((position * 1000).toLong() + settings.lyricsOffsetMs).coerceAtLeast(0),
                            onSeek = { platform.seek((it - settings.lyricsOffsetMs).coerceAtLeast(0) / 1000.0) },
                            settings = lyricsSettingsFor(settings), background = Color.Transparent,
                        )
                    }
                } else {
                    fun like() {
                        scope.launch {
                            if (optional { api.setLiked(track.id, !liked); true } == true) {
                                if (liked) likedIds.remove(track.id) else likedIds.add(track.id)
                            }
                        }
                    }
                    SharedCoverLayout(
                        settings, Modifier.weight(1f),
                        details = { SharedPlayerDetailsHeader(track.title, liked, ::like) {
                            ru.muz.ui.Text(track.artist, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } },
                        cover = { coverModifier ->
                            SharedPlayerArtwork(
                                state, settings.playerArtworkPercent, settings.fullPlayerSwipe,
                                onSwipeUp = { queueOpen = true },
                                onSwipeDown = { playerOpen = false; showLyrics = false },
                                modifier = coverModifier,
                                onDoubleTap = if (settings.doubleTapLike) {
                                    { when (settings.doubleTapAction) {
                                        DoubleTapAction.LIKE -> if (!liked) like()
                                        DoubleTapAction.PLAY_PAUSE -> togglePlayback()
                                        DoubleTapAction.NEXT -> if (index < queue.lastIndex) index++
                                    } }
                                } else null,
                                showHeart = settings.doubleTapAction == DoubleTapAction.LIKE,
                                artwork = { url, modifier -> AriaArtwork(url, modifier, 0.dp, 600) },
                                customArtwork = if (settings.deck == ru.muz.settings.Deck.COVER) null else { url, modifier ->
                                    RecordDeck(settings.deck, state, url) { imageUrl, imageModifier ->
                                        AriaArtwork(imageUrl, imageModifier, 0.dp, 600)
                                    }
                                },
                                loading = { MuzLoadingIndicator(it, color = PlayerAccent) },
                            )
                        },
                    )
                }
                if (playerError.isNotEmpty()) Text(playerError, Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.error)
                SharedModernLyricsDock(
                    state, "", ::togglePlayback,
                    onPrevious = { if (index > 0) index-- else platform.seek(0.0) },
                    onNext = { if (index < queue.lastIndex) index++ else if (repeatMode == RepeatMode.ALL) { index = 0; playRequest++ } },
                    onSeek = { platform.seek(it / 1000.0) },
                    onCover = { showLyrics = false }, onQueue = { queueOpen = true },
                    lyricsActive = showLyrics, onLyrics = { showLyrics = true },
                    onShuffle = { shuffle = !shuffle },
                    onRepeat = { repeatMode = RepeatMode.entries[(repeatMode.ordinal + 1) % RepeatMode.entries.size] },
                    accentControls = settings.accentControls,
                )
            }
        }
        if (queueOpen) {
            AriaDialog(
                onDismissRequest = { queueOpen = false }, title = { ru.muz.ui.Text("Очередь") }, scrollable = false,
                text = {
                    LazyColumn(Modifier.height(320.dp)) {
                        itemsIndexed(queue, key = { slot, song -> "$slot:${song.id}" }) { slot, song ->
                            AriaTrackRow(song, index == slot, compact = true) { index = slot; playRequest++; queueOpen = false }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { queueOpen = false }) { ru.muz.ui.Text("Закрыть") } },
            )
        }
        if (playerMenu) {
            AriaDialog(
                onDismissRequest = { playerMenu = false }, title = { ru.muz.ui.Text("Ещё") },
                text = {
                    Column {
                        TextButton(onClick = { playerMenu = false; queueOpen = true }) { ru.muz.ui.Text("Очередь") }
                        TextButton(onClick = {
                            playerMenu = false
                            sleepUntil = playbackClock.elapsedNow().inWholeMilliseconds + 30 * 60 * 1000
                        }) { ru.muz.ui.Text("Таймер сна · 30 мин") }
                        TextButton(onClick = {
                            playerMenu = false
                            platform.shareText("https://music.yandex.ru/track/${track.id}")
                        }) { ru.muz.ui.Text("Поделиться ссылкой") }
                        TextButton(onClick = {
                            val cached = platform.cachedAudioUrl(track.id)
                            if (cached != null) {
                                if (!platform.removeCachedAudio(track.id)) playerError = "Не удалось удалить загруженный трек"
                            } else {
                                scope.launch {
                                    val url = runCatching { api.stream(track) }.getOrNull()
                                    if (url == null || !platform.cacheAudio(track.id, url)) playerError = "Не удалось начать загрузку трека"
                                }
                            }
                            playerMenu = false
                        }) {
                            ru.muz.ui.Text(if (platform.cachedAudioUrl(track.id) == null) "Скачать для офлайн" else "Удалить офлайн-копию")
                        }
                        TextButton(onClick = { onSettings(settings.copy(privateSession = !settings.privateSession)) }) {
                            ru.muz.ui.Text(if (settings.privateSession) "Выключить приватный режим" else "Приватный режим")
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { playerMenu = false }) { ru.muz.ui.Text("Закрыть") } },
            )
        }
    } else {
        Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
            val focus = LocalFocusManager.current
            if (page == Page.Stats) {
                SharedStatisticsScreen(
                    stats = statSnapshot, padding = PaddingValues(), source = statistics,
                    modifier = Modifier.weight(1f),
                    artwork = { url, modifier, radius -> AriaArtwork(url, modifier, radius, 200) },
                    onPlayTracks = { values, slot ->
                        scope.launch {
                            val songs = optional { api.tracks(values.map { it.id }) }.orEmpty()
                            play(songs, songs.firstOrNull { it.id == values.getOrNull(slot)?.id })
                        }
                    },
                    onExport = { platform.shareText(it) },
                    shareContent = { data, close ->
                        AriaDialog(
                            onDismissRequest = close,
                            title = { ru.muz.ui.Text("Поделиться итогами") },
                            text = { ru.muz.ui.Text("Вы слушали " + formatListening(data.listenedMs)) },
                            confirmButton = { TextButton(onClick = {
                                platform.shareStatsCard("Aria · итоги прослушиваний",
                                    "${formatListening(data.listenedMs)}\n${statSnapshot.trackStarts} запусков\n${statSnapshot.uniqueArtists} исполнителей")
                                close()
                            }) { ru.muz.ui.Text("Поделиться") } },
                        )
                    },
                )
            } else LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(top = 20.dp, bottom = 24.dp)) {
                item {
                    val title = when (page) {
                        Page.Home -> "Для вас"
                        Page.Library -> selectedAlbum?.title ?: selectedArtist?.name ?: playlist?.title ?: "Коллекция"
                        Page.Search, Page.Stats, Page.AriaWave -> page.title
                    }
                    val subtitle = when (page) {
                        Page.Home -> accountName
                        Page.Library -> when {
                            selectedAlbum != null -> selectedAlbum?.artist
                            selectedArtist != null -> "Исполнитель · ${artistAlbums.size} альбомов"
                            playlist == null -> "Ваши треки и плейлисты"
                            else -> null
                        }
                        Page.Search, Page.Stats, Page.AriaWave -> null
                    }
                    SharedScreenHeader(title, subtitle) {
                        Row {
                            if (page == Page.Home) IconButton(onClick = { refresh++ }, enabled = !loading) {
                                Icon(Icons.Rounded.Refresh, "Обновить")
                            }
                            IconButton(onClick = { settingsOpen = true }) { Icon(Icons.Rounded.Settings, "Настройки") }
                        }
                    }
                }
                if (page == Page.Library) {
                    item {
                        Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = source == "liked", onClick = { source = "liked"; playlist = null; selectedAlbum = null; selectedArtist = null }, label = { Text("Мне нравится") })
                            FilterChip(selected = source == "playlists", onClick = { source = "playlists"; playlist = null; selectedAlbum = null; selectedArtist = null }, label = { Text("Плейлисты") })
                        }
                    }
                }
                if (page == Page.Search) {
                    item {
                        Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("tracks" to "Треки", "albums" to "Альбомы", "artists" to "Исполнители", "playlists" to "Плейлисты").forEach { (kind, title) ->
                                FilterChip(selected = searchKind == kind, onClick = { searchKind = kind }, label = { Text(title) })
                            }
                        }
                        OutlinedTextField(
                            searchText, { searchText = it },
                            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                            label = { Text("Треки, альбомы, исполнители") },
                            shape = RoundedCornerShape(16.dp),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { query = searchText.trim(); focus.clearFocus() }),
                            trailingIcon = { TextButton(onClick = { query = searchText.trim(); focus.clearFocus() }) { Text("Найти") } },
                        )
                    }
                }
                if (page == Page.AriaWave) {
                    item {
                        Text("Подборка Яндекс Музыки", Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (loading) {
                    item { CircularProgressIndicator(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) }
                }
                if (listError.isNotEmpty()) {
                    item {
                        Column(Modifier.padding(horizontal = 20.dp)) {
                            Text(listError, color = MaterialTheme.colorScheme.error)
                            TextButton(onClick = { refresh++ }) { Text("Повторить") }
                        }
                    }
                }
                if (page == Page.Home) {
                    sharedHomeSections(
                        settings.homeSections, recent, chart, homePlaylists,
                        trackId = { it.id }, playlistId = { "${it.owner}:${it.id}" },
                        translate = { it },
                        wave = { WaveCard(wave.size) { if (wave.isEmpty()) refresh++ else play(wave, wave.first()) } },
                        recentTrack = { _, song -> AriaTrackRow(song, track?.id == song.id, compact = settings.compactLists) { play(recent, song) } },
                        chartTrack = { _, song -> AriaTrackRow(song, track?.id == song.id, compact = settings.compactLists) { play(chart, song) } },
                        playlistCard = { item -> AriaPlaylistCard(item) { openPlaylist(item) } },
                    )
                } else {
                    if (playlists.isNotEmpty()) item {
                        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(playlists, key = { "${it.owner}:${it.id}" }) { item ->
                                AriaPlaylistCard(item) { openPlaylist(item) }
                            }
                        }
                    }
                    if (page == Page.Library && selectedArtist != null && artistAlbums.isNotEmpty()) {
                        item { SharedSectionTitle("Альбомы и синглы") }
                        items(artistAlbums, key = { "artist-album:${it.id}" }) { album ->
                            Row(Modifier.fillMaxWidth().clickable {
                                selectedAlbum = album
                                selectedArtist = null
                                artistAlbums = emptyList()
                            }.padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                AriaArtwork(album.cover, Modifier.size(58.dp), 10.dp, 160)
                                Column(Modifier.padding(start = 14.dp)) {
                                    Text(album.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                                    Text(album.year?.toString() ?: album.artist, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    if (songs.isNotEmpty() && page == Page.Library && playlist == null) item { SharedSectionTitle("Треки") }
                    if (page == Page.Search && searchKind == "albums") {
                        items(searchResults.albums, key = { "album:${it.id}" }) { album ->
                            Row(Modifier.fillMaxWidth().clickable {
                                selectedAlbum = album
                                selectedArtist = null
                                playlist = null
                                source = "album"
                                page = Page.Library
                            }.padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                AriaArtwork(album.cover, Modifier.size(58.dp), 10.dp, 160)
                                Column(Modifier.padding(start = 14.dp)) {
                                    Text(album.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                                    Text(album.artist + (album.year?.let { " · $it" } ?: ""), maxLines = 1,
                                        overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    if (page == Page.Search && searchKind == "artists") {
                        items(searchResults.artists, key = { "artist:${it.id}" }) { artist ->
                            Row(Modifier.fillMaxWidth().clickable {
                                selectedArtist = artist
                                selectedAlbum = null
                                playlist = null
                                source = "artist"
                                page = Page.Library
                            }.padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                AriaArtwork(artist.cover, Modifier.size(58.dp), 29.dp, 160)
                                Text(artist.name, Modifier.padding(start = 14.dp), maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    if (page == Page.Search && searchKind == "playlists") {
                        items(searchResults.playlists, key = { "playlist:${it.owner}:${it.id}" }) { item ->
                            AriaPlaylistCard(item) { openPlaylist(item) }
                        }
                    }
                    items(songs, key = { it.id }) { song ->
                        AriaTrackRow(song, track?.id == song.id, compact = true) { play(songs, song) }
                    }
                    if (!loading && listError.isEmpty() && songs.isEmpty() && playlists.isEmpty() &&
                        (page != Page.Search || query.isNotEmpty())) {
                        item { Text("Здесь пока пусто", Modifier.padding(20.dp)) }
                    }
                }
            }
            if (track != null) {
                AriaMiniPlayer(track, if (settings.showMiniPlayerProgress) position else 0.0, playing, { playerOpen = true }, ::togglePlayback,
                    { index++ }, index < queue.lastIndex)
            }
            SharedAriaTabBar(
                tabs, page,
                onTab = { target ->
                    if (target != page) {
                        page = target
                        source = "liked"
                        playlist = null
                        selectedAlbum = null
                        selectedArtist = null
                    }
                },
                showLabels = settings.showNavigationLabels, haptics = settings.haptics,
                insets = false, reduce = settings.reduceMotion, style = settings.appStyle,
                title = { it.title }, tabIcon = { item, active -> item.icon(active) },
            )
        }
    }
}

private suspend fun <T> optional(block: suspend () -> T): T? = try {
    block()
} catch (error: CancellationException) {
    throw error
} catch (_: Exception) {
    null
}

private fun tracksToCsv(tracks: List<Track>): String = buildString {
    append("Track name,Artist name,Album,Type,Duration,Yandex Music URL\r\n")
    tracks.forEach { track ->
        val durationSeconds = track.duration.toLong().coerceAtLeast(0)
        val duration = "${durationSeconds / 60}:${(durationSeconds % 60).toString().padStart(2, '0')}"
        val album = track.albumId.takeIf { it.isNotBlank() }?.let { "https://music.yandex.ru/album/$it/track/${track.id}" }
            ?: "https://music.yandex.ru/track/${track.id}"
        listOf(track.title, track.artist, track.album.orEmpty(), "Favorite", duration, album).joinTo(this, separator = ",") { csvCell(it) }
        append("\r\n")
    }
}

private fun csvCell(value: String): String {
    val clean = value.replace("\u0000", "")
    return if (clean.any { it == ',' || it == '"' || it == '\n' || it == '\r' } || clean != clean.trim())
        "\"${clean.replace("\"", "\"\"")}\"" else clean
}

private fun Exception.displayMessage(): String =
    (this as? IllegalStateException)?.message ?: "Не удалось загрузить данные. Попробуйте ещё раз."
