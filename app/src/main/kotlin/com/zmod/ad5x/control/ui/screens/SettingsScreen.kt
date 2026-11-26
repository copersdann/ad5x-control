package com.zmod.ad5x.control.ui.screens

import android.Manifest
import android.app.Activity
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.zmod.ad5x.control.startMonitor
import com.zmod.ad5x.control.stopMonitor
import com.zmod.ad5x.control.data.AppSettings
import com.zmod.ad5x.control.ui.components.LabeledValue
import com.zmod.ad5x.control.ui.components.SectionCard
import com.zmod.ad5x.control.ui.main.MainViewModel
import com.zmod.ad5x.control.ui.main.UiState

@Composable
fun SettingsScreen(state: UiState, vm: MainViewModel) {
    val context = LocalContext.current
    val s = state.settings
    var host by remember(s.host) { mutableStateOf(s.host) }
    var moon by remember(s.moonrakerPort) { mutableStateOf(s.moonrakerPort.toString()) }
    var orca by remember(s.orcaPort) { mutableStateOf(s.orcaPort.toString()) }
    var cam by remember(s.cameraPort) { mutableStateOf(s.cameraPort.toString()) }
    var poll by remember(s.pollSeconds) { mutableStateOf(s.pollSeconds.toString()) }
    var notify by remember(s.notifyOnFinish) { mutableStateOf(s.notifyOnFinish) }
    var monitor by remember(s.monitorService) { mutableStateOf(s.monitorService) }
    var dynamicColor by remember(s.dynamicColor) { mutableStateOf(s.dynamicColor) }
    var autoRefresh by remember(s.autoRefresh) { mutableStateOf(s.autoRefresh) }
    var biometric by remember(s.biometricEnabled) { mutableStateOf(s.biometricEnabled) }
    var keepOn by remember(s.keepScreenOn) { mutableStateOf(s.keepScreenOn) }
    var internalMacros by remember(s.showInternalMacros) { mutableStateOf(s.showInternalMacros) }
    var defaultSlot by remember(s.defaultSlot) { mutableStateOf(s.defaultSlot.toString()) }
    var alias by remember(s.printerAlias) { mutableStateOf(s.printerAlias) }
    var cards by remember(s.dashboardCards) { mutableStateOf(s.dashboardCards) }
    var compact by remember(s.compactMode) { mutableStateOf(s.compactMode) }
    var accent by remember(s.accent) { mutableStateOf(s.accent) }
    var widgetMode by remember(s.widgetMode) { mutableStateOf(s.widgetMode) }
    var kiosk by remember { mutableStateOf(false) }
    var scale by remember(s.scaleBaseUrl) { mutableStateOf(s.scaleBaseUrl) }
    var spoolman by remember(s.spoolmanBaseUrl) { mutableStateOf(s.spoolmanBaseUrl) }
    var serial by remember(s.serial) { mutableStateOf(s.serial) }
    var apiKey by remember(s.apiKey) { mutableStateOf(s.apiKey) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    SectionCard(title = "Подключение", icon = Icons.Filled.Settings) {
        OutlinedTextField(host, { host = it }, label = { Text("IP принтера") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(moon, { moon = it }, label = { Text("Moonraker") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(orca, { orca = it }, label = { Text("ORCA_FF") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(cam, { cam = it }, label = { Text("Камера") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(poll, { poll = it }, label = { Text("Опрос, с") }, singleLine = true, modifier = Modifier.weight(1f))
        }
    }

    SectionCard(title = "ORCA_FF идентификация") {
        OutlinedTextField(serial, { serial = it }, label = { Text("Serial number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(apiKey, { apiKey = it }, label = { Text("API key / check code") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    }

    SectionCard(title = "Интеграции") {
        OutlinedTextField(scale, { scale = it }, label = { Text("Весы ESP32 base URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(spoolman, { spoolman = it }, label = { Text("Spoolman base URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    }

    SectionCard(title = "Профиль и автоматизация") {
        OutlinedTextField(alias, { alias = it }, label = { Text("Имя принтера") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(defaultSlot, { defaultSlot = it }, label = { Text("Слот по умолчанию для T0") }, singleLine = true)
    }

    SectionCard(title = "Автоматизация и безопасность") {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            Text("Автообновление статуса", Modifier.weight(1f))
            Switch(checked = autoRefresh, onCheckedChange = { autoRefresh = it })
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            Text("Биометрия на опасные действия", Modifier.weight(1f))
            Switch(checked = biometric, onCheckedChange = { biometric = it })
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            Text("Держать экран включённым", Modifier.weight(1f))
            Switch(checked = keepOn, onCheckedChange = { keepOn = it })
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            Text("Показывать внутренние макросы", Modifier.weight(1f))
            Switch(checked = internalMacros, onCheckedChange = { internalMacros = it })
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            Text("Kiosk / Lock Task", Modifier.weight(1f))
            Switch(checked = kiosk, onCheckedChange = { value ->
                try {
                    val activity = context as? Activity
                    if (value) activity?.startLockTask() else activity?.stopLockTask()
                    kiosk = value
                } catch (_: Exception) { kiosk = false }
            })
        }
    }

    SectionCard(title = "Дашборд: порядок карточек") {
        val all = listOf(
            "status" to "Статус", "temps" to "Температуры", "chart" to "График",
            "control" to "Управление", "quick" to "Быстрые действия",
            "nav" to "Кнопки разделов", "camera" to "Камера",
        )
        val selected = cards.split(',').map { it.trim() }.filter { it.isNotBlank() }.toMutableList()
        all.forEach { (id, label) ->
            val visible = id in selected
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Checkbox(checked = visible, onCheckedChange = { checked ->
                    if (checked && id !in selected) selected.add(id)
                    else if (!checked) selected.remove(id)
                    cards = selected.joinToString(",")
                })
                Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                if (visible && selected.size > 1) {
                    val index = selected.indexOf(id)
                    OutlinedButton(onClick = {
                        if (index > 0) {
                            val copy = selected.toMutableList()
                            val tmp = copy[index - 1]; copy[index - 1] = copy[index]; copy[index] = tmp
                            cards = copy.joinToString(",")
                        }
                    }) { Text("↑", style = MaterialTheme.typography.labelSmall) }
                    OutlinedButton(onClick = {
                        if (index < selected.size - 1) {
                            val copy = selected.toMutableList()
                            val tmp = copy[index + 1]; copy[index + 1] = copy[index]; copy[index] = tmp
                            cards = copy.joinToString(",")
                        }
                    }) { Text("↓", style = MaterialTheme.typography.labelSmall) }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("default" to "По умолч.", "blue" to "Синий", "green" to "Зелёный", "orange" to "Оранж.", "purple" to "Фиолет.").forEach { (id, label) ->
                FilterChip(selected = accent == id, onClick = { accent = id }, label = { Text(label, style = MaterialTheme.typography.labelSmall) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("status" to "Виджет: статус", "temps" to "Температуры", "file" to "Файл", "all" to "Всё").forEach { (id, label) ->
                FilterChip(selected = widgetMode == id, onClick = { widgetMode = id }, label = { Text(label, style = MaterialTheme.typography.labelSmall) })
            }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            Text("Компактный режим", Modifier.weight(1f))
            Switch(checked = compact, onCheckedChange = { compact = it })
        }
    }

    SectionCard(title = "Тема и уведомления") {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            listOf("system", "light", "dark").forEach { t ->
                Button(onClick = { vm.setTheme(t) }, Modifier.weight(1f)) { Text(t) }
            }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            Text("Уведомлять о завершении", Modifier.weight(1f))
            Switch(checked = notify, onCheckedChange = { notify = it })
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            Text("Фоновая служба мониторинга", Modifier.weight(1f))
            Switch(checked = monitor, onCheckedChange = { monitor = it })
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            Text("Динамические цвета Android 12+", Modifier.weight(1f))
            Switch(checked = dynamicColor, onCheckedChange = { dynamicColor = it })
        }
        if (Build.VERSION.SDK_INT >= 33) {
            androidx.compose.material3.OutlinedButton(onClick = { permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                Text("Разрешить уведомления")
            }
        }
    }

    Button(onClick = {
        vm.saveSettings(AppSettings(
            host = host.trim(), moonrakerPort = moon.toIntOrNull() ?: 7125,
            orcaPort = orca.toIntOrNull() ?: 8898, cameraPort = cam.toIntOrNull() ?: 8080,
            serial = serial.trim(), apiKey = apiKey.trim(), pollSeconds = poll.toIntOrNull() ?: 5,
            scaleBaseUrl = scale.trim(), spoolmanBaseUrl = spoolman.trim(),
            theme = s.theme, notifyOnFinish = notify, monitorService = monitor,
            dynamicColor = dynamicColor, autoRefresh = autoRefresh, biometricEnabled = biometric,
            keepScreenOn = keepOn, showInternalMacros = internalMacros,
            defaultSlot = defaultSlot.toIntOrNull() ?: 2, printerAlias = alias.trim().ifBlank { "AD5X" },
            dashboardCards = cards, compactMode = compact, accent = accent, widgetMode = widgetMode,
        ))
        if (monitor) startMonitor(context) else stopMonitor(context)
    }, Modifier.fillMaxWidth()) { Text("Сохранить") }

    SectionCard(title = "Текущее состояние") {
        LabeledValue("Хост", "${s.host}:${s.moonrakerPort}")
        LabeledValue("ORCA_FF", ":${s.orcaPort}")
        LabeledValue("Тема", s.theme)
        LabeledValue("Служба", if (s.monitorService) "включена" else "выключена")
        Text("Cleartext HTTP разрешён для локальной сети принтера.", style = MaterialTheme.typography.bodySmall)
    }
}
