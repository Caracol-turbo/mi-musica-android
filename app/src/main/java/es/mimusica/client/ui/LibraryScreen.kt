package es.mimusica.client.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.mimusica.client.data.Entry
import es.mimusica.client.player.PlayerManager
import es.mimusica.client.player.toMediaItem

/** Biblioteca: Favoritos + Recientes (historial). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryScreen(vm: MusicaViewModel, base: String) {
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    val pState by PlayerManager.state.collectAsStateWithLifecycle()

    var confirmClearFavs by remember { mutableStateOf(false) }
    var confirmClearHist by remember { mutableStateOf(false) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 24.dp),
    ) {
        // ------------------------------------------------ favoritos
        stickyHeader(key = "h_fav") {
            SectionHeaderRow(
                title = "Favoritos",
                count = favorites.size,
                action = if (favorites.isNotEmpty()) {
                    { confirmClearFavs = true }
                } else null,
                actionText = "Vaciar",
            )
        }
        if (favorites.isEmpty()) {
            item("fav_empty") {
                EmptyState(
                    "❤️",
                    "Sin favoritos todavía",
                    "Toca el corazón en cualquier canción para guardarla aquí",
                )
            }
        } else {
            items(favorites, key = { "f_" + it.id }) { e ->
                EntryRow(
                    entry = e,
                    base = base,
                    number = favorites.indexOf(e) + 1,
                    isCurrent = pState.currentId == e.id,
                    isPlaying = pState.playing && pState.currentId == e.id,
                    isFav = true,
                    onPlay = {
                        if (pState.currentId == e.id) PlayerManager.togglePlayPause()
                        else playEntries(base, favorites, favorites.indexOf(e))
                    },
                    onFav = { vm.toggleFavorite(e) },
                )
            }
        }

        // ------------------------------------------------ recientes
        stickyHeader(key = "h_hist") {
            SectionHeaderRow(
                title = "Recientes",
                count = history.size,
                action = if (history.isNotEmpty()) {
                    { confirmClearHist = true }
                } else null,
                actionText = "Vaciar",
            )
        }
        if (history.isEmpty()) {
            item("hist_empty") {
                EmptyState(
                    "🕘",
                    "Sin reproducciones recientes",
                    "Las canciones que escuches aparecerán aquí automáticamente",
                )
            }
        } else {
            items(history, key = { "hs_" + it.id + "_" + it.ts }) { e ->
                EntryRow(
                    entry = e,
                    base = base,
                    number = history.indexOf(e) + 1,
                    isCurrent = pState.currentId == e.id,
                    isPlaying = pState.playing && pState.currentId == e.id,
                    isFav = favorites.any { it.id == e.id },
                    onPlay = {
                        if (pState.currentId == e.id) PlayerManager.togglePlayPause()
                        else playEntries(base, history, history.indexOf(e))
                    },
                    onFav = { vm.toggleFavorite(e) },
                )
            }
        }
    }

    if (confirmClearFavs) {
        ConfirmDialog(
            title = "¿Vaciar favoritos?",
            text = "Se eliminarán ${favorites.size} favoritos. Esta acción no se puede deshacer.",
            onConfirm = { vm.clearFavorites(); confirmClearFavs = false },
            onDismiss = { confirmClearFavs = false },
        )
    }
    if (confirmClearHist) {
        ConfirmDialog(
            title = "¿Vaciar historial?",
            text = "Se borrarán las ${history.size} reproducciones recientes.",
            onConfirm = { vm.clearHistory(); confirmClearHist = false },
            onDismiss = { confirmClearHist = false },
        )
    }
}

/** Reproduce una lista de entradas guardadas (favoritos/historial). */
private fun playEntries(base: String, entries: List<Entry>, startIndex: Int) {
    val items = entries.map { e ->
        es.mimusica.client.data.Track(
            id = e.id, url = e.url, title = e.title, artist = e.artist,
            album = e.album, duration = e.duration, track = null, disk = null, cover = e.cover,
        ).toMediaItem(base)
    }
    PlayerManager.playQueue(items, startIndex)
}

@Composable
private fun EntryRow(
    entry: Entry,
    base: String,
    number: Int,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFav: Boolean,
    onPlay: () -> Unit,
    onFav: () -> Unit,
) {
    TrackRow(
        id = entry.id,
        number = number,
        title = entry.title,
        subtitle = "${entry.artist} · ${entry.album}",
        coverUrl = coverOf(base, entry.cover),
        durationSec = entry.duration,
        isCurrent = isCurrent,
        isPlaying = isPlaying,
        isFav = isFav,
        onPlay = onPlay,
        onFav = onFav,
    )
}

@Composable
private fun SectionHeaderRow(
    title: String,
    count: Int,
    actionText: String? = null,
    action: (() -> Unit)? = null,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = 10.dp, end = 4.dp, top = 10.dp, bottom = 4.dp),
    ) {
        androidx.compose.foundation.layout.Row(
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            Text(
                title,
                color = TextMain,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "  $count",
                color = TextDim,
                fontSize = 13.sp,
            )
            if (action != null && actionText != null) {
                androidx.compose.foundation.layout.Spacer(
                    Modifier.weight(1f),
                )
                TextButton(onClick = action) {
                    Text(actionText, color = Accent2, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    text: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgElev,
        title = { Text(title, color = TextMain) },
        text = { Text(text, color = TextDim) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Vaciar", color = Accent2, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = TextDim) }
        },
    )
}
