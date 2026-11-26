package com.zmod.ad5x.control.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.zmod.ad5x.control.ui.components.ConfirmDialog
import com.zmod.ad5x.control.ui.components.LabeledValue
import com.zmod.ad5x.control.ui.components.SectionCard
import com.zmod.ad5x.control.ui.components.StatusPill
import com.zmod.ad5x.control.ui.main.MainViewModel
import com.zmod.ad5x.control.ui.main.UiState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun ToolsScreen(state: UiState, vm: MainViewModel) {
    var macroQuery by remember { mutableStateOf("") }
    var dangerousMacro by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        vm.loadHistory()
        vm.loadMacros()
        vm.loadMesh()
    }

    SectionCard(title = "Температурные пресеты", icon = Icons.Filled.Build) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { vm.setTemps(255, 85) }, Modifier.weight(1f)) { Text("PETG 255/85", style = MaterialTheme.typography.labelSmall) }
            Button(onClick = { vm.setTemps(220, 60) }, Modifier.weight(1f)) { Text("PLA 220/60", style = MaterialTheme.typography.labelSmall) }
            OutlinedButton(onClick = { vm.setTemps(0, 0) }, Modifier.weight(1f)) { Text("Выключить", style = MaterialTheme.typography.labelSmall) }
        }
    }

    SectionCard(title = "Карта стола (KAMP / auto)") {
        val mesh = state.mesh
        if (mesh != null && mesh.points.isNotEmpty()) {
            MeshHeatmap(mesh.points)
            val flat = mesh.points.flatten()
            LabeledValue("Профиль", mesh.name)
            LabeledValue("Диапазон", "${flat.minOf { it }} … ${flat.maxOf { it }} мм")
            LabeledValue("Точек", "${mesh.points.size}×${mesh.points.first().size}")
        } else {
            Text("Карта не загружена", style = MaterialTheme.typography.bodySmall)
        }
        OutlinedButton(onClick = { vm.loadMesh() }) { Text("Загрузить карту") }
    }

    SectionCard(title = "Макросы (${state.macros.size})") {
        OutlinedTextField(macroQuery, { macroQuery = it }, label = { Text("Поиск макроса") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        val list = state.macros.filter { it.contains(macroQuery, true) }
        list.take(40).forEach { macro ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(macro, Modifier.weight(1f), maxLines = 1, style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(onClick = {
                    if (macro.contains("REBOOT", true) || macro.contains("SHUTDOWN", true) || macro.contains("REMOVE", true)) {
                        dangerousMacro = macro
                    } else vm.runMacro(macro)
                }) { Text("Выполнить", style = MaterialTheme.typography.labelSmall) }
            }
        }
        if (list.isEmpty()) Text("Макросы не найдены")
    }

    SectionCard(title = "История печати (${state.history.count})") {
        state.history.jobs.forEach { job ->
            Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text(job.filename, Modifier.weight(1f), maxLines = 1, style = MaterialTheme.typography.bodyMedium)
                    StatusPill(job.status, when (job.status) {
                        "completed" -> Color(0xFF2E7D32)
                        "cancelled", "error" -> MaterialTheme.colorScheme.error
                        else -> Color(0xFF1565C0)
                    })
                }
                LabeledValue("Время", "${(job.printDuration / 60).toInt()} мин · ${job.filamentUsed.toInt()} мм")
                LabeledValue("Дата", formatDate(job.startTime))
            }
        }
        OutlinedButton(onClick = { vm.loadHistory() }) { Text("Обновить историю") }
    }

    dangerousMacro?.let { m ->
        ConfirmDialog(
            title = "Выполнить $m?",
            message = "Этот макрос может изменить состояние принтера или перезапустить его.",
            confirmLabel = "Выполнить", destructive = true,
            onConfirm = { vm.runMacro(m) }, onDismiss = { dangerousMacro = null },
        )
    }
}

@Composable
private fun MeshHeatmap(points: List<List<Double>>) {
    val rows = points.size
    val cols = points.firstOrNull()?.size ?: 0
    if (cols == 0) return
    val flat = points.flatten()
    val min = flat.minOf { it }
    val max = flat.maxOf { it }
    val span = (max - min).takeIf { it > 0.001 } ?: 1.0
    Canvas(Modifier.fillMaxWidth().height(200.dp).padding(8.dp)) {
        val cw = size.width / cols
        val ch = size.height / rows
        points.forEachIndexed { y, row ->
            row.forEachIndexed { x, z ->
                val t = ((z - min) / span).toFloat().coerceIn(0f, 1f)
                val color = Color(
                    red = (1f - t) * 0.85f + 0.1f,
                    green = t * 0.85f + 0.1f,
                    blue = 0.25f,
                )
                drawRect(color = color, topLeft = Offset(x * cw, y * ch), size = Size(cw - 2f, ch - 2f))
            }
        }
    }
}

private fun formatDate(epoch: Double): String = try {
    DateTimeFormatter.ofPattern("dd.MM HH:mm").format(Instant.ofEpochSecond(epoch.toLong()).atZone(ZoneId.systemDefault()))
} catch (e: Exception) { "—" }
