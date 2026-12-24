package ru.muz.ios

import androidx.compose.ui.window.ComposeUIViewController

interface Platform {
    fun readToken(): String?
    fun writeToken(token: String): Boolean
    fun md5(value: String): String
    fun hmac(value: String, key: String): String
    fun loadAudio(url: String, title: String, artist: String, duration: Double)
    fun setPlaying(playing: Boolean)
    fun isPlaying(): Boolean
    fun position(): Double
    fun playbackFailed(): Boolean
    fun ended(): Boolean
    fun seek(seconds: Double)
    fun stopAudio()
    fun setSpeed(speed: Double)
    fun shareText(text: String)
    fun shareFile(fileName: String, content: String)
    fun shareStatsCard(title: String, details: String)
    fun cachedAudioUrl(trackId: String): String?
    fun cacheAudio(trackId: String, url: String): Boolean
    fun removeCachedAudio(trackId: String): Boolean
}

fun makeAriaController(platform: Platform) = ComposeUIViewController {
    Aria(platform)
}
