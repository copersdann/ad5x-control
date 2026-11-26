package com.zmod.ad5x.control.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.zmod.ad5x.control.util.BiometricGate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zmod.ad5x.control.ui.components.ConfirmDialog
import com.zmod.ad5x.control.ui.components.SectionCard
import com.zmod.ad5x.control.ui.components.StatusPill
import com.zmod.ad5x.control.ui.main.MainViewModel
import com.zmod.ad5x.control.ui.main.UiState

private val MATERIAL_TYPES = listOf("PETG", "PLA", "ABS", "TPU", "PLA-CF", "PETG-CF", "SILK")

private data class IfsAction(
    val title: String,
    val command: String,
    val description: String,
    val dangerous: Boolean = false,
)

private val IFS_ACTIONS = listOf(
    IfsAction("Тарировка весов", "LOAD_CELL_TARE",
        "Обнуляет показание тензодатчика H1. Делайте перед работой с IFS или при ложных срабатываниях контроля веса."),
    IfsAction("Состояние цветов", "GET_ZCOLOR",
        "Выводит в консоль текущий материал, цвет и номер активного слота для каждого из 4 IFS-каналов."),
    IfsAction("Разблокировать IFS", "IFS_UNLOCK",
        "Снимает блокировку механизма IFS. Используйте после ошибки подачи или при заклинивании катушки."),
    IfsAction("Загрузить пруток", "LOAD_FILAMENT",
        "Общая загрузка прутка в экструдер через текущий активный слот. Альтернатива IN_ZCOLOR SLOT=n NAPR=0."),
    IfsAction("Продуть сопло", "PURGE_FILAMENT",
        "Продавливает небольшое количество филамента через сопло для смены материала или после простоя."),
    IfsAction("Сброс катушки", "CLEAR_ACTIVE_SPOOL",
        "Сбрасывает запомненный Z-Mod активный spool. После этого нужно снова указать слот через SET_EXTRUDER_SLOT.", true),
    IfsAction("Контроль Z вкл", "ZCONTROL_ON",
        "Включает контроль веса/зазора во время печати (NOZZLE_CONTROL). При срабатывании вызывает ABORT или PAUSE."),
    IfsAction("Контроль Z выкл", "ZCONTROL_OFF",
        "Отключает контроль Z на время ручных операций. Обязательно включите обратно перед печатью.", true),
)

@Composable
fun IfsScreen(state: UiState, vm: MainViewModel) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { vm.loadSensors() }
    var slotNo by remember(state.settings.defaultSlot) { mutableStateOf(state.settings.defaultSlot.toString()) }
    var type by remember { mutableStateOf("PETG") }
    var red by remember { mutableFloatStateOf(0x26.toFloat()) }
    var green by remember { mutableFloatStateOf(0xA6.toFloat()) }
    var blue by remember { mutableFloatStateOf(0x9A.toFloat()) }
    var showReset by remember { mutableStateOf(false) }
    var actionDetail by remember { mutableStateOf<IfsAction?>(null) }
    val hex = "%02X%02X%02X".format(red.toInt(), green.toInt(), blue.toInt())
    val active = state.activeSlot

    SectionCard(title = "Активный инструмент", icon = Icons.Filled.Layers) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("T0 → слот $active", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            StatusPill(if (state.busy) "ОПЕРАЦИЯ" else "ГОТОВ", if (state.busy) Color(0xFFF9A825) else Color(0xFF2E7D32))
        }
        if (state.busy) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(18.dp))
                Text("  ${state.lastAction}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }

    SectionCard(title = "Слоты IFS (${state.slots.size})") {
        state.slots.forEach { slot ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(34.dp).background(parseColor(slot.materialColor), RoundedCornerShape(10.dp))
                        .border(if (slot.slotId == active) 3.dp else 1.dp,
                            if (slot.slotId == active) MaterialTheme.colorScheme.primary else Color.Gray,
                            RoundedCornerShape(10.dp))
                )
                Text("${slot.slotId} · ${slot.materialName ?: "—"} · ${slot.materialColor ?: ""}", Modifier.weight(1f))
                StatusPill(if (slot.hasFilament) "есть" else "пусто", if (slot.hasFilament) Color(0xFF2E7D32) else Color(0xFF9E9E9E))
            }
        }
        if (state.slots.isEmpty()) Text("Нет данных — проверьте ORCA_FF (порт 8898)")
    }

    SectionCard(title = "Слот: выбор и заправка") {
        OutlinedTextField(slotNo, { slotNo = it }, label = { Text("Слот 1–4") }, singleLine = true)
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(onClick = { vm.setExtruderSlot(slotNo.toIntOrNull() ?: 2) }, Modifier.weight(1f)) {
                Text("T0", maxLines = 1, style = MaterialTheme.typography.labelSmall)
            }
            Button(onClick = { vm.loadSlot(slotNo.toIntOrNull() ?: 2) }, Modifier.weight(1f)) {
                Text("Заправить", maxLines = 1, style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(onClick = { vm.unloadSlot(slotNo.toIntOrNull() ?: 2) }, Modifier.weight(1f)) {
                Text("Выгрузить", maxLines = 1, style = MaterialTheme.typography.labelSmall)
            }
        }
        Text("IN_ZCOLOR заправляет катушку (~74 с), UNLOAD_FILAMENT выгружает пруток из головки.", style = MaterialTheme.typography.bodySmall)
    }

    SectionCard(title = "Цвет и материал слота") {
        MATERIAL_TYPES.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { t ->
                    FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t, style = MaterialTheme.typography.labelSmall) })
                }
            }
        }
        ColorSlider("R", red) { red = it }
        ColorSlider("G", green) { green = it }
        ColorSlider("B", blue) { blue = it }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).background(parseColor("#$hex"), RoundedCornerShape(8.dp))
                .border(1.dp, Color.Gray, RoundedCornerShape(8.dp)))
            Text("  #$hex  ·  $type", style = MaterialTheme.typography.titleMedium)
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(onClick = { vm.changeColor(slotNo.toIntOrNull() ?: 2, type, hex) }, Modifier.weight(1f)) {
                Text("Записать", maxLines = 1, style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(onClick = { showReset = true }, Modifier.weight(1f)) {
                Text("Сбросить все", maxLines = 1, style = MaterialTheme.typography.labelSmall)
            }
        }
    }

    SectionCard(title = "Сервис IFS — 8 команд") {
        val sensors = state.sensors
        if (sensors != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusPill("IFS ${if (sensors.ifsDetected) "есть" else "нет"}",
                    if (sensors.ifsDetected) Color(0xFF2E7D32) else Color(0xFF9E9E9E))
                StatusPill("Головка ${if (sensors.headDetected) "есть" else "нет"}",
                    if (sensors.headDetected) Color(0xFF2E7D32) else Color(0xFF9E9E9E))
            }
            Text("Датчики: IFS ${if (sensors.ifsEnabled) "активен" else "выкл"}, головка ${if (sensors.headEnabled) "активен" else "выкл"}",
                style = MaterialTheme.typography.bodySmall)
        } else {
            OutlinedButton(onClick = { vm.loadSensors() }) { Text("Прочитать датчики") }
        }
        IFS_ACTIONS.forEach { action ->
            Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                Text(action.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(action.description, style = MaterialTheme.typography.bodySmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(action.command, Modifier.weight(1f), style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary)
                    OutlinedButton(onClick = { actionDetail = action }) {
                        Text("Выполнить", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        val status = state.lastAction
        if (status.isNotBlank()) {
            Text("Последнее: $status", style = MaterialTheme.typography.bodySmall,
                color = if (state.error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
        }
        if (state.busy) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(14.dp))
                Text("  Выполнение…", style = MaterialTheme.typography.bodySmall)
            }
        }
    }

    actionDetail?.let { action ->
        ConfirmDialog(
            title = action.title,
            message = "${action.description}\n\nКоманда: ${action.command}",
            confirmLabel = "Выполнить",
            destructive = action.dangerous,
            onConfirm = {
                BiometricGate.authenticate(context, state.settings.biometricEnabled && action.dangerous) {
                    if (action.command == "LOAD_CELL_TARE") vm.tare() else vm.gcode(action.command)
                }
            },
            onDismiss = { actionDetail = null },
        )
    }

    if (showReset) {
        ConfirmDialog(
            title = "Сбросить цвета слотов?",
            message = "RESET_ZCOLOR вернёт стандартные цвета всех четырёх слотов.",
            confirmLabel = "Сбросить", destructive = true,
            onConfirm = { BiometricGate.authenticate(context) { vm.resetColors() } }, onDismiss = { showReset = false },
        )
    }
}

@Composable
private fun ColorSlider(label: String, value: Float, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text("$label ${value.toInt()}", Modifier.size(56.dp))
        Slider(value = value, onValueChange = onChange, valueRange = 0f..255f, modifier = Modifier.weight(1f))
    }
}

private fun parseColor(hex: String?): Color = try {
    Color(0xFF000000L or (hex?.trimStart('#')?.toLong(16) ?: 0L))
} catch (e: Exception) { Color(0xFF424242) }
