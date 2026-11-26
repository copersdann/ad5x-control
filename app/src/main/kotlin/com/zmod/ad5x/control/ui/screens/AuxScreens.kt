package com.zmod.ad5x.control.ui.screens

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Scale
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
import androidx.compose.ui.unit.dp
import com.zmod.ad5x.control.ui.components.SectionCard
import com.zmod.ad5x.control.ui.main.MainViewModel
import com.zmod.ad5x.control.ui.main.UiState

@Composable
fun SpoolsScreen(state: UiState, vm: MainViewModel) {
    var spoolId by remember { mutableStateOf("1") }
    var weight by remember { mutableStateOf("500") }
    SectionCard(title = "Весы ESP32 / Spoolman", icon = Icons.Filled.Scale) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
            Button(onClick = { vm.loadScale() }, Modifier.weight(1f)) { Text("Опросить весы") }
            OutlinedButton(onClick = { vm.loadSpoolman() }, Modifier.weight(1f)) { Text("Spoolman") }
        }
    }
    SectionCard(title = "Весы (Weight API)") {
        Text(state.scaleText, style = MaterialTheme.typography.bodySmall)
    }
    SectionCard(title = "Spoolman (спулы)") {
        Text(state.spoolText, style = MaterialTheme.typography.bodySmall)
    }
    SectionCard(title = "Записать остаток в Spoolman") {
        OutlinedTextField(spoolId, { spoolId = it }, label = { Text("ID спулы") }, singleLine = true)
        OutlinedTextField(weight, { weight = it }, label = { Text("Остаток, г") }, singleLine = true)
        Button(onClick = {
            vm.setSpoolWeight(spoolId.toIntOrNull() ?: 1, weight.toDoubleOrNull() ?: 0.0)
        }) { Text("Записать остаток") }
    }
    SectionCard(title = "Настройка") {
        Text("Base URL весов и Spoolman задаются в «Настройки → Интеграции».")
    }
}

private data class CalibStep(val name: String, val command: String, val whenText: String)

@Composable
fun CalibrationScreen() {
    val steps = listOf(
        CalibStep("PID экструдера", "PID_TUNE_EXTRUDER TEMPERATURE=255 COOLER=80", "После смены сопла/вентилятора; затем REBOOT"),
        CalibStep("PID стола", "PID_TUNE_BED TEMPERATURE=85", "После смены стола; затем REBOOT"),
        CalibStep("Винты стола", "BED_LEVEL_SCREWS_TUNE EXTRUDER_TEMP=130 BED_TEMP=85", "При неравной адгезии; вручную, несколько проходов"),
        CalibStep("Карта стола", "AUTO_FULL_BED_LEVEL EXTRUDER_TEMP=255 BED_TEMP=85 PROFILE=85", "После винтов/смены пластины"),
        CalibStep("Z-offset", "SET_GCODE_OFFSET / LOAD_ZOFFSET_NATIVE", "После работ с соплом/пластиной"),
        CalibStep("Input shaper", "ZSHAPER", "При ряби/созвоне; grafiki в mod_data"),
        CalibStep("Ремни", "BELTS_SHAPER_CALIBRATION", "После натяжки; нужны 256 МБ RAM + SWAP"),
        CalibStep("Pressure advance", "TEST_PA", "При смене филамента/сопла"),
    )
    SectionCard(title = "План калибровок", icon = Icons.Filled.Build) {
        steps.forEach { step ->
            Text(step.name, style = MaterialTheme.typography.titleSmall)
            Text(step.command, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            Text(step.whenText, style = MaterialTheme.typography.bodySmall)
            androidx.compose.foundation.layout.Spacer(Modifier.padding(4.dp))
        }
    }
    SectionCard(title = "Важно") {
        Text("Калибровки не запускаются из приложения без вашего решения. Перед замерами зонда при ошибке выполните FIRMWARE_RESTART.")
    }
}
