package com.tolete.player.ui

import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import com.tolete.player.CastManager

@Composable
internal fun CastDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        CastManager.startDiscovery(context)
        onDispose { CastManager.stopDiscovery() }
    }
    val connected = CastManager.connected
    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Transmitir para a TV") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (connected != null) {
                    Text("${connected.name} • ${CastManager.status}", color = MaterialTheme.colorScheme.onSurface)
                    Text("Volume do aparelho", fontSize = 13.sp)
                    Slider(value = CastManager.volume, onValueChange = { CastManager.setDeviceVolume(it) })
                    TextButton(onClick = { CastManager.disconnect() }) { Text("Desconectar") }
                } else {
                    if (CastManager.status.isNotEmpty()) Text(CastManager.status, fontSize = 13.sp)
                    if (CastManager.devices.isEmpty()) {
                        Text("Procurando aparelhos na mesma rede Wi-Fi…", fontSize = 13.sp)
                    }
                    CastManager.devices.forEach { device ->
                        TextButton(onClick = { CastManager.connect(device) }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (device.tv) "${device.name} (app na TV)" else device.name)
                        }
                    }
                }
                var receiver by remember { mutableStateOf(CastManager.receiverId(context)) }
                OutlinedTextField(
                    value = receiver,
                    onValueChange = {
                        receiver = it.take(8)
                        CastManager.setReceiverId(context, receiver)
                    },
                    singleLine = true,
                    label = { Text("ID do receptor do Lyron (opcional)") },
                    supportingText = { Text("Para mostrar o nome do app e a letra na TV. Vale na próxima conexão.") }
                )
                Text(
                    "O arquivo original é enviado sem recodificar. DSF e áudio acima de 96 kHz são convertidos " +
                        "no celular para WAV de até 96 kHz/24 bits.",
                    fontSize = 12.sp
                )
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Fechar") } }
    )
}
