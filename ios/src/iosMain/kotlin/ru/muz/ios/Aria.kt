package ru.muz.ios

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.muz.auth.TokenInput
import ru.muz.lyrics.Lyrics

private enum class Page(val title: String, val glyph: String) {
    Home("Главная", "♫"), Library("Коллекция", "♥"), Search("Поиск", "⌕")
}

@Composable
internal fun Aria(platform: Platform) {
    var token by remember { mutableStateOf(platform.readToken().orEmpty()) }
    MaterialTheme(colorScheme = androidx.compose.material3.darkColorScheme(
        primary = Color(0xFFC9AEFF),
        background = Color(0xFF151219),
        surface = Color(0xFF201B26)
    )) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            if (token.isEmpty()) {
                Login(platform) { token = it }
            } else {
                val api = remember(token) { MusicApi(token, platform) }
                Music(api, platform) {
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

@Composable
private fun Login(platform: Platform, onLogin: (String) -> Unit) {
    var input by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("Aria", style = MaterialTheme.typography.displayLarge)
        Text("Неофициальный iOS-форк Aria для Яндекс Музыки")
        TextButton(onClick = { uriHandler.openUri(TokenInput.OAUTH_URL) }) { Text("Открыть вход в Яндекс") }
        OutlinedTextField(
            input, { input = it }, Modifier.fillMaxWidth(),
            label = { Text("Токен OAuth или URL после входа") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation()
        )
        Button(enabled = !loading, onClick = {
            val value = TokenInput.extract(input)
            if (!TokenInput.looksValid(value)) {
                message = "Вставьте токен или адрес страницы после входа."
                return@Button
            }
            scope.launch {
                loading = true
                message = ""
                try {
                    MusicApi(value, platform).account()
                    if (!platform.writeToken(value)) error("Не удалось сохранить токен в Keychain")
                    onLogin(value)
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    message = error.displayMessage()
                } finally {
                    loading = false
                }
            }
        }) { Text(if (loading) "Проверяем…" else "Войти") }
        if (message.isNotEmpty()) Text(message, color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun Music(api: MusicApi, platform: Platform, signOut: () -> Boolean) {
    var page by remember { mutableStateOf(Page.Home) }
    var source by remember { mutableStateOf("wave") }
    var playlist by remember { mutableStateOf<Playlist?>(null) }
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

    LaunchedEffect(page, source, playlist, query, refresh) {
        songs = emptyList()
        playlists = emptyList()
        listError = ""
        loading = true
        try {
            when (page) {
                Page.Home -> songs = if (source == "wave") api.wave() else api.chart()
                Page.Library -> {
                    val selected = playlist
                    when {
                        selected != null -> songs = api.playlist(selected)
                        source == "playlists" -> playlists = api.playlists(api.account().first)
                        else -> songs = api.liked(api.account().first)
                    }
                }
                Page.Search -> if (query.isNotBlank()) songs = api.search(query)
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
            val url = api.stream(current)
            platform.loadAudio(url, current.title, current.artist, current.duration)
            while (true) {
                delay(120)
                if (platform.playbackFailed()) error("Не удалось воспроизвести трек")
                playing = platform.isPlaying()
                position = platform.position()
                if (platform.ended() && index < queue.lastIndex) {
                    index++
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

    LaunchedEffect(track, showLyrics) {
        lyrics = Lyrics.EMPTY
        if (!showLyrics || track == null) return@LaunchedEffect
        lyricsLoading = true
        try {
            lyrics = api.lyrics(track)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            lyrics = Lyrics.EMPTY
        } finally {
            lyricsLoading = false
        }
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Aria", style = MaterialTheme.typography.headlineMedium)
            TextButton(onClick = {
                if (!signOut()) listError = "Не удалось удалить токен из Keychain"
            }) { Text("Выйти") }
        }

        if (showLyrics && track != null) {
            Column(Modifier.weight(1f)) {
                TextButton(onClick = { showLyrics = false }) { Text("Назад") }
                if (lyricsLoading) {
                    CircularProgressIndicator(Modifier.padding(16.dp))
                } else {
                    LyricsView(lyrics, position) { platform.seek(it) }
                }
            }
        } else {
            val focus = LocalFocusManager.current
            when (page) {
                Page.Home -> Row(Modifier.padding(horizontal = 8.dp)) {
                    TextButton(onClick = { source = "wave" }, enabled = source != "wave") { Text("Моя волна") }
                    TextButton(onClick = { source = "chart" }, enabled = source != "chart") { Text("Чарт") }
                }
                Page.Library -> Row(Modifier.padding(horizontal = 8.dp)) {
                    TextButton(onClick = { source = "liked"; playlist = null }) { Text("Мне нравится") }
                    TextButton(onClick = { source = "playlists"; playlist = null }) { Text("Плейлисты") }
                }
                Page.Search -> OutlinedTextField(
                    searchText, { searchText = it },
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    label = { Text("Поиск треков") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        query = searchText.trim()
                        focus.clearFocus()
                    }),
                    trailingIcon = {
                        TextButton(onClick = {
                            query = searchText.trim()
                            focus.clearFocus()
                        }) { Text("Найти") }
                    }
                )
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                    listError.isNotEmpty() -> Column(Modifier.align(Alignment.Center).padding(20.dp)) {
                        Text(listError, color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = { refresh++ }) { Text("Повторить") }
                    }
                    else -> LazyColumn(Modifier.fillMaxSize()) {
                        playlist?.let { selected ->
                            item { Text(selected.title, Modifier.padding(16.dp), style = MaterialTheme.typography.titleLarge) }
                        }
                        items(playlists, key = { "playlist:${it.owner}:${it.id}" }) { item ->
                            ListRow(item.title, "Плейлист") { playlist = item }
                        }
                        items(songs, key = { it.id }) { song ->
                            ListRow(song.title, song.artist) {
                                queue = songs
                                index = songs.indexOf(song)
                                playRequest++
                            }
                        }
                        if (songs.isEmpty() && playlists.isEmpty() && (page != Page.Search || query.isNotEmpty())) {
                            item { Text("Здесь пока пусто", Modifier.padding(16.dp)) }
                        }
                    }
                }
            }
        }

        if (track != null) {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                    Text(track.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                    Text(track.artist, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                    if (track.duration > 0) {
                        var seeking by remember(track) { mutableStateOf<Float?>(null) }
                        Slider(
                            value = seeking ?: position.toFloat().coerceIn(0f, track.duration.toFloat()),
                            onValueChange = { seeking = it },
                            onValueChangeFinished = {
                                seeking?.let { platform.seek(it.toDouble()) }
                                seeking = null
                            },
                            valueRange = 0f..track.duration.toFloat()
                        )
                    }
                    if (playerError.isNotEmpty()) Text(playerError, color = MaterialTheme.colorScheme.error)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = { index-- }, enabled = index > 0) { Text("Назад") }
                        TextButton(onClick = {
                            if (playerError.isNotEmpty() || platform.ended()) playRequest++
                            else platform.setPlaying(!playing)
                        }) { Text(if (playing) "Пауза" else "Играть") }
                        TextButton(onClick = { index++ }, enabled = index < queue.lastIndex) { Text("Далее") }
                        TextButton(onClick = { showLyrics = !showLyrics }) { Text("Текст") }
                    }
                }
            }
        }

        NavigationBar {
            Page.entries.forEach { tab ->
                NavigationBarItem(
                    selected = page == tab,
                    onClick = {
                        if (page != tab) {
                            page = tab
                            source = if (tab == Page.Home) "wave" else "liked"
                            playlist = null
                        }
                        showLyrics = false
                    },
                    icon = { Text(tab.glyph) },
                    label = { Text(tab.title) }
                )
            }
        }
    }
}

@Composable
private fun ListRow(title: String, subtitle: String, action: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = action).padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(subtitle, style = MaterialTheme.typography.bodySmall)
    }
    HorizontalDivider()
}

@Composable
private fun LyricsView(lyrics: Lyrics, position: Double, seek: (Double) -> Unit) {
    if (lyrics.lines.isEmpty()) {
        Text("Текст не найден", Modifier.padding(16.dp))
        return
    }
    val positionMs = (position * 1000).toLong()
    val active = lyrics.activeIndexAt(positionMs)
    val state = rememberLazyListState()
    LaunchedEffect(active) { if (active >= 0) state.animateScrollToItem(active) }
    val fullColor = MaterialTheme.colorScheme.onBackground
    val currentColor = MaterialTheme.colorScheme.primary
    LazyColumn(state = state) {
        itemsIndexed(lyrics.lines) { index, line ->
            val canSeek = if (lyrics.synced) Modifier.clickable { seek(line.startMs / 1000.0) } else Modifier
            val text = buildAnnotatedString {
                when {
                    index == active && line.hasWordTiming -> line.words.forEach { word ->
                        withStyle(SpanStyle(color = if (word.startMs <= positionMs) currentColor else fullColor)) {
                            append(word.text)
                        }
                    }
                    else -> withStyle(SpanStyle(color = if (index == active) currentColor else fullColor)) {
                        append(line.text)
                    }
                }
            }
            Text(text, canSeek.fillMaxWidth().padding(16.dp), style = MaterialTheme.typography.headlineSmall)
        }
    }
}

private fun Exception.displayMessage(): String =
    (this as? IllegalStateException)?.message ?: "Не удалось загрузить данные. Попробуйте ещё раз."
