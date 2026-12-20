package es.mimusica.client.ui

import es.mimusica.client.data.Track
import es.mimusica.client.player.PlayerManager
import es.mimusica.client.player.toMediaItem
import kotlin.random.Random

/**
 * Reproduce una lista de pistas como cola. Si [shuffle] está activo,
 * empieza por una pista al azar (misma semantics que la web).
 */
fun playList(base: String, tracks: List<Track>, startIndex: Int = 0, shuffle: Boolean = false) {
    if (tracks.isEmpty()) return
    val items = tracks.map { it.toMediaItem(base) }
    if (shuffle) {
        PlayerManager.setShuffle(true)
        PlayerManager.playQueue(items, Random.nextInt(items.size))
    } else {
        PlayerManager.playQueue(items, startIndex)
    }
}

/** URL absoluta de portada para una pista. */
fun coverOf(base: String, coverRel: String?): String? =
    coverRel?.let { es.mimusica.client.data.ApiClient.absoluteUrl(base, it) }
