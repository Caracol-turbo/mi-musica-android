package es.mimusica.client.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mimusica")

private val KEY_SERVER_URL = stringPreferencesKey("server_url")

/** Dirección del servicio (null = sin configurar). */
fun Context.serverUrlFlow(): Flow<String?> =
    dataStore.data.map { it[KEY_SERVER_URL] }

suspend fun Context.setServerUrl(url: String?) {
    dataStore.edit { prefs ->
        if (url.isNullOrBlank()) prefs.remove(KEY_SERVER_URL)
        else prefs[KEY_SERVER_URL] = url
    }
}
