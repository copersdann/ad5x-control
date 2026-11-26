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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.zmod.ad5x.control.util.BiometricGate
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

private val MACRO_PARAMS = mapOf(
    "PID_TUNE_BED" to mapOf("TEMPERATURE" to "85"),
    "PID_TUNE_EXTRUDER" to mapOf("TEMPERATURE" to "255", "COOLER" to "80"),
    "AUTO_FULL_BED_LEVEL" to mapOf("EXTRUDER_TEMP" to "255", "BED_TEMP" to "85", "PROFILE" to "auto", "SAVE" to "1"),
    "BED_LEVEL_SCREWS_TUNE" to mapOf("EXTRUDER_TEMP" to "130", "BED_TEMP" to "85"),
)

@Composable
fun ToolsScreen(state: UiState, vm: MainViewModel) {
    val context = LocalContext.current
    var macroQuery by remember { mutableStateOf("") }
    var dangerousMacro by remember { mutableStateOf<String?>(null) }
    var updateTarget by remember { mutableStateOf<String?>(null) }
    var repeatFile by remember { mutableStateOf<String?>(null) }
    var paramMacro by remember { mutableStateOf<String?>(null) }
    var paramValues by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var profileName by remember { mutableStateOf("auto") }

    LaunchedEffect(Unit) {
        vm.loadHistory()
        vm.loadMacros()
        vm.loadMesh()
        vm.loadSystem()
        vm.loadUpdates(false)
        vm.loadMeshProfiles()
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

    SectionCard(title = "Профили bed_mesh") {
        OutlinedTextField(profileName, { profileName = it }, label = { Text("Имя профиля") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { vm.gcode("BED_MESH_PROFILE LOAD=$profileName") }) { Text("Загрузить") }
            OutlinedButton(onClick = { vm.gcode("BED_MESH_PROFILE SAVE=$profileName") }) { Text("Сохранить") }
            OutlinedButton(onClick = { dangerousMacro = "BED_MESH_PROFILE REMOVE=$profileName" }) { Text("Удалить") }
        }
        state.meshProfiles.forEach { name ->
            OutlinedButton(onClick = { profileName = name }) { Text(name) }
        }
    }

    SectionCard(title = "Макросы (${state.macros.size})") {
        OutlinedTextField(macroQuery, { macroQuery = it }, label = { Text("Поиск макроса") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        val list = state.macros.filter {
            it.contains(macroQuery, true) && (state.settings.showInternalMacros || !it.startsWith("_"))
        }
        list.take(40).forEach { macro ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(macro, Modifier.weight(1f), maxLines = 1, style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(onClick = {
                    val params = MACRO_PARAMS[macro]
                    if (params != null) {
                        paramValues = params
                        paramMacro = macro
                    } else if (macro.contains("REBOOT", true) || macro.contains("SHUTDOWN", true) || macro.contains("REMOVE", true)) {
                        dangerousMacro = macro
                    } else vm.runMacro(macro)
                }) { Text(if (macro in MACRO_PARAMS) "Параметры" else "Выполнить", style = MaterialTheme.typography.labelSmall) }
            }
        }
        if (list.isEmpty()) Text("Макросы не найдены")
    }

    SectionCard(title = "Движение (jog / home)") {
        val printing = state.printer.state == "printing" || state.orca?.status == "printing"
        if (printing) {
            Text("Движение заблокировано во время печати", color = MaterialTheme.colorScheme.error)
        } else {
            var step by remember { mutableStateOf("1") }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("0.1", "1", "10").forEach { s ->
                    FilterChip(selected = step == s, onClick = { step = s }, label = { Text(s) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(onClick = { vm.gcode("G28") }, Modifier.weight(1f)) { Text("Home all") }
                OutlinedButton(onClick = { vm.gcode("G28 X") }, Modifier.weight(1f)) { Text("X") }
                OutlinedButton(onClick = { vm.gcode("G28 Y") }, Modifier.weight(1f)) { Text("Y") }
                OutlinedButton(onClick = { vm.gcode("G28 Z") }, Modifier.weight(1f)) { Text("Z") }
            }
            fun jog(axis: String, sign: Int): String {
                val value = sign * step.toFloat()
                return "G91\nG1 $axis$value F6000\nG90"
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { vm.gcode(jog("X", -1)) }, Modifier.weight(1f)) { Text("X−") }
                OutlinedButton(onClick = { vm.gcode(jog("X", 1)) }, Modifier.weight(1f)) { Text("X+") }
                OutlinedButton(onClick = { vm.gcode(jog("Y", -1)) }, Modifier.weight(1f)) { Text("Y−") }
                OutlinedButton(onClick = { vm.gcode(jog("Y", 1)) }, Modifier.weight(1f)) { Text("Y+") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { vm.gcode(jog("Z", -1)) }, Modifier.weight(1f)) { Text("Z−") }
                OutlinedButton(onClick = { vm.gcode(jog("Z", 1)) }, Modifier.weight(1f)) { Text("Z+") }
                OutlinedButton(onClick = { vm.gcode("M83\nG1 E10 F300\nM82") }, Modifier.weight(1f)) { Text("Выдать 10") }
                OutlinedButton(onClick = { vm.gcode("M83\nG1 E-10 F300\nM82") }, Modifier.weight(1f)) { Text("Втянуть 10") }
            }
            OutlinedButton(onClick = { dangerousMacro = "M84" }) { Text("Моторы выкл (M84)") }
        }
    }

    SectionCard(title = "Система (Fluidd-style)") {
        state.system?.let { s ->
            LabeledValue("Klipper", s.klipperState)
            LabeledValue("Хост", s.hostname)
            LabeledValue("CPU", "${s.cpu.toInt()}%")
            LabeledValue("Память", "${s.memUsedMb} / ${s.memTotalMb} MB")
            LabeledValue("Uptime", "${(s.uptimeSec / 3600).toInt()} ч")
            LabeledValue("WebSocket", s.websocketConnections.toString())
        } ?: Text("Системная информация не загружена")
        OutlinedButton(onClick = { vm.loadSystem() }) { Text("Обновить") }
    }

    SectionCard(title = "Update manager") {
        state.updates.forEach { u ->
            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text(u.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    StatusPill(if (u.needsUpdate) "доступно" else "актуально",
                        if (u.needsUpdate) Color(0xFFF9A825) else Color(0xFF2E7D32))
                    OutlinedButton(onClick = { updateTarget = u.name }) {
                        Text("Обновить", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Text("${u.version} → ${u.remoteVersion} · ${u.channel}", style = MaterialTheme.typography.labelSmall)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { vm.loadUpdates(false) }) { Text("Список") }
            OutlinedButton(onClick = { vm.loadUpdates(true) }) { Text("Проверить") }
        }
    }

    SectionCard(title = "Недоступно на этом Moonraker") {
        Text("job_queue, timelapse, power_devices и файлы input shaper возвращают 404 — компоненты не включены в прошивке.",
            style = MaterialTheme.typography.bodySmall)
    }

    SectionCard(title = "Логи (как в Fluidd)") {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { vm.loadLog("klipper.log") }) { Text("Klipper") }
            OutlinedButton(onClick = { vm.loadLog("zmod/console.log") }) { Text("Z-Mod") }
            OutlinedButton(onClick = { vm.loadLog("moonraker.log") }) { Text("Moonraker") }
        }
        Text(state.logText.takeLast(2000).ifBlank { "Лог не загружен" },
            style = MaterialTheme.typography.bodySmall, maxLines = 24)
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
                OutlinedButton(onClick = { repeatFile = job.filename }) { Text("Повторить печать") }
            }
        }
        OutlinedButton(onClick = { vm.loadHistory() }) { Text("Обновить историю") }
    }

    paramMacro?.let { macro ->
        AlertDialog(
            onDismissRequest = { paramMacro = null },
            title = { Text("Параметры: $macro") },
            text = {
                Column {
                    paramValues.keys.toList().forEach { key ->
                        OutlinedTextField(
                            value = paramValues[key] ?: "",
                            onValueChange = { paramValues = paramValues + (key to it) },
                            label = { Text(key) },
                            singleLine = true,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val args = paramValues.toList().joinToString(" ") { "${it.first}=${it.second}" }
                    BiometricGate.authenticate(context, state.settings.biometricEnabled) {
                        vm.gcode("$macro $args".trim())
                    }
                    paramMacro = null
                }) { Text("Выполнить") }
            },
            dismissButton = { TextButton(onClick = { paramMacro = null }) { Text("Отмена") } },
        )
    }

    repeatFile?.let { name ->
        ConfirmDialog(
            title = "Повторить печать?",
            message = "Файл $name будет запущен заново. Убедитесь, что стол свободен.",
            confirmLabel = "Старт",
            onConfirm = { BiometricGate.authenticate(context, state.settings.biometricEnabled) { vm.startFile(name) } },
            onDismiss = { repeatFile = null },
        )
    }

    updateTarget?.let { name ->
        ConfirmDialog(
            title = "Обновить $name?",
            message = "Компонент будет обновлён через Moonraker. Принтер может перезагрузиться.",
            confirmLabel = "Обновить", destructive = true,
            onConfirm = { BiometricGate.authenticate(context, state.settings.biometricEnabled) { vm.updateComponent(name) } }, onDismiss = { updateTarget = null },
        )
    }

    dangerousMacro?.let { m ->
        ConfirmDialog(
            title = "Выполнить $m?",
            message = "Этот макрос может изменить состояние принтера или перезапустить его.",
            confirmLabel = "Выполнить", destructive = true,
            onConfirm = { BiometricGate.authenticate(context, state.settings.biometricEnabled) { vm.runMacro(m) } }, onDismiss = { dangerousMacro = null },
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
