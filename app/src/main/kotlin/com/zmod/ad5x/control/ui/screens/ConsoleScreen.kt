package com.zmod.ad5x.control.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.platform.LocalContext
import com.zmod.ad5x.control.util.BiometricGate
import androidx.compose.ui.unit.dp
import com.zmod.ad5x.control.ui.components.ConfirmDialog
import com.zmod.ad5x.control.ui.components.SectionCard
import com.zmod.ad5x.control.ui.main.MainViewModel
import com.zmod.ad5x.control.ui.main.UiState

@Composable
private fun ColoredCommand(command: String, modifier: Modifier) {
    val first = command.trim().split(Regex("\\s+")).firstOrNull() ?: ""
    val color = when {
        first.startsWith("G") -> Color(0xFF2E7D32)
        first.startsWith("M") -> Color(0xFF1E88E5)
        first.startsWith("SET_") -> Color(0xFF8E24AA)
        else -> MaterialTheme.colorScheme.onSurface
    }
    Text(buildAnnotatedString {
        withStyle(SpanStyle(color = color, fontWeight = FontWeight.Bold)) { append(first) }
        append(command.removePrefix(first))
    }, modifier, maxLines = 1, style = MaterialTheme.typography.bodySmall)
}

@Composable
fun ConsoleScreen(state: UiState, vm: MainViewModel) {
    val context = LocalContext.current
    var cmd by remember { mutableStateOf("") }
    var confirmRestart by remember { mutableStateOf(false) }

    SectionCard(title = "G-code консоль", icon = Icons.Filled.Terminal) {
        OutlinedTextField(cmd, { cmd = it }, label = { Text("Команда") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            Button(onClick = { if (cmd.isNotBlank()) { vm.gcode(cmd); cmd = "" } }, Modifier.weight(1f)) {
                Text("Отправить", maxLines = 1, style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(onClick = { vm.gcode("GET_ZMOD_DATA") }, Modifier.weight(1f)) {
                Text("Z-Mod", maxLines = 1, style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(onClick = { confirmRestart = true }, Modifier.weight(1f)) {
                Text("Рестарт", maxLines = 1, style = MaterialTheme.typography.labelSmall)
            }
        }
    }

    SectionCard(title = "Быстрые команды") {
        val quick = listOf(
            "G28" to "G28",
            "PROBE" to "PROBE",
            "Тара весов" to "LOAD_CELL_TARE",
            "Сброс цветов" to "RESET_ZCOLOR",
            "Профиль стола" to "BED_MESH_PROFILE",
            "MD5" to "CHECK_MD5",
        )
        quick.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                pair.forEach { (label, command) ->
                    OutlinedButton(onClick = { vm.gcode(command) }, Modifier.weight(1f)) {
                        Text(label, maxLines = 1, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }

    SectionCard(title = "История команд (${state.consoleHistory.size})") {
        state.consoleHistory.take(10).forEach { command ->
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                ColoredCommand(command, Modifier.weight(1f))
                OutlinedButton(onClick = { vm.gcode(command) }) { Text("Повтор", style = MaterialTheme.typography.labelSmall) }
            }
        }
        if (state.consoleHistory.isEmpty()) Text("Команд пока нет")
        OutlinedButton(onClick = { vm.clearConsole() }) { Text("Очистить историю") }
    }

    SectionCard(title = "Последнее действие") {
        Text(state.error ?: state.lastAction.ifBlank { "—" },
            color = if (state.error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
    }

    if (confirmRestart) {
        ConfirmDialog(
            title = "FIRMWARE_RESTART?",
            message = "Перезапуск прошивки прервет текущую печать. Используйте при залипшем зонде.",
            confirmLabel = "Перезапустить",
            destructive = true,
            onConfirm = { BiometricGate.authenticate(context) { vm.gcode("FIRMWARE_RESTART") } },
            onDismiss = { confirmRestart = false },
        )
    }
}
