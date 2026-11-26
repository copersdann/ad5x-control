package com.zmod.ad5x.control.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zmod.ad5x.control.ui.AppScreen
import com.zmod.ad5x.control.ui.components.CameraPreview
import com.zmod.ad5x.control.ui.components.LabeledValue
import com.zmod.ad5x.control.ui.components.SectionCard
import com.zmod.ad5x.control.ui.components.StatusPill
import com.zmod.ad5x.control.ui.components.TempChart
import com.zmod.ad5x.control.ui.main.MainViewModel
import com.zmod.ad5x.control.ui.main.UiState
import com.zmod.ad5x.control.util.BiometricGate

private enum class DashCard(val id: String) {
    STATUS("status"), TEMP("temps"), CHART("chart"), CONTROL("control"),
    QUICK("quick"), NAV("nav"), CAMERA("camera");

    companion object {
        fun from(id: String) = entries.firstOrNull { it.id == id }
    }
}

@Composable
fun DashboardScreen(
    state: UiState,
    vm: MainViewModel,
    cameraUrl: String,
    onNavigate: (AppScreen) -> Unit,
) {
    val context = LocalContext.current
    val compact = state.settings.compactMode
    val spacing = if (compact) 2.dp else 6.dp
    val ids = state.settings.dashboardCards.split(',').map { it.trim() }
    Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
        ids.forEach { id ->
            when (DashCard.from(id)) {
                DashCard.STATUS -> StatusCard(state)
                DashCard.TEMP -> TempsCard(state)
                DashCard.CHART -> ChartCard(state)
                DashCard.CONTROL -> ControlCard(state, vm, context)
                DashCard.QUICK -> QuickActionsCard(state, vm)
                DashCard.NAV -> NavButtonsCard(onNavigate)
                DashCard.CAMERA -> CameraCard(cameraUrl, compact)
                null -> Unit
            }
        }
    }
}

@Composable
private fun StatusCard(state: UiState) {
    val p = state.printer
    val o = state.orca
    val status = (o?.status ?: p.state).ifBlank { "unknown" }
    val progress = (o?.printProgress ?: p.progress).toFloat().coerceIn(0f, 1f)
    val statusColor = when (status) {
        "printing" -> Color(0xFF2E7D32)
        "error", "cancelled" -> MaterialTheme.colorScheme.error
        "ready", "standby" -> Color(0xFF1565C0)
        else -> Color(0xFF757575)
    }
    SectionCard(title = "Принтер ${state.settings.printerAlias}", icon = AppScreen.Dashboard.icon) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusPill(status.uppercase(), statusColor)
                StatusPill(if (state.wsConnected) "WS" else "HTTP", if (state.wsConnected) Color(0xFF2E7D32) else Color(0xFF9E9E9E))
            }
            Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(10.dp))
        Spacer(Modifier.height(10.dp))
        LabeledValue("Файл", o?.printFileName?.takeIf { it.isNotBlank() } ?: p.filename.ifBlank { "—" })
        LabeledValue("Слой", "${o?.printLayer ?: p.layer} / ${o?.targetPrintLayer ?: p.totalLayer}")
        LabeledValue("Филамент", "${p.filamentUsed.toInt()} мм")
    }
}

@Composable
private fun TempsCard(state: UiState) {
    val p = state.printer
    val o = state.orca
    SectionCard(title = "Температуры") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TempTile("Сопло", o?.rightTemp ?: p.nozzle, o?.rightTargetTemp ?: p.nozzleTarget, Modifier.weight(1f))
            TempTile("Стол", o?.platTemp ?: p.bed, o?.platTargetTemp ?: p.bedTarget, Modifier.weight(1f))
        }
    }
}

@Composable
private fun TempTile(name: String, current: Double?, target: Double?, modifier: Modifier) {
    SectionCard(title = name, modifier = modifier) {
        Text("${(current ?: 0.0).toInt()} °C", style = MaterialTheme.typography.headlineMedium)
        Text("цель ${(target ?: 0.0).toInt()} °C", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun ChartCard(state: UiState) {
    SectionCard(title = "График температур") {
        TempChart(state.tempHistory, Modifier.fillMaxWidth().height(120.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("■ Сопло", color = Color(0xFFE53935), style = MaterialTheme.typography.labelSmall)
            Text("■ Стол", color = Color(0xFF1E88E5), style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun ControlCard(state: UiState, vm: MainViewModel, context: android.content.Context) {
    SectionCard(title = "Управление печатью") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { vm.resume() }, modifier = Modifier.weight(1.4f)) {
                Text("Продолжить", maxLines = 1, style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(onClick = { vm.pause() }, modifier = Modifier.weight(1f)) {
                Text("Пауза", maxLines = 1, style = MaterialTheme.typography.labelSmall)
            }
            Button(onClick = { BiometricGate.authenticate(context, state.settings.biometricEnabled) { vm.cancel() } }, modifier = Modifier.weight(1f)) {
                Text("Отмена", maxLines = 1, style = MaterialTheme.typography.labelSmall)
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = { vm.refresh() }, modifier = Modifier.fillMaxWidth()) {
            androidx.compose.material3.Icon(Icons.Filled.Refresh, null)
            Spacer(Modifier.padding(4.dp))
            Text("Обновить статус")
        }
    }
}

@Composable
private fun QuickActionsCard(state: UiState, vm: MainViewModel) {
    SectionCard(title = "Быстрые действия") {
        val actions = listOf(
            "LED вкл" to "LED_ON", "LED выкл" to "LED_OFF",
            "Камера вкл" to "CAMERA_ON", "Камера выкл" to "CAMERA_OFF",
            "Чистка сопла" to "CLEAR_NOZZLE", "Тарировка" to "LOAD_CELL_TARE",
            "Z-control вкл" to "ZCONTROL_ON", "Z-control выкл" to "ZCONTROL_OFF",
            "Вент. 50%" to "SET_FAN_SPEED FAN=fanM106 SPEED=50", "Вент. выкл" to "SET_FAN_SPEED FAN=fanM106 SPEED=0",
        )
        var row = mutableListOf<Pair<String, String>>()
        actions.forEachIndexed { index, pair ->
            row.add(pair)
            if (row.size == 2 || index == actions.lastIndex) {
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { (label, cmd) ->
                        OutlinedButton(onClick = { vm.gcode(cmd) }, modifier = Modifier.weight(1f)) {
                            Text(label, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                row = mutableListOf()
            }
        }
    }
}

@Composable
private fun NavButtonsCard(onNavigate: (AppScreen) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Button(onClick = { onNavigate(AppScreen.Tools) }, modifier = Modifier.weight(1f)) { Text("Инструменты", maxLines = 1, style = MaterialTheme.typography.labelSmall) }
        Button(onClick = { onNavigate(AppScreen.Spools) }, modifier = Modifier.weight(1f)) { Text("Катушки", maxLines = 1, style = MaterialTheme.typography.labelSmall) }
        Button(onClick = { onNavigate(AppScreen.Calibration) }, modifier = Modifier.weight(1f)) { Text("Калибровки", maxLines = 1, style = MaterialTheme.typography.labelSmall) }
    }
}

@Composable
private fun CameraCard(url: String, compact: Boolean) {
    val context = LocalContext.current
    SectionCard(title = "Камера") {
        CameraPreview(url, Modifier.height(if (compact) 180.dp else 260.dp))
        OutlinedButton(onClick = {
            try {
                (context as? android.app.Activity)?.enterPictureInPictureMode(
                    android.app.PictureInPictureParams.Builder().build()
                )
            } catch (_: Exception) { }
        }) { Text("Картинка в картинке") }
    }
}
