package es.mimusica.client.data

import android.content.Context
import org.json.JSONArray
import java.io.File

/**
 * Favoritos e historial: JSON local con escritura atómica (tmp + rename).
 * Se guardan instantáneas completas para que sigan visibles aunque cambie
 * la biblioteca del servidor.
 */
class LocalStores(context: Context) {

    private val favFile = File(context.filesDir, "favorites.json")
    private val histFile = File(context.filesDir, "history.json")

    fun loadFavorites(): List<Entry> = readList(favFile)
    fun saveFavorites(list: List<Entry>) = writeList(favFile, list)

    fun loadHistory(): List<Entry> = readList(histFile)
    fun saveHistory(list: List<Entry>) = writeList(histFile, list)

    private fun readList(f: File): List<Entry> = try {
        if (!f.exists()) emptyList()
        else {
            val arr = JSONArray(f.readText())
            (0 until arr.length()).mapNotNull { i ->
                arr.optJSONObject(i)?.let { Entry.fromJson(it) }
            }
        }
    } catch (_: Exception) {
        emptyList()
    }

    private fun writeList(f: File, list: List<Entry>) {
        try {
            val arr = JSONArray()
            list.forEach { arr.put(it.toJson()) }
            val tmp = File(f.parentFile, f.name + ".tmp")
            tmp.writeText(arr.toString())
            if (!tmp.renameTo(f)) {
                f.writeText(arr.toString())
                tmp.delete()
            }
        } catch (_: Exception) {
            // sin persistencia local; la app sigue funcionando
        }
    }
}
