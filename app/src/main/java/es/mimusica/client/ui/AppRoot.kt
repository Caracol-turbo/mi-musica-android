package es.mimusica.client.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import es.mimusica.client.player.PlayerManager

@Composable
fun AppRoot() {
    val vm: MusicaViewModel = viewModel()
    val context = LocalContext.current

    val urlLoaded by vm.urlLoaded.collectAsStateWithLifecycle()
    val url by vm.serverUrl.collectAsStateWithLifecycle()
    val playerState by PlayerManager.state.collectAsStateWithLifecycle()

    // Conexión al servicio de reproducción
    LaunchedEffect(Unit) { PlayerManager.connect(context) }

    // Historial: registrar la pista cuando cambia la actual
    LaunchedEffect(playerState.currentId) {
        playerState.currentId?.let { vm.recordPlayById(it) }
    }

    // Cargar la biblioteca al haber URL; detener la cola si se borra/cambia
    LaunchedEffect(url) {
        val u = url
        if (u == null) {
            PlayerManager.stopAndClear()
        } else {
            PlayerManager.stopAndClear()
            vm.loadLibrary(u)
        }
    }

    when {
        !urlLoaded -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Accent)
        }
        url == null -> OnboardingScreen(vm)
        else -> MainScaffold(vm)
    }
}
