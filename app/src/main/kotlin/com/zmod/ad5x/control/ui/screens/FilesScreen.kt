package com.zmod.ad5x.control.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Visibility
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zmod.ad5x.control.util.SharedFile
import com.zmod.ad5x.control.util.NavRequest
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.unit.dp
import com.zmod.ad5x.control.ui.components.ConfirmDialog
import com.zmod.ad5x.control.ui.components.LabeledValue
import com.zmod.ad5x.control.ui.components.SectionCard
import com.zmod.ad5x.control.ui.components.StatusPill
import com.zmod.ad5x.control.ui.main.MainViewModel
import com.zmod.ad5x.control.ui.main.UiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private enum class Kind { ALL, GCODE, THREE_MF }
private enum class Sort { DATE, NAME, SIZE }

@Composable
fun FilesScreen(state: UiState, vm: MainViewModel) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { vm.loadFiles() }
    var slot by remember(state.settings.defaultSlot) { mutableStateOf(state.settings.defaultSlot.toString()) }
    var mode by remember { mutableStateOf("orca") }
    var query by remember { mutableStateOf("") }
    val requestedFile by NavRequest.file.collectAsStateWithLifecycle()
    LaunchedEffect(requestedFile) {
        requestedFile?.let { query = it }
    }
    var kind by remember { mutableStateOf(Kind.ALL) }
    var sort by remember { mutableStateOf(Sort.DATE) }
    var confirmFile by remember { mutableStateOf<String?>(null) }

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
        OutlinedTextField(slot, { slot = it }, label = { Text("Слот IFS для T0") }, singleLine = true)
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { mode = "orca"; picker.launch("*/*") }, Modifier.weight(1f)) {
                Text("В Orca / принтер", maxLines = 1, style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(onClick = { mode = "moon"; picker.launch("*/*") }, Modifier.weight(1f)) {
                Text("В Moonraker", maxLines = 1, style = MaterialTheme.typography.labelSmall)
            }
        }
        if (state.busy && state.previewFile == null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(16.dp).padding(end = 8.dp))
                Text(state.lastAction, style = MaterialTheme.typography.bodySmall)
            }
        }
        Text("ORCA_FF передаёт materialMappings и запускает печать с T0 → выбранный слот.", style = MaterialTheme.typography.bodySmall)
    }

    val shared by SharedFile.pending.collectAsStateWithLifecycle()
    if (shared != null) {
        SectionCard(title = "Файл из другого приложения") {
            Text("${shared!!.name} (${formatSize(shared!!.bytes.size.toLong())})")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    vm.uploadOrca(shared!!.name, shared!!.bytes, slot.toIntOrNull() ?: 2)
                    SharedFile.consume()
                }, Modifier.weight(1f)) { Text("В Orca", maxLines = 1, style = MaterialTheme.typography.labelSmall) }
                OutlinedButton(onClick = {
                    vm.uploadMoonraker(shared!!.name, shared!!.bytes)
                    SharedFile.consume()
                }, Modifier.weight(1f)) { Text("В Moonraker", maxLines = 1, style = MaterialTheme.typography.labelSmall) }
            }
        }
    }

    val visible = state.files.filter { f ->
        f.name.contains(query, ignoreCase = true) && when (kind) {
            Kind.ALL -> true
            Kind.GCODE -> f.name.endsWith(".gcode", true)
            Kind.THREE_MF -> f.name.endsWith(".3mf", true)
        }
    }.let { list ->
        when (sort) {
            Sort.DATE -> list.sortedByDescending { it.modified }
            Sort.NAME -> list.sortedBy { it.name.lowercase() }
            Sort.SIZE -> list.sortedByDescending { it.size }
        }
    }

    SectionCard(title = "Файлы на принтере (${visible.size}/${state.files.size})", icon = Icons.Filled.Folder) {
        OutlinedTextField(query, { query = it }, label = { Text("Поиск по имени") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Kind.entries.forEach { k ->
                FilterChip(selected = kind == k, onClick = { kind = k }, label = {
                    Text(when (k) { Kind.ALL -> "Все"; Kind.GCODE -> "G-code"; Kind.THREE_MF -> "3MF" },
                        style = MaterialTheme.typography.labelSmall)
                })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Sort.entries.forEach { s ->
                FilterChip(selected = sort == s, onClick = { sort = s }, label = {
                    Text(when (s) { Sort.DATE -> "Дата"; Sort.NAME -> "Имя"; Sort.SIZE -> "Размер" },
                        style = MaterialTheme.typography.labelSmall)
                })
            }
            OutlinedButton(onClick = { vm.loadFiles() }) { Text("Обновить", style = MaterialTheme.typography.labelSmall) }
        }
        visible.forEach { f ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(fileIcon(f.name), contentDescription = null, tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp).padding(end = 4.dp))
                Text(f.name, Modifier.weight(1f), maxLines = 1, style = MaterialTheme.typography.bodyMedium)
                StatusPill(formatSize(f.size), MaterialTheme.colorScheme.primary)
                Text(formatDate(f.modified), style = MaterialTheme.typography.labelSmall)
                IconButton(onClick = { vm.openPreview(f.name) }) {
                    Icon(Icons.Filled.Visibility, contentDescription = "Просмотр", modifier = Modifier.size(18.dp))
                }
                OutlinedButton(onClick = { confirmFile = f.name }) {
                    Text("Старт", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        if (visible.isEmpty()) Text("Нет файлов по фильтру")
    }

    confirmFile?.let { name ->
        ConfirmDialog(
            title = "Запустить печать?",
            message = "Файл $name будет отправлен на принтер. Убедитесь, что стол свободен и филамент заправлен.",
            confirmLabel = "Старт",
            onConfirm = { vm.startFile(name) },
            onDismiss = { confirmFile = null },
        )
    }

    state.previewFile?.let { meta -> FilePreviewDialog(meta, vm) }
}

@Composable
private fun FilePreviewDialog(meta: com.zmod.ad5x.control.data.FileMetadata, vm: MainViewModel) {
    Dialog(onDismissRequest = { vm.closePreview() }) {
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(16.dp)) {
                Text(meta.filename, style = MaterialTheme.typography.titleMedium)
                val thumb = meta.thumbnails.maxByOrNull { it.width }
                if (thumb != null) {
                    val bitmap by produceState<Bitmap?>(null, thumb.relativePath) {
                        value = withContext(Dispatchers.IO) {
                            try {
                                BitmapFactory.decodeStream(URL(vm.thumbnailUrl(thumb.relativePath)).openStream())
                            } catch (e: Exception) { null }
                        }
                    }
                    bitmap?.let {
                        Image(it.asImageBitmap(), contentDescription = "Превью модели",
                            modifier = Modifier.fillMaxWidth().height(170.dp).padding(vertical = 8.dp))
                    } ?: Text("Превью недоступно", style = MaterialTheme.typography.bodySmall)
                }
                LabeledValue("Слайсер", "${meta.slicer} ${meta.slicerVersion}".trim())
                LabeledValue("Слои", meta.layerCount.toString())
                LabeledValue("Время", "${meta.estimatedTime.toInt() / 60} мин")
                val filament = meta.filamentType.trim('[', ']', '"').split(',').firstOrNull()?.trim().orEmpty()
                LabeledValue("Филамент", "$filament, ${meta.filamentTotal.toInt()} мм")
                TextButton(onClick = { vm.closePreview() }, Modifier.align(Alignment.End)) { Text("Закрыть") }
            }
        }
    }
}

private fun fileIcon(name: String): ImageVector = when {
    name.endsWith(".3mf", true) -> Icons.Filled.Layers
    name.endsWith(".gcode", true) -> Icons.Filled.Code
    else -> Icons.Filled.Folder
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

private fun formatSize(bytes: Long): String = when {
    bytes >= 1_000_000 -> "%.1f MB".format(bytes / 1_000_000.0)
    bytes >= 1_000 -> "%.0f KB".format(bytes / 1_000.0)
    else -> "$bytes B"
}

private fun formatDate(epochSeconds: Double): String = try {
    DateTimeFormatter.ofPattern("dd.MM HH:mm").format(
        Instant.ofEpochSecond(epochSeconds.toLong()).atZone(ZoneId.systemDefault())
    )
} catch (e: Exception) { "—" }
