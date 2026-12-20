package es.mimusica.client.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.mimusica.client.data.buildAlbums
import es.mimusica.client.data.filterTracks
import es.mimusica.client.player.PlayerManager
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.IconButton
import androidx.compose.ui.text.input.ImeAction

@Composable
fun AlbumsScreen(
    vm: MusicaViewModel,
    base: String,
    onOpenAlbum: (String) -> Unit,
) {
    val lib by vm.lib.collectAsStateWithLifecycle()
    val search by vm.search.collectAsStateWithLifecycle()
    val pState by PlayerManager.state.collectAsStateWithLifecycle()

    val tracks = (lib as? MusicaViewModel.Lib.Ready)?.tracks.orEmpty()
    val visible = remember(tracks, search) { filterTracks(tracks, search, null, null) }
    val albums = remember(visible) { buildAlbums(visible) }

    Column(Modifier.fillMaxSize()) {
        SimpleSearchBar(vm, search)
        when (lib) {
            is MusicaViewModel.Lib.Loading, MusicaViewModel.Lib.Idle ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Accent)
                }

            is MusicaViewModel.Lib.Error ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyState("⚠️", "Error al cargar", (lib as MusicaViewModel.Lib.Error).msg)
                }

            is MusicaViewModel.Lib.Ready -> {
                if (albums.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        EmptyState("💿", "Sin álbumes", if (tracks.isEmpty()) "La biblioteca está vacía" else "Sin resultados para la búsqueda")
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(160.dp),
                        contentPadding = PaddingValues(12.dp, 4.dp, 12.dp, 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(albums, key = { "a_" + it.key }) { a ->
                            val isCurrentAlbum = pState.currentAlbum == a.album &&
                                a.tracks.any { it.id == pState.currentId }
                            Column(
                                Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(BgSoft)
                                    .clickable { onOpenAlbum(a.key) }
                                    .padding(10.dp),
                            ) {
                                Box {
                                    CoverArt(
                                        coverOf(base, a.cover),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        iconSize = 34,
                                    )
                                    // botón play flotante
                                    GradientIconButton(
                                        onClick = { playList(base, a.tracks, 0) },
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .offset(6.dp, 6.dp),
                                        size = 40,
                                    ) {
                                        Icon(
                                            Icons.Rounded.PlayArrow, "Reproducir",
                                            tint = Color.White, modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    a.album,
                                    color = if (isCurrentAlbum) Color(0xFFC4B0FF) else TextMain,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "${a.artist} · ${a.tracks.size} ${if (a.tracks.size == 1) "pista" else "pistas"}",
                                    color = TextDim,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Buscador simple compartido (álbumes / artistas / biblioteca). */
@Composable
fun SimpleSearchBar(vm: MusicaViewModel, search: String) {
    TextField(
        value = search,
        onValueChange = vm::setSearch,
        placeholder = { Text("Buscar…", color = TextDim) },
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
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = BgElev,
            unfocusedContainerColor = BgElev,
            focusedTextColor = TextMain,
            unfocusedTextColor = TextMain,
            cursorColor = Accent,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
}
