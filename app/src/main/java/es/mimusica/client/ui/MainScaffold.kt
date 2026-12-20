package es.mimusica.client.ui

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.mimusica.client.player.PlayerManager
import es.mimusica.client.player.PlayerUiState
import kotlin.math.roundToInt

/** Ruta de detalle: álbum (clave codificada) o artista (nombre). */
data class DetailRoute(val albumKey: String? = null, val artistName: String? = null)

@Composable
fun MainScaffold(vm: MusicaViewModel) {
    val url by vm.serverUrl.collectAsStateWithLifecycle()
    val base = url ?: return
    val playerState by PlayerManager.state.collectAsStateWithLifecycle()

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var detail by rememberSaveable { mutableStateOf<DetailRoute?>(null) }
    var showFullPlayer by rememberSaveable { mutableStateOf(false) }
    var showLyrics by rememberSaveable { mutableStateOf(false) }

    // portada de la pista actual (buscada en la biblioteca)
    val libTracks by vm.lib.collectAsStateWithLifecycle()
    val currentCover = remember(playerState.currentId, libTracks) {
        val t = (libTracks as? MusicaViewModel.Lib.Ready)?.tracks
            ?.firstOrNull { it.id == playerState.currentId }
        t?.cover?.let { ApiClientAbsolute(base, it) }
    }

    fun openAlbum(key: String) {
        detail = DetailRoute(albumKey = Uri.encode(key))
    }

    fun openArtist(name: String) {
        detail = DetailRoute(artistName = name)
    }

    Scaffold(
        containerColor = Bg,
        bottomBar = {
            Column {
                if (playerState.itemCount > 0) {
                    MiniPlayer(
                        state = playerState,
                        coverUrl = currentCover,
                        onClick = { showFullPlayer = true },
                    )
                }
                NavigationBar(containerColor = BgSoft) {
                    NavigationBarItem(
                        selected = tab == 0 && detail == null,
                        onClick = { tab = 0; detail = null },
                        icon = { Icon(Icons.Rounded.MusicNote, null) },
                        label = { Text("Canciones", fontSize = 11.sp) },
                    )
                    NavigationBarItem(
                        selected = tab == 1 && detail == null,
                        onClick = { tab = 1; detail = null },
                        icon = { Icon(Icons.Rounded.Album, null) },
                        label = { Text("Álbumes", fontSize = 11.sp) },
                    )
                    NavigationBarItem(
                        selected = tab == 2 && detail == null,
                        onClick = { tab = 2; detail = null },
                        icon = { Icon(Icons.Rounded.Person, null) },
                        label = { Text("Artistas", fontSize = 11.sp) },
                    )
                    NavigationBarItem(
                        selected = tab == 3 && detail == null,
                        onClick = { tab = 3; detail = null },
                        icon = { Icon(Icons.Rounded.Favorite, null) },
                        label = { Text("Biblioteca", fontSize = 11.sp) },
                    )
                    NavigationBarItem(
                        selected = tab == 4,
                        onClick = { tab = 4; detail = null },
                        icon = { Icon(Icons.Rounded.Settings, null) },
                        label = { Text("Ajustes", fontSize = 11.sp) },
                    )
                }
            }
        },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            val d = detail
            when {
                d != null && d.albumKey != null -> AlbumDetailScreen(
                    vm = vm,
                    base = base,
                    albumKey = Uri.decode(d.albumKey),
                    onBack = { detail = null },
                    onOpenArtist = { openArtist(it) },
                )
                d != null && d.artistName != null -> ArtistDetailScreen(
                    vm = vm,
                    base = base,
                    artistName = d.artistName,
                    onBack = { detail = null },
                    onOpenAlbum = { openAlbum(it) },
                )
                tab == 0 -> SongsScreen(vm, base, ::openArtist, ::openAlbum)
                tab == 1 -> AlbumsScreen(vm, base, ::openAlbum)
                tab == 2 -> ArtistsScreen(vm, base, ::openArtist)
                tab == 3 -> LibraryScreen(vm, base)
                tab == 4 -> SettingsScreen(vm)
            }
        }
    }

    if (showFullPlayer && playerState.itemCount > 0) {
        FullPlayerScreen(
            vm = vm,
            base = base,
            state = playerState,
            coverUrl = currentCover,
            onLyrics = { showLyrics = true },
            onClose = { showFullPlayer = false; showLyrics = false },
        )
    }

    val curId = playerState.currentId
    if (showLyrics && curId != null) {
        LyricsScreen(
            base = base,
            trackId = curId,
            title = playerState.currentTitle,
            artist = playerState.currentArtist,
            coverUrl = currentCover,
            onClose = { showLyrics = false },
        )
    }
}

/** helper para no repetir ApiClient.absoluteUrl */
private fun ApiClientAbsolute(base: String, rel: String) =
    es.mimusica.client.data.ApiClient.absoluteUrl(base, rel)

// ---------------------------------------------------------------- mini player

@Composable
private fun MiniPlayer(
    state: PlayerUiState,
    coverUrl: String?,
    onClick: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(BgSoft)
            .clickable(onClick = onClick),
    ) {
        // línea de progreso
        val pct = if (state.durationMs > 0)
            (state.positionMs.toFloat() / state.durationMs * 100).roundToInt().coerceIn(0, 100)
        else 0
        Box(
            Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(Color(0xFF2C2C3D))
        ) {
            Box(
                Modifier
                    .fillMaxWidth(pct / 100f)
                    .height(3.dp)
                    .background(BrandGradient)
            )
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CoverArt(coverUrl, modifier = Modifier.size(42.dp), shape = RoundedCornerShape(8.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = state.currentTitle ?: "—",
                    color = TextMain,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = state.currentArtist ?: "",
                    color = TextDim,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(6.dp))
            GradientIconButton(
                onClick = { PlayerManager.togglePlayPause() },
                size = 40,
            ) {
                Icon(
                    imageVector = if (state.playing || state.buffering) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (state.playing) "Pausa" else "Reproducir",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(4.dp))
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable { PlayerManager.next() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.SkipNext, "Siguiente", tint = TextMain, modifier = Modifier.size(22.dp))
            }
        }
    }
}
