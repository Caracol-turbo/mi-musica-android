package es.mimusica.client.data

import android.net.Uri
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

object ApiClient {

    val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    /**
     * Normaliza la dirección escrita por el usuario:
     *  - añade http:// si falta el esquema
     *  - quita barras finales
     *  - añade el puerto 5000 si no se indica ninguno
     */
    fun normalizeUrl(input: String): String {
        var u = input.trim()
        if (u.isEmpty()) return ""
        if (!u.startsWith("http://") && !u.startsWith("https://")) u = "http://$u"
        while (u.endsWith("/")) u = u.dropLast(1)
        val hostPart = u.substringAfter("://").substringBefore("/")
        if (!hostPart.contains(":")) u += ":5000"
        return u
    }

    fun fetchTracks(baseUrl: String): List<Track> {
        val req = Request.Builder().url("$baseUrl/api/tracks").get().build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw Exception("El servidor respondió HTTP ${resp.code}")
            val body = resp.body?.string() ?: throw Exception("Respuesta vacía del servidor")
            return parseTracks(body)
        }
    }

    /**
     * Letra de una pista: GET /api/lyrics/<id>. El servicio delega en LRCLIB
     * y cachea el resultado en disco, así que cada pista se consulta una vez.
     */
    fun fetchLyrics(baseUrl: String, trackId: String): Lyrics {
        val encoded = trackId.trimStart('/').split("/").joinToString("/") { Uri.encode(it) }
        val req = Request.Builder().url("${baseUrl.trimEnd('/')}/api/lyrics/$encoded").get().build()
        http.newCall(req).execute().use { resp ->
            return parseLyrics(resp.code, resp.body?.string() ?: "")
        }
    }

    /**
     * URL absoluta para una ruta relativa de la API, codificando cada segmento
     * de ruta (espacios, acentos, …). Ya devuelve la URL si es absoluta.
     */
    fun absoluteUrl(baseUrl: String, rel: String): String {
        if (rel.startsWith("http://") || rel.startsWith("https://")) return rel
        val encoded = rel.trimStart('/').split("/").joinToString("/") { Uri.encode(it) }
        return "${baseUrl.trimEnd('/')}/$encoded"
    }
}
