package es.mimusica.client.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import es.mimusica.client.data.ApiClient
import es.mimusica.client.data.Entry
import es.mimusica.client.data.LocalStores
import es.mimusica.client.data.Track
import es.mimusica.client.data.setServerUrl
import es.mimusica.client.data.serverUrlFlow
import es.mimusica.client.data.toEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MusicaViewModel(app: Application) : AndroidViewModel(app) {

    private val stores = LocalStores(app)

    // ------------------------------------------------------------ servidor

    private val _serverUrl = MutableStateFlow<String?>(null)
    val serverUrl: StateFlow<String?> = _serverUrl.asStateFlow()

    private val _urlLoaded = MutableStateFlow(false)
    val urlLoaded: StateFlow<Boolean> = _urlLoaded.asStateFlow()

    // ------------------------------------------------------------ biblioteca

    sealed interface Lib {
        data object Idle : Lib
        data object Loading : Lib
        data class Ready(val tracks: List<Track>) : Lib
        data class Error(val msg: String) : Lib
    }

    private val _lib = MutableStateFlow<Lib>(Lib.Idle)
    val lib: StateFlow<Lib> = _lib.asStateFlow()

    val tracks: List<Track>
        get() = (_lib.value as? Lib.Ready)?.tracks ?: emptyList()

    // ------------------------------------------------------------ filtros

    private val _search = MutableStateFlow("")
    val search: StateFlow<String> = _search.asStateFlow()

    private val _filterArtist = MutableStateFlow<String?>(null)
    val filterArtist: StateFlow<String?> = _filterArtist.asStateFlow()

    private val _filterAlbum = MutableStateFlow<String?>(null)
    val filterAlbum: StateFlow<String?> = _filterAlbum.asStateFlow()

    // ------------------------------------------------------------ favoritos / historial

    private val _favorites = MutableStateFlow<List<Entry>>(emptyList())
    val favorites: StateFlow<List<Entry>> = _favorites.asStateFlow()

    private val _history = MutableStateFlow<List<Entry>>(emptyList())
    val history: StateFlow<List<Entry>> = _history.asStateFlow()

    init {
        viewModelScope.launch {
            app.serverUrlFlow().collect { url ->
                _serverUrl.value = url
                _urlLoaded.value = true
            }
        }
        _favorites.value = stores.loadFavorites()
        _history.value = stores.loadHistory()
    }

    // ------------------------------------------------------------ servidor: acciones

    fun saveUrl(url: String) {
        viewModelScope.launch {
            getApplication<Application>().setServerUrl(ApiClient.normalizeUrl(url))
        }
    }

    fun clearUrl() {
        viewModelScope.launch { getApplication<Application>().setServerUrl(null) }
    }

    fun loadLibrary(url: String) {
        viewModelScope.launch {
            _lib.value = Lib.Loading
            _lib.value = try {
                val tracks = withContext(Dispatchers.IO) { ApiClient.fetchTracks(url) }
                Lib.Ready(tracks)
            } catch (e: Exception) {
                Lib.Error(friendlyError(e))
            }
        }
    }

    suspend fun testConnection(url: String): Result<Int> = withContext(Dispatchers.IO) {
        try {
            Result.success(ApiClient.fetchTracks(url).size)
        } catch (e: Exception) {
            Result.failure(Exception(friendlyError(e)))
        }
    }

    // ------------------------------------------------------------ filtros: acciones

    fun setSearch(q: String) { _search.value = q }

    fun setFilterArtist(name: String?) {
        _filterArtist.value = name
        if (name == null) _filterAlbum.value = null
    }

    fun setFilterAlbum(key: String?) { _filterAlbum.value = key }

    fun clearFilters() {
        _search.value = ""
        _filterArtist.value = null
        _filterAlbum.value = null
    }

    // ------------------------------------------------------------ favoritos

    fun isFavorite(id: String): Boolean = _favorites.value.any { it.id == id }

    fun toggleFavorite(entry: Entry) {
        val cur = _favorites.value
        _favorites.value =
            if (cur.any { it.id == entry.id }) cur.filterNot { it.id == entry.id }
            else listOf(entry) + cur
        viewModelScope.launch(Dispatchers.IO) { stores.saveFavorites(_favorites.value) }
    }

    fun clearFavorites() {
        _favorites.value = emptyList()
        viewModelScope.launch(Dispatchers.IO) { stores.saveFavorites(emptyList()) }
    }

    // ------------------------------------------------------------ historial

    fun recordPlay(track: Track) {
        val entry = track.toEntry()
        val cur = _history.value
        if (cur.firstOrNull()?.id == entry.id) return
        _history.value = (listOf(entry) + cur).take(300)
        viewModelScope.launch(Dispatchers.IO) { stores.saveHistory(_history.value) }
    }

    fun recordPlayById(id: String) {
        tracks.firstOrNull { it.id == id }?.let { recordPlay(it) }
    }

    fun clearHistory() {
        _history.value = emptyList()
        viewModelScope.launch(Dispatchers.IO) { stores.saveHistory(emptyList()) }
    }

    // ------------------------------------------------------------ varios

    private fun friendlyError(e: Exception): String = when {
        e is java.net.SocketTimeoutException -> "Tiempo de espera agotado"
        e is java.net.ConnectException -> "Conexión rechazada por el servidor"
        e.message?.contains("Unable to resolve host") == true -> "No se encuentra el host"
        else -> e.localizedMessage ?: "Error desconocido"
    }
}
