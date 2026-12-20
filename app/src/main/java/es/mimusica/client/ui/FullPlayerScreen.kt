package es.mimusica.client.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.mimusica.client.data.formatMs
import es.mimusica.client.data.toEntry
import es.mimusica.client.player.PlayerManager
import es.mimusica.client.player.PlayerUiState

@Composable
fun FullPlayerScreen(
    vm: MusicaViewModel,
    base: String,
    state: PlayerUiState,
    coverUrl: String?,
    onLyrics: () -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)

    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val favIds = remember(favorites) { favorites.map { it.id }.toSet() }
    val currentEntry = remember(state.currentId, favorites, vm.tracks) {
        (vm.tracks.firstOrNull { it.id == state.currentId }?.toEntry())
            ?: favorites.firstOrNull { it.id == state.currentId }
    }

    // scrubbing local del seekbar
    var scrubbing by remember { mutableStateOf(false) }
    var scrubPos by remember { mutableFloatStateOf(0f) }
    val durationMs = state.durationMs.toFloat().coerceAtLeast(1f)
    val sliderValue = if (scrubbing) scrubPos
    else state.positionMs.toFloat().coerceIn(0f, durationMs)

    Box(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .background(Brush.verticalGradient(listOf(BgElev, Bg))),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // cabecera: cerrar + favorito
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.KeyboardArrowDown, "Cerrar", tint = TextMain, modifier = Modifier.size(30.dp))
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onLyrics) {
                    Icon(Icons.Rounded.Mic, "Letra", tint = TextDim, modifier = Modifier.size(23.dp))
                }
                Spacer(Modifier.width(8.dp))
                if (currentEntry != null) {
                    IconButton(onClick = { vm.toggleFavorite(currentEntry) }) {
                        Icon(
                            imageVector = if (favIds.contains(state.currentId)) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorito",
                            tint = if (favIds.contains(state.currentId)) Accent2 else TextDim,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.weight(0.4f))

            // portada grande
            CoverArt(
                coverUrl,
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .aspectRatio(1f),
                shape = RoundedCornerShape(18.dp),
                iconSize = 64,
            )

            Spacer(Modifier.weight(0.55f))

            // título / artista
            Text(
                state.currentTitle ?: "—",
                color = TextMain,
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                state.currentArtist ?: "",
                color = TextDim,
                fontSize = 15.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(Modifier.height(26.dp))

            // seekbar
            Slider(
                value = sliderValue,
                onValueChange = { scrubbing = true; scrubPos = it },
                onValueChangeFinished = {
                    PlayerManager.seekTo(scrubPos.toLong())
                    scrubbing = false
                },
                valueRange = 0f..durationMs,
                enabled = state.durationMs > 0,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Accent,
                    inactiveTrackColor = Color(0xFF2C2C3D),
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(formatMs(state.positionMs), color = TextDim, fontSize = 11.5.sp)
                Text(formatMs(state.durationMs), color = TextDim, fontSize = 11.5.sp)
            }

            Spacer(Modifier.height(22.dp))

            // controles
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // aleatorio
                Box(
                    Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(if (state.shuffle) Accent.copy(alpha = 0.22f) else Color.Transparent),
                    contentAlignment = Alignment.Center,
                ) {
                    IconButton(onClick = { PlayerManager.toggleShuffle() }) {
                        Icon(
                            Icons.Rounded.Shuffle, "Aleatorio",
                            tint = if (state.shuffle) Color(0xFFC4B0FF) else TextDim,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                // anterior
                IconButton(onClick = { PlayerManager.prev() }, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Rounded.SkipPrevious, "Anterior", tint = TextMain, modifier = Modifier.size(32.dp))
                }

                // play/pausa
                GradientIconButton(
                    onClick = { PlayerManager.togglePlayPause() },
                    size = 74,
                ) {
                    if (state.buffering && !state.playing) {
                        androidx.compose.material3.CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            color = Color.White,
                            strokeWidth = 2.5.dp,
                        )
                    } else {
                        Icon(
                            imageVector = if (state.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (state.playing) "Pausa" else "Reproducir",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp),
                        )
                    }
                }

                // siguiente
                IconButton(onClick = { PlayerManager.next() }, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Rounded.SkipNext, "Siguiente", tint = TextMain, modifier = Modifier.size(32.dp))
                }

                // repetir
                Box(
                    Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(
                            if (state.repeatMode != androidx.media3.common.Player.REPEAT_MODE_OFF)
                                Accent.copy(alpha = 0.22f) else Color.Transparent
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    IconButton(onClick = { PlayerManager.cycleRepeat() }) {
                        val on = state.repeatMode != androidx.media3.common.Player.REPEAT_MODE_OFF
                        Icon(
                            imageVector = if (state.repeatMode == androidx.media3.common.Player.REPEAT_MODE_ONE)
                                Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            contentDescription = "Repetir",
                            tint = if (on) Color(0xFFC4B0FF) else TextDim,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(30.dp))
        }
    }
}
