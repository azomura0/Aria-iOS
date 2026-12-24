package ru.muz.ios

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.muz.settings.*
import ru.muz.lyrics.KaraokeDirection
import ru.muz.lyrics.KaraokeFillStyle
import ru.muz.ui.*

private enum class SettingsPage(val title: String) {
    Root("Настройки"), Appearance("Оформление"), Library("Главная и списки"), Player("Плеер"),
    Lyrics("Текст песни"), Playback("Звук и офлайн"), Account("Аккаунт и данные"), About("О приложении")
}

@Composable
internal fun IOSSettingsScreen(
    settings: AppSettings,
    onChange: (AppSettings) -> Unit,
    account: String?,
    onBack: () -> Unit,
    onExportCollection: () -> Unit,
    onSignOut: () -> Unit,
) {
    var page by remember { mutableStateOf(SettingsPage.Root) }
    var reset by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        SettingsHeader(page.title) { if (page == SettingsPage.Root) onBack() else page = SettingsPage.Root }
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                when (page) {
                    SettingsPage.Root -> {
                        SettingsCard {
                            NavRow(Icons.Rounded.Info, account ?: "Яндекс Музыка", "Аккаунт и данные") { page = SettingsPage.Account }
                        }
                        SettingsCard("Интерфейс") {
                            NavRow(Icons.Rounded.Palette, "Оформление", themeTitle(settings.themeMode)) { page = SettingsPage.Appearance }
                            NavRow(Icons.Rounded.Dashboard, "Главная и списки", if (settings.compactLists) "Компактно" else "Обычные списки") { page = SettingsPage.Library }
                        }
                        SettingsCard("Музыка") {
                            NavRow(Icons.Rounded.PlayCircle, "Плеер", layoutTitle(settings.playerLayout)) { page = SettingsPage.Player }
                            NavRow(Icons.Rounded.Lyrics, "Текст песни", "${settings.lyricsFontSize} sp") { page = SettingsPage.Lyrics }
                            NavRow(Icons.Rounded.Headphones, "Звук и офлайн", "${settings.playbackSpeedPercent}%") { page = SettingsPage.Playback }
                        }
                        SettingsCard("Приложение") {
                            NavRow(Icons.Rounded.Info, "О приложении", "Aria iOS") { page = SettingsPage.About }
                        }
                        TextButton(onClick = { reset = true }, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            Text("Сбросить все настройки")
                        }
                    }
                    SettingsPage.Appearance -> SettingsCard("Цвет и тема") {
                        ChoiceRow("Тема", ThemeMode.entries, settings.themeMode, ::themeTitle) { onChange(settings.copy(themeMode = it)) }
                        ChoiceRow("Стиль интерфейса", AppStyle.entries, settings.appStyle, ::appStyleTitle) { onChange(settings.copy(appStyle = it)) }
                        ChoiceRow("Акцент", AccentStyle.entries.filter { it != AccentStyle.CUSTOM }, settings.accentStyle, ::accentTitle) { onChange(settings.copy(accentStyle = it)) }
                        ChoiceRow("Язык", listOf("ru", "en"), if (settings.language == "en") "en" else "ru",
                            { if (it == "en") "English" else "Русский" }) { onChange(settings.copy(language = it)) }
                        SettingSwitch("Уменьшить движение", null, settings.reduceMotion) { onChange(settings.copy(reduceMotion = it)) }
                        SettingSwitch("Анимация загрузки", null, settings.animateLoading) { onChange(settings.copy(animateLoading = it)) }
                        SettingSlider("Скорость анимаций", settings.animationSpeedPercent, 50..150, 5, { "$it%" }) { onChange(settings.copy(animationSpeedPercent = it)) }
                        SettingSlider("Скругление элементов", settings.cornerRadiusPercent, 50..140, 5, { "$it%" }) { onChange(settings.copy(cornerRadiusPercent = it)) }
                    }
                    SettingsPage.Library -> {
                        SettingsCard("Вкладки") {
                            SettingSwitch("Подписи вкладок", null, settings.showNavigationLabels) { onChange(settings.copy(showNavigationLabels = it)) }
                            SettingSwitch("Тактильная отдача", null, settings.haptics) { onChange(settings.copy(haptics = it)) }
                            SettingSwitch("Вкладка «Волна Aria»", "Показывать подборку отдельной вкладкой", AppTab.ARIA_WAVE in settings.tabs) { enabled ->
                                onChange(settings.copy(tabs = if (enabled) settings.tabs + AppTab.ARIA_WAVE else settings.tabs - AppTab.ARIA_WAVE))
                            }
                            ChoiceRow("Начальная вкладка", listOf(AppTab.HOME, AppTab.LIBRARY, AppTab.SEARCH, AppTab.STATS, AppTab.ARIA_WAVE)
                                .filter { it in settings.tabs }, settings.startTab, ::tabTitle) {
                                onChange(settings.copy(startTab = it))
                            }
                            SettingSwitch("Компактные списки", null, settings.compactLists) { onChange(settings.copy(compactLists = it)) }
                        }
                        SettingsCard("Блоки главной") {
                            HomeSection.entries.forEach { section ->
                                SettingSwitch(sectionTitle(section), null, section in settings.homeSections) { checked ->
                                    val selected = if (checked) settings.homeSections + section else settings.homeSections - section
                                    onChange(settings.copy(homeSections = HomeSection.entries.filter { it in selected }))
                                }
                            }
                        }
                    }
                    SettingsPage.Player -> {
                        SettingsCard("Расположение") {
                            ChoiceRow("Вид плеера", Deck.entries, settings.deck, ::deckTitle) { onChange(settings.copy(deck = it)) }
                            ChoiceRow("Порядок", PlayerLayout.entries, settings.playerLayout, ::layoutTitle) { onChange(settings.copy(playerLayout = it)) }
                            SettingSwitch("Сначала управление", null, settings.controlsFirst) { onChange(settings.copy(controlsFirst = it)) }
                            SettingSwitch("Открывать плеер при выборе трека", null, settings.openPlayerOnTrack) { onChange(settings.copy(openPlayerOnTrack = it)) }
                            SettingSwitch("Показывать текст при открытии", null, settings.showLyricsByDefault) { onChange(settings.copy(showLyricsByDefault = it)) }
                            SettingSwitch("Полоска прогресса мини-плеера", null, settings.showMiniPlayerProgress) { onChange(settings.copy(showMiniPlayerProgress = it)) }
                        }
                        SettingsCard("Обложка и управление") {
                            SettingSwitch("Цветной фон", null, settings.coverColorBackground) { onChange(settings.copy(coverColorBackground = it)) }
                            SettingSwitch("Пульсация под музыку", null, settings.pulseBackground) { onChange(settings.copy(pulseBackground = it)) }
                            SettingSwitch("Переходы плеера", null, settings.animatePlayerTransitions) { onChange(settings.copy(animatePlayerTransitions = it)) }
                            SettingSwitch("Акцентные кнопки", null, settings.accentControls) { onChange(settings.copy(accentControls = it)) }
                            ChoiceRow("Шкала прогресса", SeekStyle.entries, settings.seekStyle, ::seekTitle) { onChange(settings.copy(seekStyle = it)) }
                            ChoiceRow("Форма кнопки", PlayShape.entries.filter { it != PlayShape.COOKIE }, settings.playShape, ::shapeTitle) { onChange(settings.copy(playShape = it)) }
                            SettingSlider("Высота кнопки", settings.playHeight, 48..88, 2, { "$it dp" }) { onChange(settings.copy(playHeight = it)) }
                            SettingSlider("Расстояние между кнопками", settings.controlGap, 2..16, 1, { "$it dp" }) { onChange(settings.copy(controlGap = it)) }
                            SettingSlider("Размер обложки", settings.playerArtworkPercent, 60..100, 5, { "$it%" }) { onChange(settings.copy(playerArtworkPercent = it)) }
                        }
                    }
                    SettingsPage.Lyrics -> SettingsCard("Текст песни") {
                        SettingSwitch("Транслитерация", "Показывать слова латиницей на устройстве", settings.romanizeLyrics) { onChange(settings.copy(romanizeLyrics = it)) }
                        SettingSwitch("Современный экран", null, settings.lyricsModern) { onChange(settings.copy(lyricsModern = it)) }
                        SettingSwitch("Размывать дальние строки", null, settings.lyricsBlur) { onChange(settings.copy(lyricsBlur = it)) }
                        SettingSwitch("Скрывать кнопки автоматически", null, settings.lyricsAutoHide) { onChange(settings.copy(lyricsAutoHide = it)) }
                        SettingSwitch("Караоке по словам", null, settings.karaokeFill) { onChange(settings.copy(karaokeFill = it)) }
                        ChoiceRow("Стиль заливки", KaraokeFillStyle.entries, settings.karaokeFillStyle, ::fillStyleTitle) {
                            onChange(settings.copy(karaokeFillStyle = it))
                        }
                        ChoiceRow("Направление заливки", KaraokeDirection.entries, settings.karaokeDirection, ::fillDirectionTitle) {
                            onChange(settings.copy(karaokeDirection = it))
                        }
                        SettingSwitch("Автопрокрутка", null, settings.lyricsAutoScroll) { onChange(settings.copy(lyricsAutoScroll = it)) }
                        SettingSwitch("Промотка по нажатию", null, settings.lyricsTapToSeek) { onChange(settings.copy(lyricsTapToSeek = it)) }
                        SettingSwitch("Жирная активная строка", null, settings.boldActiveLyrics) { onChange(settings.copy(boldActiveLyrics = it)) }
                        ChoiceRow("Выравнивание", LyricsAlignment.entries, settings.lyricsAlignment,
                            { if (it == LyricsAlignment.LEFT) "Слева" else "По центру" }) { onChange(settings.copy(lyricsAlignment = it)) }
                        SettingSlider("Размер текста", settings.lyricsFontSize, 18..42, 1, { "$it sp" }) { onChange(settings.copy(lyricsFontSize = it)) }
                        SettingSlider("Высота строки", settings.lyricsLineHeight, 28..60, 1, { "$it sp" }) { onChange(settings.copy(lyricsLineHeight = it)) }
                        SettingSlider("Расстояние между строками", settings.lyricsLineSpacing, 4..32, 1, { "$it dp" }) { onChange(settings.copy(lyricsLineSpacing = it)) }
                        SettingSlider("Смещение текста", settings.lyricsOffsetMs, -3000..3000, 100, { "$it мс" }) { onChange(settings.copy(lyricsOffsetMs = it)) }
                    }
                    SettingsPage.Playback -> SettingsCard("Воспроизведение") {
                        SettingSlider("Скорость", settings.playbackSpeedPercent, 50..200, 5, { "$it%" }) { onChange(settings.copy(playbackSpeedPercent = it)) }
                        SettingSwitch("Приватный режим", "Не записывать прослушивания в локальную статистику", settings.privateSession) { onChange(settings.copy(privateSession = it)) }
                    }
                    SettingsPage.Account -> SettingsCard("Аккаунт и данные") {
                        Text(account ?: "Яндекс Музыка", modifier = Modifier.padding(16.dp))
                        SettingsActionRow(Icons.Rounded.Info, "Экспорт коллекции CSV", "Сохранить таблицу треков",
                            enabled = true, onClick = onExportCollection)
                        SettingsActionRow(Icons.Rounded.Logout, "Выйти из аккаунта", null, enabled = true, destructive = true, onClick = onSignOut)
                    }
                    SettingsPage.About -> SettingsCard("О приложении") {
                        Text("Aria iOS · клиент Яндекс Музыки", modifier = Modifier.padding(16.dp))
                    }
                }
            }
        }
    }
    if (reset) AriaDialog(
        onDismissRequest = { reset = false },
        title = { Text("Сбросить все настройки?") },
        confirmButton = { TextButton(onClick = { onChange(AppSettings()); reset = false }) { Text("Сбросить") } },
        dismissButton = { TextButton(onClick = { reset = false }) { Text("Отмена") } },
    )
}

private fun layoutTitle(value: PlayerLayout) = if (value == PlayerLayout.COVER_FIRST) "Сначала обложка" else "Сначала управление"
private fun deckTitle(value: Deck) = when (value) {
    Deck.COVER -> "Обложка"
    Deck.VINYL -> "Винил"
    Deck.TAPE -> "Кассета"
    Deck.IMMERSIVE -> "Погружение"
}
private fun appStyleTitle(value: AppStyle) = when (value) {
    AppStyle.CLASSIC -> "Классика"
    AppStyle.MATERIAL_YOU -> "Material You"
    AppStyle.GLASS -> "Стекло"
    AppStyle.MINIMAL -> "Минимал"
}
private fun fillStyleTitle(value: KaraokeFillStyle) = when (value) {
    KaraokeFillStyle.SOLID -> "Сплошная"
    KaraokeFillStyle.SOFT_GLOW -> "Мягкое свечение"
    KaraokeFillStyle.WORD_PULSE -> "Пульсация слов"
}
private fun fillDirectionTitle(value: KaraokeDirection) = when (value) {
    KaraokeDirection.HORIZONTAL -> "Горизонтально"
    KaraokeDirection.VERTICAL -> "Вертикально"
}
private fun themeTitle(value: ThemeMode) = when (value) {
    ThemeMode.SYSTEM -> "Системная"
    ThemeMode.LIGHT -> "Светлая"
    ThemeMode.DARK -> "Тёмная"
    ThemeMode.AMOLED -> "AMOLED"
}
private fun accentTitle(value: AccentStyle) = when (value) {
    AccentStyle.YELLOW -> "Жёлтый"
    AccentStyle.ORANGE -> "Оранжевый"
    AccentStyle.PINK -> "Розовый"
    AccentStyle.BLUE -> "Голубой"
    AccentStyle.GREEN -> "Зелёный"
    AccentStyle.CUSTOM -> "Свой"
}
private fun tabTitle(value: AppTab) = when (value) {
    AppTab.HOME -> "Главная"
    AppTab.LIBRARY -> "Коллекция"
    AppTab.SEARCH -> "Поиск"
    AppTab.STATS -> "Статистика"
    AppTab.ARIA_WAVE -> "Волна Aria"
}
private fun sectionTitle(value: HomeSection) = when (value) {
    HomeSection.WAVE -> "Моя волна"
    HomeSection.RECENT -> "Недавно добавленное"
    HomeSection.PLAYLISTS -> "Ваши плейлисты"
    HomeSection.CHART -> "Чарт"
}
private fun seekTitle(value: SeekStyle) = when (value) {
    SeekStyle.LINE -> "Линия"
    SeekStyle.WAVY -> "Волна"
    SeekStyle.CAPSULE -> "Капсула"
    SeekStyle.HAIRLINE -> "Тонкая"
}
private fun shapeTitle(value: PlayShape) = when (value) {
    PlayShape.CIRCLE -> "Круг"
    PlayShape.SQUIRCLE -> "Сквиркл"
    PlayShape.SQUARE -> "Квадрат"
    PlayShape.COOKIE -> "Печенье"
}
