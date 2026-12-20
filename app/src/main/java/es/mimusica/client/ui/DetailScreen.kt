package es.mimusica.client.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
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
import es.mimusica.client.data.AlbumGroup
import es.mimusica.client.data.ArtistGroup
import es.mimusica.client.data.Track
import es.mimusica.client.data.buildAlbums
import es.mimusica.client.data.buildArtists
import es.mimusica.client.data.formatDuration
import es.mimusica.client.data.toEntry
import es.mimusica.client.player.PlayerManager

// ---------------------------------------------------------------- común

@Composable
private fun DetailHero(
    kind: String,
    title: String,
    subtitle: String,
    coverUrl: String?,
    round: Boolean = false,
    onSubtitleClick: (() -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        CoverArt(
            coverUrl,
            modifier = Modifier.size(150.dp),
            shape = if (round) CircleShape else RoundedCornerShape(12.dp),
            iconSize = 44,
        )
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f)) {
            Text(
                kind.uppercase(),
                color = Accent2,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                title,
                color = TextMain,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    subtitle,
                    color = TextDim,
                    fontSize = 12.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (onSubtitleClick != null) Modifier.clickable(onClick = onSubtitleClick) else Modifier,
                )
            }
        }
    }
}

@Composable
private fun DetailActions(
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        GradientPillButton("Reproducir", onPlay)
        GhostPillButton("Aleatorio", onShuffle)
    }
}

private fun subtitleAlbum(a: AlbumGroup): String {
    val dur = formatDuration(a.totalDuration)
    return "${a.artist} · ${a.tracks.size} ${if (a.tracks.size == 1) "pista" else "pistas"}" +
        (if (dur.isNotEmpty()) " · $dur" else "")
}

// ---------------------------------------------------------------- álbum

@Composable
fun AlbumDetailScreen(
    vm: MusicaViewModel,
    base: String,
    albumKey: String,
    onBack: () -> Unit,
    onOpenArtist: (String) -> Unit,
) {
    val lib by vm.lib.collectAsStateWithLifecycle()
    val pState by PlayerManager.state.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val favIds = remember(favorites) { favorites.map { it.id }.toSet() }

    BackHandler(onBack = onBack)

    val tracks = (lib as? MusicaViewModel.Lib.Ready)?.tracks.orEmpty()
    val album = remember(tracks, albumKey) {
        buildAlbums(tracks).firstOrNull { it.key == albumKey }
    }

    if (album == null) {
        // biblioteca aún no cargada o álbum desaparecido
        Column(Modifier.fillMaxSize()) {
            DetailBackBar(onBack)
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                androidx.compose.material3.CircularProgressIndicator(color = Accent)
            }
        }
        return
    }

    Column(Modifier.fillMaxSize()) {
        DetailBackBar(onBack)
        DetailHero(
            kind = "Álbum",
            title = album.album,
            subtitle = subtitleAlbum(album),
            coverUrl = coverOf(base, album.cover),
            onSubtitleClick = { onOpenArtist(album.artist) },
        )
        DetailActions(
            onPlay = { playList(base, album.tracks, 0) },
            onShuffle = { playList(base, album.tracks, shuffle = true) },
        )
        Text(
            "Pistas",
            color = TextMain,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp),
        )
        LazyColumn(
            contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 24.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(album.tracks, key = { "d_" + it.id }) { t ->
                val idx = album.tracks.indexOf(t)
                TrackRow(
                    id = t.id,
                    number = t.track ?: (idx + 1),
                    title = t.title,
                    subtitle = t.artistName,
                    coverUrl = coverOf(base, t.cover),
                    durationSec = t.duration,
                    isCurrent = pState.currentId == t.id,
                    isPlaying = pState.playing && pState.currentId == t.id,
                    isFav = favIds.contains(t.id),
                    onPlay = {
                        if (pState.currentId == t.id) PlayerManager.togglePlayPause()
                        else playList(base, album.tracks, idx)
                    },
                    onFav = { vm.toggleFavorite(t.toEntry()) },
                )
            }
        }
    }
}

// ---------------------------------------------------------------- artista

@Composable
fun ArtistDetailScreen(
    vm: MusicaViewModel,
    base: String,
    artistName: String,
    onBack: () -> Unit,
    onOpenAlbum: (String) -> Unit,
) {
    val lib by vm.lib.collectAsStateWithLifecycle()
    val pState by PlayerManager.state.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val favIds = remember(favorites) { favorites.map { it.id }.toSet() }

    BackHandler(onBack = onBack)

    val tracks = (lib as? MusicaViewModel.Lib.Ready)?.tracks.orEmpty()
    val artist = remember(tracks, artistName) {
        buildArtists(tracks).firstOrNull { it.name == artistName }
    }

    if (artist == null) {
        Column(Modifier.fillMaxSize()) {
            DetailBackBar(onBack)
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                androidx.compose.material3.CircularProgressIndicator(color = Accent)
            }
        }
        return
    }

    Column(Modifier.fillMaxSize()) {
        DetailBackBar(onBack)
        DetailHero(
            kind = "Artista",
            title = artist.name,
            subtitle = "${artist.albums.size} ${if (artist.albums.size == 1) "álbum" else "álbumes"} · ${artist.tracks.size} canciones",
            coverUrl = coverOf(base, artist.cover),
            round = true,
        )
        DetailActions(
            onPlay = { playList(base, artist.tracks, 0) },
            onShuffle = { playList(base, artist.tracks, shuffle = true) },
        )
        LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            // rejilla de álbumes (2 por fila, no lazy: pocos por artista)
            item(key = "albums_grid") {
                val albums = artist.albums
                Column(Modifier.padding(horizontal = 12.dp)) {
                    Text(
                        "Álbumes",
                        color = TextMain,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                    albums.chunked(2).forEach { row ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            row.forEach { a ->
                                AlbumMiniCard(
                                    album = a,
                                    coverUrl = coverOf(base, a.cover),
                                    onClick = { onOpenAlbum(a.key) },
                                    onPlay = { playList(base, a.tracks, 0) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
            item(key = "songs_header") {
                Text(
                    "Canciones",
                    color = TextMain,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 4.dp),
                )
            }
            items(artist.tracks, key = { "at_" + it.id }) { t ->
                val idx = artist.tracks.indexOf(t)
                TrackRow(
                    id = t.id,
                    number = t.track ?: (idx + 1),
                    title = t.title,
                    subtitle = t.albumName,
                    coverUrl = coverOf(base, t.cover),
                    durationSec = t.duration,
                    isCurrent = pState.currentId == t.id,
                    isPlaying = pState.playing && pState.currentId == t.id,
                    isFav = favIds.contains(t.id),
                    onPlay = {
                        if (pState.currentId == t.id) PlayerManager.togglePlayPause()
                        else playList(base, artist.tracks, idx)
                    },
                    onFav = { vm.toggleFavorite(t.toEntry()) },
                )
            }
        }
    }
}

@Composable
private fun AlbumMiniCard(
    album: AlbumGroup,
    coverUrl: String?,
    onClick: () -> Unit,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(BgSoft)
            .clickable(onClick = onClick)
            .padding(8.dp),
    ) {
        Box {
            CoverArt(
                coverUrl,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
                shape = RoundedCornerShape(8.dp),
                iconSize = 26,
            )
            GradientIconButton(
                onClick = onPlay,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(4.dp, 4.dp),
                size = 34,
            ) {
                Icon(Icons.Rounded.PlayArrow, "Reproducir", tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            album.album,
            color = TextMain,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            "${album.tracks.size} ${if (album.tracks.size == 1) "pista" else "pistas"}",
            color = TextDim,
            fontSize = 11.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun DetailBackBar(onBack: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.Rounded.ArrowBack, "Atrás", tint = TextMain)
        }
    }
}
