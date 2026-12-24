package ru.muz.ios

import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import io.ktor.client.call.body
import io.ktor.client.request.forms.submitForm
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.Parameters
import io.ktor.http.URLBuilder
import io.ktor.http.URLProtocol
import io.ktor.http.Url
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import platform.Foundation.NSDate
import platform.Foundation.timeIntervalSince1970
import ru.muz.lyrics.LrcParser
import ru.muz.lyrics.Lyrics

internal data class Track(
    val id: String, val title: String, val artist: String, val duration: Double,
    val cover: String?, val album: String?, val albumId: String = "",
)
internal data class Playlist(val id: String, val title: String, val owner: String, val cover: String?)
internal data class Album(val id: String, val title: String, val artist: String, val cover: String?, val year: Int?)
internal data class Artist(val id: String, val name: String, val cover: String?)
internal data class SearchResults(
    val tracks: List<Track> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
)

internal class MusicApi(private val token: String, private val platform: Platform) {
    suspend fun account(): Pair<String, String> {
        val account = get("account/status").objectOrNull()?.obj("account")
            ?: error("Яндекс не вернул данные аккаунта")
        return (account.string("uid") ?: error("Яндекс не вернул ID аккаунта")) to
            (account.string("displayName") ?: account.string("login") ?: "Яндекс Музыка")
    }

    suspend fun search(query: String): SearchResults {
        val root = get("search", "text" to query, "type" to "all", "page" to "0").objectOrNull()
            ?: return SearchResults()
        return SearchResults(
            tracks = root.obj("tracks")?.array("results").orEmpty().toTracks(),
            playlists = root.obj("playlists")?.array("results").orEmpty().mapNotNull { it.asPlaylist() },
            albums = root.obj("albums")?.array("results").orEmpty().mapNotNull { it.asAlbum() },
            artists = root.obj("artists")?.array("results").orEmpty().mapNotNull { it.asArtist() },
        )
    }

    suspend fun albumTracks(album: Album): List<Track> = get("albums/${album.id}/with-tracks").albumTrackList()

    suspend fun artistTracks(artist: Artist): List<Track> {
        val data = get("artists/${artist.id}/tracks", "page" to "0", "page-size" to "100").objectOrNull()
        return data?.array("tracks").orEmpty().mapNotNull { entry ->
            val item = entry.objectOrNull() ?: return@mapNotNull null
            (item.obj("track") ?: item).asTrack()
        }
    }

    suspend fun artistAlbums(artist: Artist): List<Album> {
        val data = get("artists/${artist.id}/direct-albums", "page" to "0", "page-size" to "100", "sort-by" to "year").objectOrNull()
        return data?.array("albums").orEmpty().mapNotNull { it.asAlbum() }.distinctBy { it.id }
    }

    suspend fun wave(): List<Track> {
        val result = get("rotor/station/user:onyourwave/tracks", "settings2" to "true").objectOrNull()
        return (result?.array("sequence") ?: result?.obj("result")?.array("sequence")
            ?: result?.array("tracks")).orEmpty().toTracks()
    }

    suspend fun chart(): List<Track> {
        val result = get("landing3/chart").objectOrNull()
        return (result?.obj("chart") ?: result)?.array("tracks").orEmpty().toTracks()
    }

    suspend fun liked(uid: String): List<Track> {
        val library = get("users/$uid/likes/tracks").objectOrNull()
        val entries = (library?.obj("library")?.array("tracks") ?: library?.array("tracks")
            ?: library?.array("likedTracks")).orEmpty()
        val embedded = entries.toTracks().associateBy { it.id }
        val ids = entries.mapNotNull { item ->
            val entry = item.objectOrNull()
            val nested = entry?.obj("track")
            val id = entry?.string("id") ?: entry?.string("trackId")
                ?: nested?.string("id") ?: (item as? JsonPrimitive)?.content
            val album = entry?.string("albumId") ?: nested?.string("albumId")
            when {
                id == null -> null
                album == null || ':' in id -> id
                else -> "$id:$album"
            }
        }.distinct()
        val tracks = embedded.toMutableMap()
        ids.filter { it.substringBefore(':') !in tracks }.chunked(100).forEachIndexed { index, batch ->
            if (index > 0) delay(450)
            val response = privateClient.submitForm(
                "https://api.music.yandex.net/tracks",
                formParameters = Parameters.build { append("track-ids", batch.joinToString(",")) }
            ) { authorize() }
            tracks.putAll(response.result().arrayOrEmpty().toTracks().associateBy { it.id })
        }
        return ids.mapNotNull { tracks[it.substringBefore(':')] }.distinctBy { it.id }
    }

    suspend fun playlists(uid: String): List<Playlist> =
        get("users/$uid/playlists/list").arrayOrEmpty().mapNotNull { item ->
            val data = item.objectOrNull() ?: return@mapNotNull null
            val kind = data.string("kind") ?: return@mapNotNull null
            Playlist(
                kind, data.string("title") ?: "Плейлист", data.obj("owner")?.string("uid") ?: uid,
                artworkUrl(data.obj("cover")?.string("uri") ?: data.obj("cover")?.array("itemsUri")
                    ?.firstOrNull()?.let { (it as? JsonPrimitive)?.content }),
            )
        }

    suspend fun playlist(playlist: Playlist): List<Track> =
        get("users/${playlist.owner}/playlists/${playlist.id}")
            .objectOrNull()?.array("tracks").orEmpty().toTracks()

    suspend fun tracks(ids: List<String>): List<Track> {
        if (ids.isEmpty()) return emptyList()
        val response = privateClient.submitForm(
            "https://api.music.yandex.net/tracks",
            formParameters = Parameters.build { ids.forEach { append("track-ids", it) } },
        ) { authorize() }
        val values = response.result().arrayOrEmpty().toTracks().associateBy { it.id }
        return ids.mapNotNull(values::get)
    }

    suspend fun setLiked(id: String, liked: Boolean) {
        val uid = account().first
        val operation = if (liked) "add-multiple" else "remove"
        privateClient.submitForm(
            "https://api.music.yandex.net/users/$uid/likes/tracks/$operation",
            formParameters = Parameters.build { append("track-ids", id) },
        ) { authorize() }.checkedBody()
    }

    suspend fun stream(track: Track): String {
        val candidates = get("tracks/${track.id}/download-info").arrayOrEmpty()
            .mapNotNull { it.objectOrNull() }.filter { it.string("preview") != "true" }
        val feed = candidates.filter { it.string("codec") == "mp3" }.ifEmpty { candidates }
            .maxByOrNull { it.string("bitrateInKbps")?.toIntOrNull() ?: 0 }
            ?: error("Яндекс не вернул аудиопоток")
        feed.string("directLink")?.takeIf { it.isNotBlank() }?.let { return secureUrl(it).toString() }
        val infoUrl = feed.string("downloadInfoUrl") ?: error("Яндекс не вернул ссылку на аудио")
        val xml = externalText(infoUrl)
        fun field(name: String): String =
            Regex("<$name(?:\\s[^>]*)?>(.*?)</$name>", RegexOption.DOT_MATCHES_ALL)
                .find(xml)?.groupValues?.get(1)?.trim()
                ?: Regex("\\b$name=\"([^\"]*)\"").find(xml)?.groupValues?.get(1)
                ?: error("Яндекс вернул неполные данные аудиопотока")
        val path = field("path")
        val signature = platform.md5("XGRlBW9FXlekgbPrRHuSiA" + path.removePrefix("/") + field("s"))
        return secureUrl("https://${field("host")}/get-mp3/$signature/${field("ts")}$path").toString()
    }

    suspend fun lyrics(track: Track): Lyrics {
        val timestamp = NSDate().timeIntervalSince1970.toLong().toString()
        val signature = platform.hmac(track.id + timestamp, "p93jhgh689SBReK6ghtw62")
        try {
            val result = get("tracks/${track.id}/lyrics",
                "format" to "LRC", "timeStamp" to timestamp, "sign" to signature).objectOrNull()
            val url = result?.string("downloadUrl")
            if (url != null) {
                val lyrics = LrcParser.parse(externalText(url))
                if (lyrics.lines.isNotEmpty()) return lyrics
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            // LRCLIB also has timed lyrics for some tracks.
        }

        val url = URLBuilder("https://lrclib.net/api/get").apply {
            parameters.append("track_name", track.title)
            parameters.append("artist_name", track.artist)
            if (track.duration > 0) parameters.append("duration", track.duration.toInt().toString())
        }.build()
        val response = publicClient.get(url)
        if (response.status.value == 404) return Lyrics.EMPTY
        val data = Json.parseToJsonElement(response.checkedBody()).objectOrNull()
        return (data?.string("syncedLyrics") ?: data?.string("plainLyrics"))
            ?.let(LrcParser::parse) ?: Lyrics.EMPTY
    }

    private suspend fun get(path: String, vararg query: Pair<String, String>): JsonElement? {
        val url = URLBuilder("https://api.music.yandex.net/$path").apply {
            query.forEach { (key, value) -> parameters.append(key, value) }
        }.build()
        return privateClient.get(url) { authorize() }.result()
    }

    private suspend fun externalText(value: String): String {
        val url = secureUrl(value)
        val trusted = url.host == "api.music.yandex.net" || url.host == "api.music.yandex.ru"
        return if (trusted) privateClient.get(url) { authorize() }.checkedBody()
        else publicClient.get(url).checkedBody()
    }

    private fun io.ktor.client.request.HttpRequestBuilder.authorize() {
        header("Authorization", "OAuth $token")
        header("User-Agent", "Yandex-Music-API")
        header("X-Yandex-Music-Client", "YandexMusicAndroid/24023621")
        header("Accept-Language", "ru")
    }

    private suspend fun HttpResponse.result(): JsonElement? {
        val root = Json.parseToJsonElement(checkedBody()).objectOrNull()
        return root?.get("result") ?: root
    }

    private suspend fun HttpResponse.checkedBody(): String {
        when (status.value) {
            401 -> error("Токен отклонён. Войдите заново.")
            !in 200..299 -> error("Ошибка сервера (${status.value})")
        }
        return bodyAsText()
    }

    private companion object {
        val privateClient = HttpClient(Darwin) { followRedirects = false }
        val publicClient = HttpClient(Darwin)

        fun secureUrl(value: String): Url {
            val url = Url(value)
            require(url.protocol == URLProtocol.HTTPS && url.host.isNotBlank()) { "Небезопасный адрес аудио или текста" }
            return url
        }
    }
}

private fun JsonElement?.objectOrNull() = this as? JsonObject
private fun JsonElement?.arrayOrEmpty() = (this as? JsonArray).orEmpty()
private fun JsonObject.obj(key: String) = get(key).objectOrNull()
private fun JsonObject.array(key: String) = get(key) as? JsonArray
private fun JsonObject.string(key: String) = (get(key) as? JsonPrimitive)?.content?.takeUnless { it == "null" }

private fun List<JsonElement>.toTracks(): List<Track> = mapNotNull { it.objectOrNull()?.asTrack() }.distinctBy { it.id }

private fun JsonObject.asTrack(): Track? {
    val track = obj("track") ?: this
    if (track.string("available") == "false" && track.string("availableForPremiumUsers") != "true") return null
    val id = track.string("id")?.substringBefore(':') ?: return null
    val title = track.string("title") ?: return null
    val artist = track.array("artists").orEmpty().mapNotNull { it.objectOrNull()?.string("name") }
        .joinToString(", ").ifBlank { "Неизвестный исполнитель" }
    val album = track.array("albums")?.firstOrNull().objectOrNull()
    return Track(
        id, title, artist, (track.string("durationMs")?.toDoubleOrNull() ?: 0.0) / 1000,
        artworkUrl(track.string("coverUri") ?: album?.string("coverUri")), album?.string("title"), album?.string("id").orEmpty(),
    )
}

private fun JsonElement?.asAlbum(): Album? {
    val data = objectOrNull() ?: return null
    val id = data.string("id") ?: return null
    val title = data.string("title") ?: return null
    val artist = data.array("artists").orEmpty().mapNotNull { it.objectOrNull()?.string("name") }.joinToString(", ")
    return Album(id, title, artist, artworkUrl(data.string("coverUri") ?: data.string("ogImage")), data.string("year")?.toIntOrNull())
}

private fun JsonElement?.asPlaylist(): Playlist? {
    val data = objectOrNull() ?: return null
    val owner = data.string("uid") ?: data.obj("owner")?.string("uid") ?: return null
    val id = data.string("kind") ?: data.string("playlistUuid") ?: return null
    val title = data.string("title") ?: data.string("ogTitle") ?: return null
    val cover = data.obj("cover")
    return Playlist(id, title, owner,
        artworkUrl(cover?.string("uri") ?: cover?.array("itemsUri")?.firstOrNull()?.let { (it as? JsonPrimitive)?.content }
            ?: data.string("ogImage")))
}

private fun JsonElement?.asArtist(): Artist? {
    val data = objectOrNull() ?: return null
    val id = data.string("id") ?: return null
    return Artist(id, data.string("name") ?: return null,
        artworkUrl(data.obj("cover")?.string("uri") ?: data.string("coverUri") ?: data.string("ogImage")))
}

private fun JsonElement?.albumTrackList(): List<Track> {
    val data = objectOrNull() ?: return emptyList()
    val tracks = data.array("tracks") ?: data.obj("tracks")?.array("results")
    if (tracks != null) return tracks.mapNotNull { item ->
        val entry = item.objectOrNull() ?: return@mapNotNull null
        (entry.obj("track") ?: entry).asTrack()
    }
    return data.array("volumes").orEmpty().flatMap { volume ->
        (volume as? JsonArray).orEmpty().mapNotNull { item ->
            val entry = item.objectOrNull() ?: return@mapNotNull null
            (entry.obj("track") ?: entry).asTrack()
        }
    }
}


private fun artworkUrl(uri: String?): String? {
    val value = uri?.takeUnless { it.isBlank() } ?: return null
    val https = when {
        value.startsWith("https://") -> value
        value.startsWith("http://") -> "https://" + value.removePrefix("http://")
        else -> "https://" + value.removePrefix("//")
    }
    return https.replace("%%", "600x600")
}

private val artworkClient = HttpClient(Darwin)

internal suspend fun artworkBytes(url: String): ByteArray {
    val response = artworkClient.get(url)
    check(response.status.value in 200..299)
    return response.body()
}
