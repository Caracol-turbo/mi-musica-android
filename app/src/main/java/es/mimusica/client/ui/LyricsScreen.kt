package es.mimusica.client.ui

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import es.mimusica.client.data.ApiClient
import es.mimusica.client.data.Lyrics
import es.mimusica.client.data.LyricLine
import es.mimusica.client.data.parseLrc
import es.mimusica.client.player.PlayerManager
import es.mimusica.client.player.PlayerUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Estado de la carga de la letra (GET /api/lyrics/<id> vía el servicio). */
private sealed interface LyricsUi {
    data object Loading : LyricsUi
    data class Ready(val lyrics: Lyrics) : LyricsUi
    data class Error(val msg: String) : LyricsUi
}

/**
 * Letra a pantalla completa, estilo Spotify: las líneas sincronizadas se
 * resaltan siguiendo la reproducción y se auto-centran; tocar una línea salta
 * a ese punto. La letra la aporta el servicio (delega en LRCLIB y la cachea).
 */
@Composable
fun LyricsScreen(
    base: String,
    trackId: String,
    title: String?,
    artist: String?,
    coverUrl: String?,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)

    val playerState by PlayerManager.state.collectAsStateWithLifecycle()

    // ---- carga (se repite al cambiar de pista o al reintentar)
    var reload by remember { mutableIntStateOf(0) }
    var ui by remember(trackId, base) { mutableStateOf<LyricsUi>(LyricsUi.Loading) }
    LaunchedEffect(trackId, base, reload) {
        ui = LyricsUi.Loading
        ui = withContext(Dispatchers.IO) {
            try {
                LyricsUi.Ready(ApiClient.fetchLyrics(base, trackId))
            } catch (e: Exception) {
                LyricsUi.Error(e.localizedMessage ?: "Error de conexión con el servicio")
            }
        }
    }

    val ready = (ui as? LyricsUi.Ready)?.lyrics
    val lines = remember(ready) { ready?.synced?.let { parseLrc(it) }?.takeIf { it.isNotEmpty() } }
    val plain = remember(ready) { ready?.plain }

    // ---- línea activa según la posición del reproductor
    val positionMs = playerState.positionMs
    val activeIdx = remember(lines, positionMs) {
        if (lines == null) -1 else {
            var idx = -1
            val pos = positionMs + 250
            for (i in lines.indices) if (lines[i].timeMs <= pos) idx = i else break
            idx
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .background(Brush.verticalGradient(listOf(BgElev, Bg))),
    ) {
        // la portada como fondo sutil
        if (coverUrl != null) {
            AsyncImage(
                model = coverUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().alpha(0.09f),
            )
        }

        Column(Modifier.fillMaxSize()) {
            // cabecera: cerrar + título + mini portada
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, start = 6.dp, end = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.KeyboardArrowDown, "Cerrar letra", tint = TextMain, modifier = Modifier.size(30.dp))
                }
                Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                    Text(
                        "LETRA",
                        color = TextDim,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                    )
                    Text(
                        title ?: "—",
                        color = TextMain,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                CoverArt(coverUrl, modifier = Modifier.size(34.dp), shape = RoundedCornerShape(7.dp), iconSize = 15)
            }

            Box(Modifier.fillMaxSize()) {
                when {
                    ui is LyricsUi.Loading -> CenteredStatus {
                        CircularProgressIndicator(color = Accent, strokeWidth = 2.5.dp)
                        Spacer(Modifier.height(14.dp))
                        Text("Buscando letra…", color = TextDim, fontSize = 13.sp)
                    }
                    ui is LyricsUi.Error -> CenteredStatus {
                        Text("📡", fontSize = 40.sp)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            (ui as LyricsUi.Error).msg,
                            color = TextDim,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(18.dp))
                        GhostPillButton(text = "Reintentar", onClick = { reload++ })
                    }
                    ready != null && lines == null && plain == null -> CenteredStatus {
                        Text("🎤", fontSize = 40.sp)
                        Spacer(Modifier.height(10.dp))
                        Text("Sin letra disponible", color = TextMain, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (ready.instrumental) "Esta pista es instrumental."
                            else "El servicio no encontró letra para esta pista (LRCLIB).",
                            color = TextDim,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                    lines != null -> SyncedLyrics(lines, activeIdx) { PlayerManager.seekTo(it) }
                    plain != null -> PlainLyrics(plain)
                    else -> CenteredStatus { }
                }
            }
        }

        // mini reproductor al pie: controlar sin salir de la letra
        LyricsMiniBar(
            state = playerState,
            coverUrl = coverUrl,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun CenteredStatus(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(36.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
}

/** Letra sincronizada: resalta la línea actual y la centra en pantalla. */
@Composable
private fun SyncedLyrics(
    lines: List<LyricLine>,
    activeIdx: Int,
    onSeek: (Long) -> Unit,
) {
    val scrollState = rememberScrollState()
    // remember(lines): al cambiar de pista se reinician las medidas (nada de alturas obsoletas)
    val lineH = remember(lines) { mutableStateMapOf<Int, Int>() }
    var initialDone by remember(lines) { mutableStateOf(false) }
    var selfAnimating by remember { mutableStateOf(false) }
    var lastUserScroll by remember(lines) { mutableStateOf(0L) }   // ms del reloj monótono

    // marca el momento en que el usuario desliza con el dedo (nuestras
    // animaciones no cuentan) para darle 8 s de tregua antes de volver a centrar
    LaunchedEffect(Unit) {
        snapshotFlow { scrollState.isScrollInProgress }.collect { active ->
            if (active && !selfAnimating) lastUserScroll = SystemClock.elapsedRealtime()
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val viewportH = constraints.maxHeight
        val topPad = (viewportH * 0.36f).toInt().coerceAtLeast(0)

        LaunchedEffect(activeIdx, lineH.size) {
            if (lineH.size < lines.size || activeIdx < 0) return@LaunchedEffect  // espera a medir todas
            if (scrollState.isScrollInProgress) return@LaunchedEffect            // el usuario desliza ahora
            val since = SystemClock.elapsedRealtime() - lastUserScroll
            if (lastUserScroll != 0L && since < 8_000L) return@LaunchedEffect    // acaba de hojear: no arrastrar
            var y = topPad
            for (i in 0 until activeIdx) y += lineH[i] ?: 0
            val target = (y + (lineH[activeIdx] ?: 0) / 2 - viewportH / 2).coerceAtLeast(0)
            selfAnimating = true
            try {
                if (!initialDone) {
                    initialDone = true
                    scrollState.scrollTo(target)                    // al abrir: situar al instante
                } else if (target != scrollState.value) {
                    scrollState.animateScrollTo(target)             // durante la reproducción: suave
                }
            } finally {
                selfAnimating = false
            }
        }

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 26.dp),
        ) {
            Spacer(Modifier.height(topPad.dp))
            lines.forEachIndexed { i, line ->
                val active = i == activeIdx
                Row(
                    Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coords -> lineH[i] = coords.size.height }
                        .clickable { onSeek(line.timeMs) }
                        .padding(vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // barrita de acento en la línea activa
                    Box(
                        Modifier
                            .width(3.dp)
                            .height(20.dp)
                            .clip(RoundedCornerShape(1.5.dp))
                            .then(if (active) Modifier.background(BrandGradient) else Modifier),
                    )
                    Spacer(Modifier.width(12.dp))
                    // OJO: métricas idénticas activas/inactivas. Cambiar fontSize,
                    // lineHeight o fontWeight re-ajustaba el texto en cada línea y
                    // todo el bloque "se subía solo" con los cambios de línea.
                    // El énfasis va por color + barrita de acento, sin reflow.
                    Text(
                        text = line.text.ifBlank { " " },
                        color = if (active) Color.White else TextDim.copy(alpha = 0.5f),
                        fontSize = 18.sp,
                        lineHeight = 26.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height((viewportH * 0.5f).toInt().coerceAtLeast(0).dp))
        }
    }
}

/** Letra sin sincronizar (texto plano). */
@Composable
private fun PlainLyrics(text: String) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 30.dp),
    ) {
        Spacer(Modifier.height(26.dp))
        Text(text, color = TextDim.copy(alpha = 0.85f), fontSize = 14.5.sp, lineHeight = 25.sp)
        Spacer(Modifier.height(90.dp))
    }
}

/** Mini reproductor al pie de la letra: progreso, anterior/play-siguiente. */
@Composable
private fun LyricsMiniBar(
    state: PlayerUiState,
    coverUrl: String?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxWidth()
            .background(BgSoft),
    ) {
        // línea de progreso
        val frac = if (state.durationMs > 0)
            (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f)
        else 0f
        Box(
            Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(Color(0xFF2C2C3D)),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(frac)
                    .height(3.dp)
                    .background(BrandGradient),
            )
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CoverArt(coverUrl, modifier = Modifier.size(40.dp), shape = RoundedCornerShape(8.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    state.currentTitle ?: "—",
                    color = TextMain,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    state.currentArtist ?: "",
                    color = TextDim,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = { PlayerManager.prev() }, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Rounded.SkipPrevious, "Anterior", tint = TextMain, modifier = Modifier.size(22.dp))
            }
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
            Spacer(Modifier.width(2.dp))
            IconButton(onClick = { PlayerManager.next() }, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Rounded.SkipNext, "Siguiente", tint = TextMain, modifier = Modifier.size(22.dp))
            }
        }
    }
}