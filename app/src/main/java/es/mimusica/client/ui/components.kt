package es.mimusica.client.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import es.mimusica.client.data.formatDuration
import kotlin.math.roundToInt

/** Portada con Coil; placeholder con nota musical sobre superficie elevada. */
@Composable
fun CoverArt(
    url: String?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp),
    iconSize: Int = 22,
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(BgElev),
        contentAlignment = Alignment.Center,
    ) {
        if (url.isNullOrBlank()) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = TextDim,
                modifier = Modifier.size(iconSize.dp),
            )
        } else {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

/** Botón circular con degradado de marca (play/pausa, etc.). */
@Composable
fun GradientIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Int = 48,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(if (enabled) BrandGradient else Brush.linearGradient(listOf(Color(0xFF3A3A52), Color(0xFF3A3A52))))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** Botón-píldora con degradado (Reproducir, Entrar…). */
@Composable
fun GradientPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(if (enabled) BrandGradient else Brush.linearGradient(listOf(Color(0xFF3A3A52), Color(0xFF3A3A52))))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = text,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
        )
    }
}

/** Botón-píldora contorno (Aleatorio, Cancelar…). */
@Composable
fun GhostPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(BgElev)
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = text, color = TextMain, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

/** Ecualizador animado de 3 barras (pista sonando). */
@Composable
fun EqualizerBars(modifier: Modifier = Modifier, color: Color = Accent2) {
    val transition = rememberInfiniteTransition(label = "eq")
    val h1 by transition.animateFloat(
        initialValue = 0.3f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(450), RepeatMode.Reverse), label = "h1",
    )
    val h2 by transition.animateFloat(
        initialValue = 1f, targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse), label = "h2",
    )
    val h3 by transition.animateFloat(
        initialValue = 0.45f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(380), RepeatMode.Reverse), label = "h3",
    )
    Row(
        modifier = modifier.height(15.dp),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Bottom,
    ) {
        Box(Modifier.width(3.dp).height((15 * h1).dp.coerceAtLeast(3.dp)).background(color, RoundedCornerShape(1.dp)))
        Box(Modifier.width(3.dp).height((15 * h2).dp.coerceAtLeast(3.dp)).background(color, RoundedCornerShape(1.dp)))
        Box(Modifier.width(3.dp).height((15 * h3).dp.coerceAtLeast(3.dp)).background(color, RoundedCornerShape(1.dp)))
    }
}

/**
 * Fila de canción: número/ecualizador, portada, título, artista·álbum,
 * duración y corazón de favorito.
 */
@Composable
fun TrackRow(
    id: String,
    number: Int,
    title: String,
    subtitle: String,
    coverUrl: String?,
    durationSec: Int?,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFav: Boolean,
    onPlay: () -> Unit,
    onFav: () -> Unit,
    modifier: Modifier = Modifier,
    showFav: Boolean = true,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (isCurrent) Color(0x298B5CF6) else Color.Transparent)
            .clickable(onClick = onPlay)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // número o ecualizador
        Box(Modifier.width(30.dp), contentAlignment = Alignment.Center) {
            when {
                isCurrent && isPlaying -> EqualizerBars()
                isCurrent -> Icon(Icons.Rounded.Pause, null, tint = Accent, modifier = Modifier.size(18.dp))
                else -> Text(
                    text = "$number",
                    color = TextDim,
                    fontSize = 12.sp,
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        CoverArt(coverUrl, modifier = Modifier.size(44.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (isCurrent) Color(0xFFC4B0FF) else TextMain,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    color = TextDim,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        val dur = formatDuration(durationSec)
        if (dur.isNotEmpty()) {
            Text(text = dur, color = TextDim, fontSize = 12.sp)
            Spacer(Modifier.width(4.dp))
        }
        if (showFav) {
            IconButton(onClick = onFav, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (isFav) "Quitar de favoritos" else "Añadir a favoritos",
                    tint = if (isFav) Accent2 else TextDim,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}

/** Cabecera de grupo (artista) con mini-portada. */
@Composable
fun ArtistHeader(name: String, coverUrl: String?, albumCount: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Bg)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CoverArt(coverUrl, modifier = Modifier.size(30.dp), shape = RoundedCornerShape(6.dp), iconSize = 15)
        Spacer(Modifier.width(10.dp))
        Text(
            text = name,
            color = TextMain,
            fontWeight = FontWeight.Bold,
            fontSize = 15.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "$albumCount ${if (albumCount == 1) "álbum" else "álbumes"}",
            color = TextDim,
            fontSize = 11.5.sp,
        )
    }
}

/** Estado vacío con icono grande. */
@Composable
fun EmptyState(icon: String, title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(40.dp, 60.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(icon, fontSize = 44.sp)
        Spacer(Modifier.height(12.dp))
        Text(title, color = TextMain, fontWeight = FontWeight.Bold, fontSize = 16.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(subtitle, color = TextDim, fontSize = 13.sp, textAlign = TextAlign.Center)
    }
}
