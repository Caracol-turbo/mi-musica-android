package es.mimusica.client.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.mimusica.client.data.ApiClient
import es.mimusica.client.data.buildAlbums
import es.mimusica.client.data.buildArtists
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(vm: MusicaViewModel) {
    val url by vm.serverUrl.collectAsStateWithLifecycle()
    val lib by vm.lib.collectAsStateWithLifecycle()

    var showChangeDialog by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    var testOk by remember { mutableStateOf<Boolean?>(null) }
    var testMsg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val tracks = (lib as? MusicaViewModel.Lib.Ready)?.tracks.orEmpty()
    val nAlbums = remember(tracks) { buildAlbums(tracks).size }
    val nArtists = remember(tracks) { buildArtists(tracks).size }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            "Ajustes",
            color = TextMain,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(bottom = 6.dp),
        )

        // ------------------------------------------------ servidor
        SectionCard {
            Text("Servidor", color = TextMain, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("Dirección actual", color = TextDim, fontSize = 12.sp)
            Spacer(Modifier.height(2.dp))
            Text(
                url ?: "—",
                color = Accent,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostPillButton("Cambiar dirección", onClick = {
                    testOk = null; testMsg = null
                    showChangeDialog = true
                })
                GhostPillButton("Probar conexión", onClick = {
                    val u = url ?: return@GhostPillButton
                    testing = true; testOk = null; testMsg = null
                    scope.launch {
                        val r = vm.testConnection(u)
                        testing = false
                        testOk = r.isSuccess
                        testMsg = r.fold(
                            onSuccess = { "✓ Conexión correcta — $it canciones" },
                            onFailure = { "✗ ${it.message}" },
                        )
                    }
                })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostPillButton("Recargar biblioteca", onClick = {
                    val u = url ?: return@GhostPillButton
                    vm.loadLibrary(u)
                })
                TextButton(onClick = { confirmDelete = true }) {
                    Text("Borrar dirección", color = Color(0xFFCF6679), fontWeight = FontWeight.SemiBold)
                }
            }
            val msg = testMsg
            if (msg != null) {
                Text(
                    if (testing) "Probando…" else msg,
                    color = when {
                        testing -> TextDim
                        testOk == true -> Color(0xFF4ADE80)
                        else -> Color(0xFFCF6679)
                    },
                    fontSize = 13.sp,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Si la IP del servidor cambia, usa «Cambiar dirección» o borra la actual " +
                    "para volver a la pantalla de conexión.",
                color = TextDim,
                fontSize = 12.sp,
            )
        }

        // ------------------------------------------------ biblioteca
        SectionCard {
            Text("Biblioteca", color = TextMain, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            StatRow("Canciones", "${tracks.size}")
            StatRow("Álbumes", "$nAlbums")
            StatRow("Artistas", "$nArtists")
            StatRow("Favoritos", "${vm.favorites.value.size}")
            StatRow("Historial", "${vm.history.value.size}")
        }

        // ------------------------------------------------ acerca de
        SectionCard {
            Text("Acerca de", color = TextMain, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            StatRow("App", "Mi Música 1.0")
            StatRow("Servicio", "Cliente para el servidor web «Mi Música»")
        }
    }

    // ------------------------------------------------ diálogo cambiar dirección
    if (showChangeDialog) {
        var newUrl by remember { mutableStateOf(url ?: "") }
        var dlgTesting by remember { mutableStateOf(false) }
        var dlgOk by remember { mutableStateOf<Boolean?>(null) }
        var dlgMsg by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showChangeDialog = false },
            containerColor = BgElev,
            title = { Text("Cambiar dirección del servidor", color = TextMain, fontSize = 18.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newUrl,
                        onValueChange = { newUrl = it; dlgMsg = null; dlgOk = null },
                        label = { Text("Dirección", fontSize = 12.sp) },
                        placeholder = { Text("http://192.168.1.50:5000", fontSize = 12.sp) },
                        singleLine = true,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            enabled = newUrl.isNotBlank() && !dlgTesting,
                            onClick = {
                                dlgTesting = true; dlgOk = null; dlgMsg = null
                                scope.launch {
                                    val r = vm.testConnection(ApiClient.normalizeUrl(newUrl))
                                    dlgTesting = false
                                    dlgOk = r.isSuccess
                                    dlgMsg = r.fold(
                                        onSuccess = { "✓ $it canciones encontradas" },
                                        onFailure = { "✗ ${it.message}" },
                                    )
                                }
                            },
                        ) { Text(if (dlgTesting) "Probando…" else "Probar", color = Accent) }
                    }
                    dlgMsg?.let {
                        Text(
                            it,
                            color = if (dlgOk == true) Color(0xFF4ADE80) else Color(0xFFCF6679),
                            fontSize = 13.sp,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = newUrl.isNotBlank(),
                    onClick = {
                        vm.saveUrl(newUrl)
                        showChangeDialog = false
                    },
                ) { Text("Guardar", color = Accent2, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showChangeDialog = false }) {
                    Text("Cancelar", color = TextDim)
                }
            },
        )
    }

    // ------------------------------------------------ diálogo borrar dirección
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = BgElev,
            title = { Text("¿Borrar la dirección del servidor?", color = TextMain, fontSize = 18.sp) },
            text = {
                Text(
                    "La app volverá a la pantalla de conexión para que introduzcas " +
                        "una nueva dirección. Tus favoritos e historial se conservan.",
                    color = TextDim,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.clearUrl()
                    confirmDelete = false
                }) { Text("Borrar", color = Color(0xFFCF6679), fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancelar", color = TextDim)
                }
            },
        )
    }
}

@Composable
private fun SectionCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(BgSoft)
            .padding(16.dp),
        content = content,
    )
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = TextDim, fontSize = 13.5.sp)
        Text(
            value,
            color = TextMain,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
