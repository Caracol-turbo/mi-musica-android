package es.mimusica.client.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.mimusica.client.data.Track
import es.mimusica.client.data.buildAlbums
import es.mimusica.client.data.filterTracks
import es.mimusica.client.data.toEntry
import es.mimusica.client.player.PlayerManager

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun SongsScreen(
    vm: MusicaViewModel,
    base: String,
    onOpenArtist: (String) -> Unit,
    onOpenAlbum: (String) -> Unit,
) {
    val lib by vm.lib.collectAsStateWithLifecycle()
    val search by vm.search.collectAsStateWithLifecycle()
    val fArtist by vm.filterArtist.collectAsStateWithLifecycle()
    val fAlbum by vm.filterAlbum.collectAsStateWithLifecycle()
    val pState by PlayerManager.state.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val favIds = remember(favorites) { favorites.map { it.id }.toSet() }

    val tracks = (lib as? MusicaViewModel.Lib.Ready)?.tracks.orEmpty()
    val visible = remember(tracks, search, fArtist, fAlbum) {
        filterTracks(tracks, search, fArtist, fAlbum)
    }
    val listState = rememberLazyListState()

    Column(Modifier.fillMaxSize()) {
        SearchAndFilters(vm, tracks, search, fArtist, fAlbum)

        when (val l = lib) {
            is MusicaViewModel.Lib.Loading, MusicaViewModel.Lib.Idle ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Accent)
                }

            is MusicaViewModel.Lib.Error ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyState(
                        "⚠️",
                        "No se pudo cargar la biblioteca",
                        "${l.msg}\nRevisa la dirección en Ajustes",
                    )
                }

            is MusicaViewModel.Lib.Ready -> {
                if (visible.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        EmptyState(
                            "🔍",
                            "Sin resultados",
                            if (tracks.isEmpty())
                                "La biblioteca del servidor está vacía"
                            else
                                "Prueba con otro término o quita los filtros",
                        )
                    }
                } else {
                    val grouped = remember(visible) { visible.groupBy { it.artistName } }
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 24.dp),
                    ) {
                        grouped.forEach { (artist, list) ->
                            stickyHeader(key = "h_$artist") {
                                ArtistHeader(
                                    name = artist,
                                    coverUrl = coverOf(base, list.firstNotNullOfOrNull { it.cover }),
                                    albumCount = list.map { it.albumName }.distinct().size,
                                )
                            }
                            items(list, key = { "t_" + it.id }) { t ->
                                val idx = visible.indexOf(t)
                                TrackRow(
                                    id = t.id,
                                    number = t.track ?: (idx + 1),
                                    title = t.title,
                                    subtitle = "${t.artistName} · ${t.albumName}",
                                    coverUrl = coverOf(base, t.cover),
                                    durationSec = t.duration,
                                    isCurrent = pState.currentId == t.id,
                                    isPlaying = pState.playing && pState.currentId == t.id,
                                    isFav = favIds.contains(t.id),
                                    onPlay = {
                                        if (pState.currentId == t.id) PlayerManager.togglePlayPause()
                                        else playList(base, visible, idx)
                                    },
                                    onFav = { vm.toggleFavorite(t.toEntry()) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchAndFilters(
    vm: MusicaViewModel,
    allTracks: List<Track>,
    search: String,
    fArtist: String?,
    fAlbum: String?,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Bg)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TextField(
            value = search,
            onValueChange = vm::setSearch,
            placeholder = { Text("Buscar título, artista o álbum…", color = TextDim) },
            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = TextDim) },
            trailingIcon = {
                if (search.isNotEmpty()) {
                    IconButton(onClick = { vm.setSearch("") }) {
                        Icon(Icons.Rounded.Close, "Limpiar", tint = TextDim, modifier = Modifier.size(18.dp))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(999.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = BgElev,
                unfocusedContainerColor = BgElev,
                focusedTextColor = TextMain,
                unfocusedTextColor = TextMain,
                cursorColor = Accent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        val artists = remember(allTracks) {
            allTracks.map { it.artistName }.distinct().sortedBy { it.lowercase() }
        }
        val albumPool = remember(allTracks, fArtist) {
            if (fArtist == null) allTracks else allTracks.filter { it.artistName == fArtist }
        }
        val albums = remember(albumPool) { buildAlbums(albumPool) }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterDropdown(
                label = "Artista",
                placeholder = "Todos los artistas",
                value = fArtist,
                options = artists,
                display = { it },
                onSelect = { vm.setFilterArtist(it) },
                modifier = Modifier.weight(1f),
            )
            FilterDropdown(
                label = "Álbum",
                placeholder = "Todos los álbumes",
                value = fAlbum,
                options = albums.map { it.key },
                display = { key ->
                    val a = albums.firstOrNull { it.key == key }
                    "${a?.album ?: ""} (${a?.tracks?.size ?: 0})"
                },
                onSelect = { vm.setFilterAlbum(it) },
                modifier = Modifier.weight(1f),
            )
        }

        if (search.isNotEmpty() || fArtist != null || fAlbum != null) {
            TextButton(
                onClick = { vm.clearFilters() },
                modifier = Modifier.height(30.dp),
                contentPadding = PaddingValues(0.dp),
            ) {
                Text(
                    "✕ limpiar filtros",
                    color = Accent2,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterDropdown(
    label: String,
    placeholder: String,
    value: String?,
    options: List<String>,
    display: (String) -> String,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier,
    ) {
        TextField(
            value = value?.let { display(it) } ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text(label, fontSize = 12.sp) },
            placeholder = { Text(placeholder, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = BgElev,
                unfocusedContainerColor = BgElev,
                focusedTextColor = TextMain,
                unfocusedTextColor = TextMain,
                cursorColor = Accent,
                focusedLabelColor = Accent,
                unfocusedLabelColor = TextDim,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(placeholder, fontSize = 13.5.sp) },
                onClick = { onSelect(null); expanded = false },
            )
            options.forEach { opt ->
                DropdownMenuItem(
                    text = {
                        Text(
                            display(opt),
                            fontSize = 13.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (opt == value) Accent else TextMain,
                        )
                    },
                    onClick = { onSelect(opt); expanded = false },
                )
            }
        }
    }
}
