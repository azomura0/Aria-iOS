package ru.muz.settings

import ru.muz.lyrics.KaraokeDirection
import ru.muz.lyrics.KaraokeFillStyle

enum class IconPack { ROUNDED, OUTLINED, SHARP, TWO_TONE, SOLAR_LINEAR, SOLAR_BOLD, SOLAR_BROKEN, SOLAR_DUOTONE }

enum class NavStyle { BOTTOM, TOP, DRAWER }

enum class ThemeMode { SYSTEM, LIGHT, DARK, AMOLED }
enum class AccentStyle { YELLOW, ORANGE, PINK, BLUE, GREEN, CUSTOM }
enum class PlayerAction { QUEUE, DOWNLOAD, LINK, SHARE_FILE, SAVE_COVER, OPEN_COVER, SLEEP, SPEED, SOUND, QUOTE, COPY_ARTIST, TRACK_WAVE, DISLIKE, PRIVATE, MOMENTS, EXTRAS }
enum class PlayShape { CIRCLE, SQUIRCLE, SQUARE, COOKIE }
enum class AppStyle { CLASSIC, MATERIAL_YOU, GLASS, MINIMAL }
enum class SeekStyle { LINE, WAVY, CAPSULE, HAIRLINE }
enum class DoubleTapAction { LIKE, PLAY_PAUSE, NEXT }
enum class AppTab { HOME, LIBRARY, SEARCH, STATS, ARIA_WAVE }
enum class AppFont { SYSTEM, SANS, SERIF, MONO, CONDENSED }
enum class PlayerLayout { COVER_FIRST, CONTROLS_FIRST }
enum class Deck { COVER, VINYL, TAPE, IMMERSIVE }
enum class LyricsAlignment { LEFT, CENTER }

@kotlinx.serialization.Serializable
data class AppSettings(
    val highContrast: Boolean = false,
    val iconPack: IconPack = IconPack.ROUNDED,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val useDynamicColors: Boolean = true,
    val accentStyle: AccentStyle = AccentStyle.YELLOW,
    val compactLists: Boolean = false,
    val showNavigationLabels: Boolean = true,
    val navStyle: NavStyle = NavStyle.BOTTOM,
    val tabHoldMenu: Boolean = true,
    val artworkCornerPercent: Int = 100,
    val cornerRadiusPercent: Int = 100,
    val listScalePercent: Int = 100,
    val listPageSize: Int = 60,
    val openPlayerOnTrack: Boolean = true,
    val swipeMiniPlayer: Boolean = true,
    val showMiniPlayerProgress: Boolean = true,
    val playerBlurBackground: Boolean = false,
    val coverColorBackground: Boolean = true,
    val coverAccent: Boolean = true,
    val preloadNextTracks: Boolean = true,
    val animateImageLoading: Boolean = true,
    val deck: Deck = Deck.COVER,
    val playerLayout: PlayerLayout = PlayerLayout.COVER_FIRST,
    val controlsFirst: Boolean = false,
    val playHeight: Int = 68,
    val controlGap: Int = 6,
    val nightPlayer: Boolean = false,
    val driftArtwork: Boolean = false,
    val playerArtworkPercent: Int = 100,
    val fullPlayerSwipe: Boolean = true,
    val romanizeLyrics: Boolean = false,
    val showLyricsByDefault: Boolean = false,
    val karaokeFill: Boolean = true,
    val karaokeFillStyle: KaraokeFillStyle = KaraokeFillStyle.SOFT_GLOW,
    val lyricsGlowBlur: Int = 7,
    val lyricsGlowAlpha: Int = 22,
    val lyricsScrollSpeed: Int = 360,
    val fadeLyrics: Boolean = true,
    val boldActiveLyrics: Boolean = true,
    val lyricsFontSize: Int = 29,
    val lyricsLineSpacing: Int = 18,
    val lyricsAnchorPercent: Int = 38,
    val lyricsInactivePercent: Int = 50,
    val lyricsUnsungPercent: Int = 67,
    val lyricsSungPercent: Int = 100,
    val lyricsAlignment: LyricsAlignment = LyricsAlignment.LEFT,
    val lyricsLineHeight: Int = 40,
    val lyricsHorizontalPadding: Int = 24,
    val lyricsActiveScale: Int = 2,
    val lyricsTapToSeek: Boolean = true,
    val dataSaver: Boolean = false,
    val keepScreenOn: Boolean = false,
    val animationSpeedPercent: Int = 100,
    val reduceMotion: Boolean = false,
    val animatePlayerTransitions: Boolean = true,
    val animateLoading: Boolean = true,
    val lyricsAutoScroll: Boolean = true,
    val lyricsOffsetMs: Int = 0,
    val syncIntervalMinutes: Int = 60,
    val preloadArtwork: Boolean = true,
    val keepSearchHistory: Int = 12,
    val reportListening: Boolean = true,
    val cacheSizeMb: Int = 1024,
    val autoCheckUpdates: Boolean = true,
    val playbackSpeedPercent: Int = 100,
    val skipSilence: Boolean = false,
    val customAccent: Int = 0xFFB388FF.toInt(),
    val trackColors: Boolean = false,
    val language: String = "system",
    val eqBands: List<Int> = listOf(0, 0, 0, 0, 0),
    val stereoWidth: Int = 100,
    val peakQ: Int = 10,
    val crossfadeSeconds: Int = 0,
    val miniCoverTint: Boolean = true,
    val appFont: AppFont = AppFont.SYSTEM,
    val textScalePercent: Int = 100,
    val playerActions: List<PlayerAction> = listOf(PlayerAction.QUEUE, PlayerAction.DOWNLOAD, PlayerAction.SLEEP, PlayerAction.QUOTE),
    val playShape: PlayShape = PlayShape.CIRCLE,
    val miniShowPrevious: Boolean = false,
    val homeSections: List<HomeSection> = listOf(HomeSection.WAVE, HomeSection.RECENT, HomeSection.PLAYLISTS, HomeSection.CHART),
    val tabs: List<AppTab> = listOf(AppTab.HOME, AppTab.LIBRARY, AppTab.SEARCH, AppTab.STATS),
    val startTab: AppTab = AppTab.HOME,
    val lyricsModern: Boolean = true,
    val lyricsBlur: Boolean = true,
    val lyricsSharpOnScroll: Boolean = true,
    val lyricsAutoHide: Boolean = true,
    val lyricsModernAnchor: Int = 20,
    val karaokeDirection: KaraokeDirection = KaraokeDirection.HORIZONTAL,
    val seekStyle: SeekStyle = SeekStyle.WAVY,
    val accentControls: Boolean = true,
    val speedChangesPitch: Boolean = false,
    val pulseBackground: Boolean = true,
    val pulseStrength: Int = 60,
    val doubleTapAction: DoubleTapAction = DoubleTapAction.LIKE,
    val appStyle: AppStyle = AppStyle.CLASSIC,
    val glassStrength: Int = 60,
    val privateSession: Boolean = false,
    val normalizeVolume: Boolean = true,
    val waveMood: String = "all",
    val waveDiversity: String = "default",
    val waveLanguage: String = "any",
    val hideExplicit: Boolean = false,
    val doubleTapLike: Boolean = true,
    val haptics: Boolean = true,
)
