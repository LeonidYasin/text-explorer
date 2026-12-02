package com.textexplorer.app.ui.explorer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BookmarkRemove
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.textexplorer.app.data.files.FileRepository
import com.textexplorer.app.data.files.StorageHelper
import com.textexplorer.app.data.model.BookmarkItem
import com.textexplorer.app.data.model.FileEntry
import com.textexplorer.app.data.model.RecentFileItem
import com.textexplorer.app.ui.PendingOpenConfirm

@Composable
fun CreateEntryDialog(
    isFolder: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    val error = remember(name) {
        if (name.isEmpty()) null else FileRepository.validateEntryName(name)
    }

    val quickTemplates = if (isFolder) {
        listOf(".config", ".hidden", "notes", "scripts")
    } else {
        listOf("notes.txt", "README.md", ".env", ".gitignore", ".nomedia", "script.sh")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isFolder) "Новая папка" else "Новый текстовый файл") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (isFolder) "Имя папки" else "Имя файла (можно с точкой .)") },
                    placeholder = { Text(if (isFolder) "например: .config" else "например: .env или notes.txt") },
                    singleLine = true,
                    isError = error != null,
                    supportingText = error?.let { msg -> { Text(msg) } },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Быстрые шаблоны:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickTemplates.forEach { tpl ->
                        AssistChip(
                            onClick = { name = tpl },
                            label = { Text(tpl) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name.trim()) },
                enabled = name.trim().isNotEmpty() && error == null
            ) {
                Text(if (isFolder) "Создать" else "Создать и открыть")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@Composable
fun RenameEntryDialog(
    entry: FileEntry,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember(entry.path) { mutableStateOf(entry.name) }
    val error = remember(name) { FileRepository.validateEntryName(name) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Переименовать") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Новое имя") },
                singleLine = true,
                isError = error != null,
                supportingText = error?.let { msg -> { Text(msg) } },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name.trim()) },
                enabled = name.trim().isNotEmpty() && error == null && name.trim() != entry.name
            ) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@Composable
fun DeleteConfirmDialog(
    entries: List<FileEntry>,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val previewNames = entries.take(5).joinToString("\n") { "• ${it.name}" }
    val extra = if (entries.size > 5) "\n…и ещё ${entries.size - 5}" else ""

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Удалить (${entries.size})?") },
        text = {
            Text(
                text = "Удаление необратимо. Будут удалены:\n\n$previewNames$extra",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Удалить", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@Composable
fun EntryDetailsDialog(
    entry: FileEntry,
    onDismiss: () -> Unit,
    onCopyPath: () -> Unit,
    onShare: (() -> Unit)?
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = entry.name,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DetailLine("Тип", if (entry.isDirectory) "Папка" else if (entry.isLikelyText) "Текстовый файл" else "Файл")
                DetailLine("Скрытый", if (entry.isHidden) "Да (начинается с . или системный)" else "Нет")
                if (!entry.isDirectory) {
                    DetailLine("Размер", "${StorageHelper.formatSize(entry.sizeBytes)} (${entry.sizeBytes} Б)")
                } else if (entry.itemCount != null) {
                    DetailLine("Элементов", "${entry.itemCount}")
                }
                DetailLine("Изменён", StorageHelper.formatDateTime(entry.lastModifiedMs))
                DetailLine(
                    "Доступ",
                    buildString {
                        append(if (entry.canRead) "Чтение" else "Нет чтения")
                        append(" / ")
                        append(if (entry.canWrite) "Запись" else "Только чтение")
                    }
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Путь:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = entry.path,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Закрыть") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onCopyPath) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Путь")
                }
                if (onShare != null) {
                    TextButton(onClick = onShare) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Поделиться")
                    }
                }
            }
        }
    )
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
fun PendingOpenConfirmDialog(
    pending: PendingOpenConfirm,
    onDismiss: () -> Unit,
    onInstallApk: () -> Unit,
    onOpenWithSystem: (forceChooser: Boolean) -> Unit,
    onOpenAsText: () -> Unit
) {
    val entry = pending.entry
    val title = when {
        entry.isApk -> "APK-пакет"
        pending.isBinaryWarning -> "Открыть файл"
        else -> "Крупный текстовый файл"
    }
    val subtitle = when {
        entry.isApk -> "Файл «${entry.name}» (${StorageHelper.formatSize(entry.sizeBytes)})."
        pending.isBinaryWarning -> "Файл «${entry.name}» (${StorageHelper.formatSize(entry.sizeBytes)}) не похож на обычный текст."
        else -> "Размер «${entry.name}» — ${StorageHelper.formatSize(entry.sizeBytes)} (>2 МБ), открытие в редакторе может занять время."
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(6.dp))
                if (entry.isApk) {
                    ListItem(
                        headlineContent = { Text("Установить APK") },
                        leadingContent = {
                            Icon(
                                Icons.Default.Android,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        modifier = Modifier.clickable(onClick = onInstallApk)
                    )
                }
                ListItem(
                    headlineContent = { Text("Открыть в приложении") },
                    leadingContent = {
                        Icon(
                            Icons.Default.OpenInNew,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    modifier = Modifier.clickable { onOpenWithSystem(false) }
                )
                ListItem(
                    headlineContent = { Text("Открыть с помощью…") },
                    leadingContent = {
                        Icon(Icons.Default.OpenInNew, contentDescription = null)
                    },
                    modifier = Modifier.clickable { onOpenWithSystem(true) }
                )
                ListItem(
                    headlineContent = { Text("Открыть как текст") },
                    leadingContent = {
                        Icon(Icons.Default.Description, contentDescription = null)
                    },
                    modifier = Modifier.clickable(onClick = onOpenAsText)
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarksAndRecentsSheet(
    currentDirectory: String,
    bookmarks: List<BookmarkItem>,
    recentFiles: List<RecentFileItem>,
    onDismiss: () -> Unit,
    onSelectDirectory: (String) -> Unit,
    onSelectRecentFile: (String) -> Unit,
    onToggleCurrentBookmark: () -> Unit,
    onRemoveBookmark: (String) -> Unit,
    onClearRecents: () -> Unit
) {
    val isCurrentBookmarked = bookmarks.any { it.path == currentDirectory }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Закладки", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = onToggleCurrentBookmark) {
                        Icon(
                            imageVector = if (isCurrentBookmarked) Icons.Default.BookmarkRemove else Icons.Default.BookmarkAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isCurrentBookmarked) "Убрать текущую" else "Добавить текущую")
                    }
                }
            }

            items(bookmarks, key = { "bm_${it.path}" }) { item ->
                ListItem(
                    headlineContent = { Text(item.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    supportingContent = {
                        Text(
                            item.path,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    leadingContent = {
                        Icon(
                            imageVector = if (item.path == currentDirectory) Icons.Default.Bookmark else Icons.Default.Folder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingContent = {
                        IconButton(onClick = { onRemoveBookmark(item.path) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Удалить закладку")
                        }
                    },
                    modifier = Modifier.clickable {
                        onDismiss()
                        onSelectDirectory(item.path)
                    }
                )
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Недавние файлы", style = MaterialTheme.typography.titleMedium)
                    }
                    if (recentFiles.isNotEmpty()) {
                        TextButton(onClick = onClearRecents) {
                            Text("Очистить")
                        }
                    }
                }
            }

            if (recentFiles.isEmpty()) {
                item {
                    Text(
                        text = "Недавних файлов пока нет",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            } else {
                items(recentFiles, key = { "rec_${it.path}" }) { item ->
                    ListItem(
                        headlineContent = { Text(item.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        supportingContent = {
                            Text(
                                item.path,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        leadingContent = {
                            Icon(Icons.Default.Description, contentDescription = null)
                        },
                        modifier = Modifier.clickable {
                            onDismiss()
                            onSelectRecentFile(item.path)
                        }
                    )
                }
            }
        }
    }
}
