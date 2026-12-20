package es.mimusica.client.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import es.mimusica.client.data.ApiClient
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(vm: MusicaViewModel) {
    var url by remember { mutableStateOf("") }
    var testing by remember { mutableStateOf(false) }
    var testOk by remember { mutableStateOf<Boolean?>(null) }
    var testMsg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun test() {
        val normalized = ApiClient.normalizeUrl(url)
        if (normalized.isEmpty()) return
        testing = true
        testOk = null
        testMsg = null
        scope.launch {
            val r = vm.testConnection(normalized)
            testing = false
            testOk = r.isSuccess
            testMsg = r.fold(
                onSuccess = { "✓ Conexión correcta — $it canciones encontradas" },
                onFailure = { "✗ ${it.message}" },
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .background(Bg)
            .verticalScroll(rememberScrollState())
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(BrandGradient),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.MusicNote, null, tint = Color.White, modifier = Modifier.size(38.dp))
        }
        Spacer(Modifier.height(20.dp))
        Text(
            "Mi Música",
            color = TextMain,
            fontSize = 30.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Conecta con tu servidor de música",
            color = TextDim,
            fontSize = 14.5.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(36.dp))
        OutlinedTextField(
            value = url,
            onValueChange = { url = it; testOk = null; testMsg = null },
            label = { Text("Dirección del servicio") },
            placeholder = { Text("http://192.168.1.50:5000") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    val n = ApiClient.normalizeUrl(url)
                    if (n.isNotEmpty()) vm.saveUrl(n)
                }
            ),
        )
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GhostPillButton(
                text = if (testing) "Probando…" else "Probar conexión",
                onClick = { test() },
                modifier = Modifier.weight(1f),
            )
            GradientPillButton(
                text = "Entrar",
                onClick = {
                    val n = ApiClient.normalizeUrl(url)
                    if (n.isNotEmpty()) vm.saveUrl(n)
                },
                enabled = url.isNotBlank(),
                modifier = Modifier.weight(1f),
            )
        }
        val msg = testMsg
        if (msg != null) {
            Spacer(Modifier.height(16.dp))
            Text(
                msg,
                color = if (testOk == true) Color(0xFF4ADE80) else Color(0xFFCF6679),
                fontSize = 13.5.sp,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(30.dp))
        Text(
            "Si el servidor corre en este mismo ordenador y usas un\n" +
                "emulador, la dirección suele ser http://10.0.2.2:5000",
            color = TextDim,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
        )
    }
}
