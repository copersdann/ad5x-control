package com.zmod.ad5x.control.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Upload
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.zmod.ad5x.control.ui.components.SectionCard
import com.zmod.ad5x.control.ui.main.MainViewModel
import com.zmod.ad5x.control.ui.main.UiState

@Composable
fun FilesScreen(state: UiState, vm: MainViewModel) {
    val context = LocalContext.current
    var slot by remember { mutableStateOf("2") }
    var mode by remember { mutableStateOf("orca") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        if (bytes != null) {
            val name = fileName(context, uri)
            if (mode == "orca") vm.uploadOrca(name, bytes, slot.toIntOrNull() ?: 2)
            else vm.uploadMoonraker(name, bytes)
        }
    }

    SectionCard(title = "Отправка файла", icon = Icons.Filled.Upload) {
        OutlinedTextField(value = slot, onValueChange = { slot = it }, label = { Text("Слот IFS для T0") }, singleLine = true)
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { mode = "orca"; picker.launch("*/*") }, modifier = Modifier.weight(1f)) { Text("В Orca / принтер") }
            OutlinedButton(onClick = { mode = "moon"; picker.launch("*/*") }, modifier = Modifier.weight(1f)) { Text("В Moonraker") }
        }
        Text("ORCA_FF передаёт materialMappings и запускает печать с T0 → выбранный слот.", style = MaterialTheme.typography.bodySmall)
    }

    SectionCard(title = "Файлы на принтере (${state.files.size})", icon = Icons.Filled.Folder) {
        state.files.forEach { f ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(f.name, Modifier.weight(1f), maxLines = 1)
                OutlinedButton(onClick = { vm.startFile(f.name) }) { Text("Старт") }
            }
        }
    }
}

private fun fileName(context: Context, uri: Uri): String {
    var name: String? = null
    context.contentResolver.query(uri, null, null, null, null)?.use { c ->
        val idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
        if (idx >= 0 && c.moveToFirst()) name = c.getString(idx)
    }
    var result = name ?: uri.lastPathSegment ?: "upload.gcode"
    if (!result.contains('.')) result += ".gcode"
    return result
}
