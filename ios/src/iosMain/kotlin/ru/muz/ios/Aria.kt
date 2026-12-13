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
import ru.muz.ui.SharedScreenHeader
import ru.muz.ui.SharedSectionTitle
import ru.muz.ui.staticScheme

private enum class Page { Home, Library, Search }

@Composable
internal fun Aria(platform: Platform) {
    var token by remember { mutableStateOf(platform.readToken().orEmpty()) }
    MaterialTheme(colorScheme = remember { staticScheme(0xFFFFD33D.toInt(), dark = true) }) {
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
    var visible by remember { mutableStateOf(false) }
    val extracted = TokenInput.extract(input)
    fun connect() {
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
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().imePadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
    ) {
        Spacer(Modifier.height(18.dp))
        LoginArtwork()
        Spacer(Modifier.height(18.dp))
        Text("Aria", fontSize = 40.sp, letterSpacing = (-1).sp, fontWeight = FontWeight.SemiBold)
        val soft = MaterialTheme.colorScheme.onSurfaceVariant
        Text("Клиент Яндекс Музыки с текстами песен", color = soft, fontSize = 15.sp)
        Spacer(Modifier.height(26.dp))
        LoginFeature("♫", "Текст по словам", "Строка подсвечивается, пока её поют")
        LoginFeature("≋", "Моя волна и чарт", "Слушайте персональный поток и популярные треки")
        LoginFeature("♥", "Ваша коллекция", "Любимые треки и плейлисты")
        Spacer(Modifier.height(28.dp))
        Text("Вход по токену", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("Токен это ключ к вашему аккаунту Яндекс Музыки. Получить его можно за минуту, шаги ниже.",
            color = soft, modifier = Modifier.padding(top = 6.dp, bottom = 14.dp))
        OutlinedTextField(
            input, { input = it }, Modifier.fillMaxWidth(),
            label = { Text("Токен или адрес со страницы Яндекса") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            visualTransformation = if (visible || input.startsWith("http")) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { connect() }),
            trailingIcon = {
                if (input.isNotEmpty()) TextButton(onClick = { visible = !visible }) {
                    Text(if (visible) "Скрыть" else "Показать")
                }
            },
        )
        if (input.contains("access_token=") && extracted.isNotBlank()) {
            Text("Токен найден в адресе", Modifier.padding(top = 6.dp), color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
        }
        Button(onClick = ::connect, enabled = !loading && extracted.isNotBlank(),
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp).height(52.dp)) {
            if (loading) CircularProgressIndicator(Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
            else Text("Войти по токену", fontWeight = FontWeight.Bold)
        }
        if (message.isNotEmpty()) Text(message, Modifier.padding(top = 12.dp), color = MaterialTheme.colorScheme.error)
        Column(
            Modifier.fillMaxWidth().padding(top = 28.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(24.dp)).padding(18.dp),
        ) {
            Text("Как получить токен", fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Text("1. Откройте страницу входа Яндекса и войдите в свой аккаунт.", Modifier.padding(top = 12.dp), color = soft)
            FilledTonalButton(onClick = { uriHandler.openUri(TokenInput.OAUTH_URL) }) { Text("Открыть страницу входа") }
            Text("2. После входа скопируйте адрес страницы, содержащий access_token.", Modifier.padding(top = 10.dp), color = soft)
            Text("3. Вернитесь сюда и вставьте адрес в поле выше.", Modifier.padding(top = 10.dp), color = soft)
        }
    }
}

@Composable
private fun Music(api: MusicApi, platform: Platform, signOut: () -> Boolean) {
    var page by remember { mutableStateOf(Page.Home) }
    var source by remember { mutableStateOf("liked") }
    var accountName by remember { mutableStateOf<String?>(null) }
    var wave by remember { mutableStateOf(emptyList<Track>()) }
    var recent by remember { mutableStateOf(emptyList<Track>()) }
    var chart by remember { mutableStateOf(emptyList<Track>()) }
    var homePlaylists by remember { mutableStateOf(emptyList<Playlist>()) }
    var playerOpen by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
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
                    if (wave.isEmpty() && chart.isEmpty() && recent.isEmpty() && homePlaylists.isEmpty()) {
                        listError = "Не удалось загрузить рекомендации"
                    }
                }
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

    fun play(tracks: List<Track>, song: Track?) {
        if (song == null) return
        queue = tracks
        index = tracks.indexOf(song)
        playRequest++
    }
    fun togglePlayback() {
        if (playerError.isNotEmpty() || platform.ended()) playRequest++
        else platform.setPlaying(!playing)
    }
    fun openPlaylist(item: Playlist) {
        page = Page.Library
        playlist = item
        source = "playlists"
    }

    if (settingsOpen) {
        AlertDialog(
            onDismissRequest = { settingsOpen = false },
            title = { Text("Настройки") },
            text = { Text(accountName ?: "Яндекс Музыка") },
            confirmButton = {
                TextButton(onClick = {
                    settingsOpen = false
                    if (!signOut()) listError = "Не удалось удалить токен из Keychain"
                }) { Text("Выйти из аккаунта") }
            },
            dismissButton = { TextButton(onClick = { settingsOpen = false }) { Text("Закрыть") } },
        )
    }

    if (playerOpen && track != null) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { playerOpen = false; showLyrics = false }) { Icon(Icons.Rounded.ArrowDropDown, "Свернуть плеер") }
                Text(if (showLyrics) "Текст песни" else "Сейчас играет",
                    Modifier.weight(1f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                TextButton(onClick = { showLyrics = !showLyrics }) { Text(if (showLyrics) "Обложка" else "Текст") }
            }
            if (showLyrics) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    if (lyricsLoading) CircularProgressIndicator(Modifier.align(Alignment.Center))
                    else LyricsView(lyrics, position) { platform.seek(it) }
                }
            } else {
                Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
                    AriaArtwork(track.cover, Modifier.fillMaxWidth().aspectRatio(1f), 24.dp, 600)
                }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp)) {
                Text(track.title, fontSize = 25.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(track.artist, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (track.duration > 0) {
                    var seeking by remember(track) { mutableStateOf<Float?>(null) }
                    Slider(
                        value = seeking ?: position.toFloat().coerceIn(0f, track.duration.toFloat()),
                        onValueChange = { seeking = it },
                        onValueChangeFinished = { seeking?.let { platform.seek(it.toDouble()) }; seeking = null },
                        valueRange = 0f..track.duration.toFloat(),
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatTime(position), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        Text(formatTime(track.duration), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    }
                }
                if (playerError.isNotEmpty()) Text(playerError, color = MaterialTheme.colorScheme.error)
                Row(
                    Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SkipButton(false, index > 0) { index-- }
                    AriaPlayButton(playing, Modifier.size(72.dp), ::togglePlayback)
                    SkipButton(true, index < queue.lastIndex) { index++ }
                }
            }
        }
    } else {
        Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
            val focus = LocalFocusManager.current
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(top = 20.dp, bottom = 24.dp)) {
                item {
                    val title = when (page) {
                        Page.Home -> "Для вас"
                        Page.Library -> playlist?.title ?: "Коллекция"
                        Page.Search -> "Поиск"
                    }
                    val subtitle = when (page) {
                        Page.Home -> accountName
                        Page.Library -> if (playlist == null) "Ваши треки и плейлисты" else null
                        Page.Search -> null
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
                            FilterChip(selected = source == "liked", onClick = { source = "liked"; playlist = null }, label = { Text("Мне нравится") })
                            FilterChip(selected = source == "playlists", onClick = { source = "playlists"; playlist = null }, label = { Text("Плейлисты") })
                        }
                    }
                }
                if (page == Page.Search) {
                    item {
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
                    item { WaveCard(wave.size) { if (wave.isEmpty()) refresh++ else play(wave, wave.first()) } }
                    if (recent.isNotEmpty()) item { SharedSectionTitle("Недавно добавленное") }
                    items(recent.take(12), key = { "recent:${it.id}" }) { song ->
                        AriaTrackRow(song, track?.id == song.id, compact = false) { play(recent, song) }
                    }
                    if (homePlaylists.isNotEmpty()) {
                        item { SharedSectionTitle("Ваши плейлисты") }
                        item {
                            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                items(homePlaylists.take(20), key = { "${it.owner}:${it.id}" }) { item ->
                                    AriaPlaylistCard(item) { openPlaylist(item) }
                                }
                            }
                        }
                    }
                    if (chart.isNotEmpty()) item { SharedSectionTitle("Чарт Яндекс Музыки") }
                    items(chart.take(20), key = { "chart:${it.id}" }) { song ->
                        AriaTrackRow(song, track?.id == song.id, compact = false) { play(chart, song) }
                    }
                } else {
                    if (playlists.isNotEmpty()) item {
                        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(playlists, key = { "${it.owner}:${it.id}" }) { item ->
                                AriaPlaylistCard(item) { openPlaylist(item) }
                            }
                        }
                    }
                    if (songs.isNotEmpty() && page == Page.Library && playlist == null) item { SharedSectionTitle("Треки") }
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
                AriaMiniPlayer(track, position, playing, { playerOpen = true }, ::togglePlayback,
                    { index++ }, index < queue.lastIndex)
            }
            AriaTabs(page.ordinal) { tab ->
                val target = Page.entries[tab]
                if (target != page) {
                    page = target
                    source = "liked"
                    playlist = null
                }
            }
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

@Composable
private fun LoginFeature(icon: String, title: String, subtitle: String) {
    val scheme = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).background(scheme.secondaryContainer, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            Text(icon, color = scheme.primary, fontSize = 22.sp)
        }
        Column(Modifier.padding(start = 12.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = scheme.onSurfaceVariant, fontSize = 13.sp)
        }
    }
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
