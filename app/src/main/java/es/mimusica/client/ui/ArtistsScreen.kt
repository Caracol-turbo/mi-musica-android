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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.mimusica.client.data.buildArtists
import es.mimusica.client.data.filterTracks

@Composable
fun ArtistsScreen(
    vm: MusicaViewModel,
    base: String,
    onOpenArtist: (String) -> Unit,
) {
    val lib by vm.lib.collectAsStateWithLifecycle()
    val search by vm.search.collectAsStateWithLifecycle()

    val tracks = (lib as? MusicaViewModel.Lib.Ready)?.tracks.orEmpty()
    val visible = remember(tracks, search) { filterTracks(tracks, search, null, null) }
    val artists = remember(visible) { buildArtists(visible) }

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
                if (artists.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        EmptyState("🎤", "Sin artistas", if (tracks.isEmpty()) "La biblioteca está vacía" else "Sin resultados para la búsqueda")
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(140.dp),
                        contentPadding = PaddingValues(12.dp, 4.dp, 12.dp, 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(artists, key = { "ar_" + it.name }) { a ->
                            Column(
                                Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(BgSoft)
                                    .clickable { onOpenArtist(a.name) }
                                    .padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                CoverArt(
                                    coverOf(base, a.cover),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f),
                                    shape = CircleShape,
                                    iconSize = 30,
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    a.name,
                                    color = TextMain,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "${a.albums.size} ${if (a.albums.size == 1) "álbum" else "álbumes"} · ${a.tracks.size} canciones",
                                    color = TextDim,
                                    fontSize = 11.sp,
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
