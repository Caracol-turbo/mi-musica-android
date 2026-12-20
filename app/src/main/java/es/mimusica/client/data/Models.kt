package es.mimusica.client.data

import org.json.JSONArray
import org.json.JSONObject

const val UNKNOWN_ARTIST = "Artista desconocido"
const val NO_ALBUM = "Sin álbum"

/** Una pista tal y como la devuelve el servicio (GET /api/tracks). */
data class Track(
    val id: String,
    val url: String,        // relativa: /stream/...
    val title: String,
    val artist: String,
    val album: String,
    val duration: Int?,     // segundos
    val track: Int?,        // número de pista en el álbum
    val disk: Int?,         // número de disco
    val cover: String?,     // relativa: /api/cover/...
) {
    val artistName: String get() = artist.ifBlank { UNKNOWN_ARTIST }
    val albumName: String get() = album.ifBlank { NO_ALBUM }
}

data class AlbumGroup(
    val key: String,
    val artist: String,
    val album: String,
    val cover: String?,
    val tracks: List<Track>,
    val totalDuration: Int,
)

data class ArtistGroup(
    val name: String,
    val cover: String?,
    val tracks: List<Track>,
    val albums: List<AlbumGroup>,
)

/** Instantánea persistible de una pista (favoritos e historial). */
data class Entry(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val duration: Int?,
    val url: String,
    val cover: String?,
    val ts: Long,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("artist", artist)
        put("album", album)
        put("duration", duration ?: JSONObject.NULL)
        put("url", url)
        put("cover", cover ?: JSONObject.NULL)
        put("ts", ts)
    }

    companion object {
        fun fromJson(o: JSONObject): Entry = Entry(
            id = o.optString("id"),
            title = o.optString("title"),
            artist = o.optString("artist"),
            album = o.optString("album"),
            duration = if (o.isNull("duration")) null else o.optInt("duration"),
            url = o.optString("url"),
            cover = o.optString("cover").ifBlank { null },
            ts = o.optLong("ts"),
        )
    }
}

fun Track.toEntry(ts: Long = System.currentTimeMillis()) = Entry(
    id = id, title = title, artist = artistName, album = albumName,
    duration = duration, url = url, cover = cover, ts = ts,
)

// ---------------------------------------------------------------- agrupación

fun albumKeyOf(t: Track): String = t.artistName + "\u0000" + t.albumName

fun buildAlbums(tracks: List<Track>): List<AlbumGroup> {
    val map = LinkedHashMap<String, AlbumGroup>()
    for (t in tracks) {
        val key = albumKeyOf(t)
        val g = map[key]
        map[key] = if (g == null) {
            AlbumGroup(key, t.artistName, t.albumName, t.cover, listOf(t), t.duration ?: 0)
        } else {
            g.copy(
                tracks = g.tracks + t,
                cover = g.cover ?: t.cover,
                totalDuration = g.totalDuration + (t.duration ?: 0),
            )
        }
    }
    return map.values.sortedWith(compareBy({ it.artist.lowercase() }, { it.album.lowercase() }))
}

fun buildArtists(tracks: List<Track>): List<ArtistGroup> {
    val albums = buildAlbums(tracks)
    val map = LinkedHashMap<String, MutableList<AlbumGroup>>()
    for (a in albums) map.getOrPut(a.artist) { mutableListOf() }.add(a)
    return map.entries.map { (name, als) ->
        ArtistGroup(
            name = name,
            cover = als.firstNotNullOfOrNull { it.cover },
            tracks = als.flatMap { it.tracks },
            albums = als,
        )
    }.sortedBy { it.name.lowercase() }
}

// ---------------------------------------------------------------- filtrado

fun filterTracks(
    tracks: List<Track>,
    q: String,
    artist: String?,
    albumKey: String?,
): List<Track> {
    val query = q.trim().lowercase()
    return tracks.filter { t ->
        if (artist != null && t.artistName != artist) return@filter false
        if (albumKey != null && albumKeyOf(t) != albumKey) return@filter false
        if (query.isNotEmpty()) {
            val hay = (t.title + " " + t.artistName + " " + t.albumName).lowercase()
            if (!hay.contains(query)) return@filter false
        }
        true
    }
}

// ---------------------------------------------------------------- varios

fun formatDuration(sec: Int?): String {
    if (sec == null || sec <= 0) return ""
    val h = sec / 3600
    val m = (sec % 3600) / 60
    val s = sec % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

fun formatMs(ms: Long): String {
    if (ms <= 0) return "0:00"
    val total = ms / 1000
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

// ---------------------------------------------------------------- parsing

fun parseTracks(json: String): List<Track> {
    val root = JSONObject(json)
    val arr: JSONArray = root.optJSONArray("tracks") ?: JSONArray()
    val out = ArrayList<Track>(arr.length())
    for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        out.add(
            Track(
                id = o.optString("id"),
                url = o.optString("url"),
                title = o.optString("title"),
                artist = o.optString("artist"),
                album = o.optString("album"),
                duration = if (o.isNull("duration")) null else o.optInt("duration"),
                track = if (o.isNull("track")) null else o.optInt("track"),
                disk = if (o.isNull("disk")) null else o.optInt("disk"),
                cover = o.optString("cover").ifBlank { null },
            )
        )
    }
    return out
}
