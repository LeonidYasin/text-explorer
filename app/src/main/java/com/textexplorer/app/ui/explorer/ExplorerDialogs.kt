package com.textexplorer.app.ui.explorer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BookmarkRemove
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.textexplorer.app.data.files.FileRepository
import com.textexplorer.app.data.files.StorageHelper
import com.textexplorer.app.data.model.BookmarkItem
import com.textexplorer.app.data.model.ClipboardOperation
import com.textexplorer.app.data.model.ConflictResolution
import com.textexplorer.app.data.model.FileClipboard
import com.textexplorer.app.data.model.FileEntry
import com.textexplorer.app.data.model.FileFilter
import com.textexplorer.app.data.model.FolderStats
import com.textexplorer.app.data.model.RecentFileItem
import com.textexplorer.app.data.model.SortOption
import com.textexplorer.app.data.model.StorageVolumeInfo
import com.textexplorer.app.data.model.ThemeMode
import com.textexplorer.app.ui.PasteConflictPrompt
import com.textexplorer.app.ui.PendingOpenConfirm
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeleteConfirmDialog(
    entries: List<FileEntry>,
    onDismiss: () -> Unit,
    onMoveToTrash: () -> Unit,
    onDeletePermanently: () -> Unit
) {
    val previewNames = entries.take(5).joinToString("\n") { "• ${it.name}" }
    val extra = if (entries.size > 5) "\n…и ещё ${entries.size - 5}" else ""

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Удалить (${entries.size})?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Переместить в корзину (можно восстановить) или удалить навсегда?\n\n$previewNames$extra",
                    style = MaterialTheme.typography.bodyMedium
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Отмена", maxLines = 1, softWrap = false)
                    }
                    TextButton(onClick = onDeletePermanently) {
                        Text(
                            "Навсегда",
                            color = MaterialTheme.colorScheme.error,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Button(onClick = onMoveToTrash) {
                        Text("В корзину", maxLines = 1, softWrap = false)
                    }
                }
            }
        },
        confirmButton = {}
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PasteConflictDialog(
    conflict: PasteConflictPrompt,
    onResolve: (resolution: ConflictResolution, applyToAll: Boolean) -> Unit,
    onCancel: () -> Unit
) {
    var applyToAll by remember(conflict.source.path) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onCancel,
        title = {
            Text(
                text = if (conflict.source.isDirectory || conflict.existingTarget.isDirectory) {
                    "Папка уже существует"
                } else {
                    "Файл уже существует"
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "В папке назначения уже есть «${conflict.existingTarget.name}».",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                HorizontalDivider()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (conflict.operation == ClipboardOperation.COPY) "Копируемый объект:" else "Перемещаемый объект:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = buildString {
                            if (!conflict.source.isDirectory) {
                                append(StorageHelper.formatSize(conflict.source.sizeBytes))
                                append(" • ")
                            } else {
                                append("Папка • ")
                            }
                            append(StorageHelper.formatDateTime(conflict.source.lastModifiedMs))
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Существующий объект:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = buildString {
                            if (!conflict.existingTarget.isDirectory) {
                                append(StorageHelper.formatSize(conflict.existingTarget.sizeBytes))
                                append(" • ")
                            } else {
                                append("Папка • ")
                            }
                            append(StorageHelper.formatDateTime(conflict.existingTarget.lastModifiedMs))
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                if (conflict.remainingCount > 0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { applyToAll = !applyToAll },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = applyToAll,
                            onCheckedChange = { applyToAll = it }
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Применить ко всем оставшимся (${conflict.remainingCount})",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TextButton(onClick = onCancel) {
                        Text("Отмена", maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(onClick = { onResolve(ConflictResolution.SKIP, applyToAll) }) {
                        Text("Пропустить", maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(onClick = { onResolve(ConflictResolution.KEEP_BOTH, applyToAll) }) {
                        Text("Переименовать", maxLines = 1, softWrap = false)
                    }
                    Button(onClick = { onResolve(ConflictResolution.REPLACE, applyToAll) }) {
                        Text("Заменить", maxLines = 1, softWrap = false)
                    }
                }
            }
        },
        confirmButton = {}
    )
}

@Composable
fun EntryDetailsDialog(
    entry: FileEntry,
    folderStats: FolderStats?,
    isLoadingFolderStats: Boolean,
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
                val typeLabel = when {
                    entry.isDirectory -> "Папка"
                    entry.isApk -> "Установочный пакет APK"
                    entry.isArchive -> "Архив"
                    entry.isScript -> "Скрипт"
                    entry.isLikelyText -> "Текстовый файл"
                    else -> "Файл"
                }
                DetailLine("Тип", typeLabel)
                DetailLine("Скрытый", if (entry.isHidden) "Да (начинается с . или системный)" else "Нет")
                if (!entry.isDirectory) {
                    DetailLine("Размер", "${StorageHelper.formatSize(entry.sizeBytes)} (${entry.sizeBytes} Б)")
                } else {
                    if (entry.itemCount != null) {
                        DetailLine("На уровне", "${entry.itemCount} элем.")
                    }
                    when {
                        isLoadingFolderStats -> DetailLine("Размер содержимого", "Подсчёт…")
                        folderStats != null -> {
                            DetailLine(
                                "Размер содержимого",
                                "${StorageHelper.formatSize(folderStats.totalSizeBytes)} (${folderStats.totalSizeBytes} Б)"
                            )
                            DetailLine(
                                "Внутри",
                                "${folderStats.fileCount} файл., ${folderStats.folderCount} пап."
                            )
                        }
                    }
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
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            softWrap = false,
            maxLines = 1
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun PendingOpenConfirmDialog(
    pending: PendingOpenConfirm,
    onDismiss: () -> Unit,
    onInstallApk: () -> Unit,
    onOpenArchive: () -> Unit,
    onExtractArchiveHere: () -> Unit,
    onOpenWithSystem: (forceChooser: Boolean) -> Unit,
    onShare: () -> Unit,
    onOpenAsText: () -> Unit
) {
    val entry = pending.entry
    val title = when {
        entry.isApk -> "APK-пакет"
        entry.isArchive -> "Архив"
        pending.isBinaryWarning -> "Открыть файл"
        else -> "Крупный текстовый файл"
    }
    val subtitle = when {
        entry.isApk -> "Файл «${entry.name}» (${StorageHelper.formatSize(entry.sizeBytes)})."
        entry.isArchive -> "Архив «${entry.name}» (${StorageHelper.formatSize(entry.sizeBytes)}). Выберите действие:"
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
                if (entry.isArchive) {
                    ListItem(
                        headlineContent = { Text("Просмотреть содержимое") },
                        leadingContent = {
                            Icon(
                                Icons.Default.FolderZip,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        modifier = Modifier.clickable(onClick = onOpenArchive)
                    )
                    if (!entry.isApk) {
                        ListItem(
                            headlineContent = { Text("Распаковать целиком в папку") },
                            leadingContent = {
                                Icon(
                                    Icons.Default.Unarchive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary
                                )
                            },
                            modifier = Modifier.clickable(onClick = onExtractArchiveHere)
                        )
                    }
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
                    headlineContent = { Text("Поделиться / Отправить") },
                    leadingContent = {
                        Icon(Icons.Default.Share, contentDescription = null)
                    },
                    modifier = Modifier.clickable(onClick = onShare)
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
    isStorageRootsView: Boolean,
    bookmarks: List<BookmarkItem>,
    recentFiles: List<RecentFileItem>,
    onDismiss: () -> Unit,
    onSelectBookmark: (BookmarkItem) -> Unit,
    onSelectRecentFile: (String) -> Unit,
    onToggleCurrentBookmark: () -> Unit,
    onRenameBookmark: (path: String, newName: String) -> Unit,
    onRemoveBookmark: (String) -> Unit,
    onClearRecents: () -> Unit
) {
    val isCurrentBookmarked = bookmarks.any { it.path == currentDirectory }
    var renameTarget by remember { mutableStateOf<BookmarkItem?>(null) }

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
                    Text("Закладки (${bookmarks.size})", style = MaterialTheme.typography.titleMedium)
                    if (!isStorageRootsView) {
                        TextButton(onClick = onToggleCurrentBookmark) {
                            Icon(
                                imageVector = if (isCurrentBookmarked) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isCurrentBookmarked) "Убрать текущую" else "Добавить текущую")
                        }
                    }
                }
            }

            if (bookmarks.isEmpty()) {
                item {
                    Text(
                        text = "Закладок пока нет — нажмите ★ у текущей папки или выберите «В закладки» в меню ⋮",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            } else {
                items(bookmarks, key = { "bm_${it.path}" }) { item ->
                    val isCurrent = item.path == currentDirectory
                    ListItem(
                        headlineContent = { Text(item.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        supportingContent = {
                            Text(
                                text = "${if (item.isDirectory) "Папка" else "Файл"} • ${item.path}",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        leadingContent = {
                            Icon(
                                imageVector = when {
                                    isCurrent -> Icons.Default.Star
                                    item.isDirectory -> Icons.Default.Folder
                                    else -> Icons.Default.Description
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        trailingContent = {
                            Row {
                                IconButton(onClick = { renameTarget = item }) {
                                    Icon(Icons.Default.DriveFileRenameOutline, contentDescription = "Переименовать закладку")
                                }
                                IconButton(onClick = { onRemoveBookmark(item.path) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Удалить закладку")
                                }
                            }
                        },
                        modifier = Modifier.clickable {
                            onDismiss()
                            onSelectBookmark(item)
                        }
                    )
                }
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

    renameTarget?.let { bm ->
        var newTitle by remember(bm.path) { mutableStateOf(bm.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Название закладки") },
            text = {
                OutlinedTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it },
                    label = { Text("Название") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenameBookmark(bm.path, newTitle)
                        renameTarget = null
                    },
                    enabled = newTitle.trim().isNotEmpty()
                ) {
                    Text("Сохранить")
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Отмена") }
            }
        )
    }
}

@Composable
fun CreateZipDialog(
    defaultName: String,
    itemCount: Int,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember(defaultName) { mutableStateOf(defaultName) }
    val normalized = if (name.trim().lowercase().endsWith(".zip")) name.trim() else "${name.trim()}.zip"
    val error = remember(name) {
        if (name.trim().isEmpty()) "Имя архива не может быть пустым"
        else FileRepository.validateEntryName(normalized)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Создать ZIP ($itemCount)") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Имя архива") },
                singleLine = true,
                isError = error != null,
                supportingText = error?.let { msg -> { Text(msg) } },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(normalized) },
                enabled = name.trim().isNotEmpty() && error == null
            ) {
                Text("Создать")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@Composable
fun HelpDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Справка (Help)") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HelpSection(
                    title = "1. Вкладки, 2 окна, закладки и скрытые файлы",
                    body = "• Скрытые файлы (.env, .gitignore, .config) видны по умолчанию.\n" +
                        "• Сверху работают вкладки как в браузере («+», «Открыть в новой вкладке») и режим «2 окна» для копирования/перемещения между двумя открытыми папками.\n" +
                        "• Нажмите ★ в строке пути или «В закладки» в меню ⋮ любой папки/файла, чтобы закрепить быстрый доступ."
                )
                HelpSection(
                    title = "2. Системный выбор файлов в других приложениях",
                    body = "• TextExplorer зарегистрирован в системном проводнике Android (DocumentsProvider) и как выборщик файлов (GET_CONTENT / OPEN_DOCUMENT / просмотр папок).\n" +
                        "• В любом приложении при выборе файла нажмите ≡ в системном диалоге «Файлы» и выберите «TextExplorer • Память» или «TextExplorer • Закладки» (включая скрытые файлы)."
                )
                HelpSection(
                    title = "3. Диски, миниатюры, сетка и просмотр фото",
                    body = "• Нажмите «↑» из «Памяти» (или «Диски»), чтобы увидеть накопители, занятое и свободное место.\n" +
                        "• Кнопка «Список / Сетка» переключает табличный вид и плитку с миниатюрами фото, видео и APK; нажатие на изображение открывает встроенный просмотрщик с зумом и поворотом."
                )
                HelpSection(
                    title = "3. Текстовый редактор",
                    body = "• Поддерживаются UTF-8, UTF-8 BOM, Windows-1251, ISO-8859-1, UTF-16 и переводы строк LF / CRLF.\n" +
                        "• В меню редактора доступны размер шрифта, моноширинный режим, перенос строк, номера строк, панель символов и переход к строке.\n" +
                        "• Поиск и замена поддерживают учёт регистра и замену всех совпадений."
                )
                HelpSection(
                    title = "4. Работа с архивами",
                    body = "• Поддерживаются .zip, .tar, .tar.gz, .tgz, .gz, а также просмотр .apk и .jar.\n" +
                        "• В просмотрщике архива можно переходить по папкам, просматривать текстовые файлы без распаковки, выделять отдельные файлы/папки для частичной распаковки или распаковать архив целиком.\n" +
                        "• Выделенные файлы и папки в проводнике можно сжать в .zip."
                )
                HelpSection(
                    title = "5. APK, скрипты и терминал",
                    body = "• Нажатие на .apk или медиафайл открывает диалог выбора («Установить APK», «Открыть в приложении», «Открыть как текст»).\n" +
                        "• Скрипты (.sh, .py, #!) по нажатию открываются в редакторе; запуск доступен кнопкой ▶ в редакторе или через меню «⋮».\n" +
                        "• Встроенный терминал (/system/bin/sh + toybox) и Termux открываются в любой выбранной папке."
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Понятно") }
        }
    )
}

@Composable
private fun HelpSection(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
fun AboutDialog(
    versionName: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("О программе TextExplorer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "TextExplorer v$versionName",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Простой нативный Android-проводник, текстовый редактор, менеджер архивов и терминал с полной поддержкой скрытых файлов и папок.",
                    style = MaterialTheme.typography.bodyMedium
                )
                HorizontalDivider()
                DetailLine("Платформа", "Android 8.0+ (API 26–35)")
                DetailLine("Архитектура UI", "Kotlin • Jetpack Compose • Material 3")
                DetailLine("Архивы", "ZIP, TAR, TAR.GZ, TGZ, GZ, APK/JAR")
                DetailLine("Оболочка", "/system/bin/sh (toybox) + Termux")
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Закрыть") }
        }
    )
}

@Composable
fun SettingsDialog(
    uiFontScale: Float,
    editorFontSizeSp: Float,
    editorMonospace: Boolean,
    editorWordWrap: Boolean,
    editorLineNumbers: Boolean,
    editorShowSymbolBar: Boolean,
    showHidden: Boolean,
    themeMode: ThemeMode,
    onSetUiFontScale: (Float) -> Unit,
    onSetEditorFontSizeSp: (Float) -> Unit,
    onSetEditorMonospace: (Boolean) -> Unit,
    onSetEditorWordWrap: (Boolean) -> Unit,
    onSetEditorLineNumbers: (Boolean) -> Unit,
    onSetEditorShowSymbolBar: (Boolean) -> Unit,
    onToggleShowHidden: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onDismiss: () -> Unit
) {
    val followSystemScale = uiFontScale <= 0f
    val displayScale = if (followSystemScale) 1.0f else uiFontScale
    val scalePercent = (displayScale * 100f).roundToInt()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Настройки") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Шрифт интерфейса",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                SettingSwitchRow(
                    title = "Системный размер шрифта",
                    checked = followSystemScale,
                    onCheckedChange = { follow ->
                        onSetUiFontScale(if (follow) 0f else 1.0f)
                    }
                )
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (followSystemScale) "Свой масштаб: (выкл)" else "Свой масштаб: $scalePercent%",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (!followSystemScale) {
                            TextButton(onClick = { onSetUiFontScale(1.0f) }) {
                                Text("100%")
                            }
                        }
                    }
                    Slider(
                        value = displayScale,
                        onValueChange = { raw ->
                            val snapped = ((raw * 20f).roundToInt() / 20f).coerceIn(0.75f, 1.35f)
                            onSetUiFontScale(snapped)
                        },
                        valueRange = 0.75f..1.35f,
                        steps = 11
                    )
                }

                HorizontalDivider()

                Text(
                    text = "Текстовый редактор",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = "Размер шрифта редактора: ${editorFontSizeSp.roundToInt()} sp",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Slider(
                        value = editorFontSizeSp,
                        onValueChange = { raw ->
                            onSetEditorFontSizeSp(raw.roundToInt().toFloat().coerceIn(11f, 24f))
                        },
                        valueRange = 11f..24f,
                        steps = 12
                    )
                }
                SettingSwitchRow(
                    title = "Моноширинный шрифт",
                    checked = editorMonospace,
                    onCheckedChange = onSetEditorMonospace
                )
                SettingSwitchRow(
                    title = "Перенос длинных строк",
                    checked = editorWordWrap,
                    onCheckedChange = onSetEditorWordWrap
                )
                SettingSwitchRow(
                    title = "Номера строк",
                    checked = editorLineNumbers,
                    onCheckedChange = onSetEditorLineNumbers
                )
                SettingSwitchRow(
                    title = "Панель быстрых символов",
                    checked = editorShowSymbolBar,
                    onCheckedChange = onSetEditorShowSymbolBar
                )

                HorizontalDivider()

                Text(
                    text = "Проводник и тема",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                SettingSwitchRow(
                    title = "Показывать скрытые файлы (.*)",
                    checked = showHidden,
                    onCheckedChange = { onToggleShowHidden() }
                )
                ThemeMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSetThemeMode(mode) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = themeMode == mode,
                            onClick = { onSetThemeMode(mode) }
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(mode.label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Готово") }
        }
    )
}

@Composable
private fun SettingSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
fun PasteDestinationDialog(
    clipboard: FileClipboard,
    initialDirectory: String,
    rootPath: String,
    showHidden: Boolean,
    isPasting: Boolean,
    storageVolumes: List<StorageVolumeInfo>,
    bookmarks: List<BookmarkItem>,
    onPasteTo: (String) -> Unit,
    onCreateFolder: (parentPath: String, name: String, onCreated: (String) -> Unit) -> Unit,
    onBrowseInExplorer: () -> Unit,
    onCancelClipboard: () -> Unit
) {
    val itemSummary = remember(clipboard) {
        val firstName = clipboard.sourcePaths.firstOrNull()?.let { File(it).name } ?: ""
        if (clipboard.sourcePaths.size == 1) "«$firstName»" else "${clipboard.sourcePaths.size} эл."
    }

    DirectoryTreePickerDialog(
        stateKey = clipboard,
        title = if (clipboard.operation == ClipboardOperation.COPY) "Куда скопировать" else "Куда переместить",
        subtitle = itemSummary,
        confirmLabel = "Вставить сюда",
        secondaryLabel = "В проводнике",
        cancelLabel = "Отмена",
        initialDirectory = initialDirectory,
        rootPath = rootPath,
        showHidden = showHidden,
        isBusy = isPasting,
        storageVolumes = storageVolumes,
        bookmarks = bookmarks,
        highlightSourcePaths = clipboard.sourcePaths.toSet(),
        extraValidator = { destFile ->
            val destCanonical = runCatching { destFile.canonicalPath }.getOrDefault(destFile.absolutePath)
            val selfConflict = clipboard.sourcePaths.any { srcPath ->
                val srcFile = File(srcPath)
                if (!srcFile.isDirectory) return@any false
                val srcCanonical = runCatching { srcFile.canonicalPath }.getOrDefault(srcFile.absolutePath)
                destCanonical == srcCanonical || destCanonical.startsWith("$srcCanonical${File.separator}")
            }
            val moveSameParent = clipboard.operation == ClipboardOperation.MOVE &&
                clipboard.sourcePaths.all { srcPath ->
                    val parentCanonical = runCatching { File(srcPath).parentFile?.canonicalPath }.getOrNull()
                    parentCanonical == destCanonical
                }
            when {
                selfConflict -> "Нельзя вставить папку внутрь самой себя"
                moveSameParent -> "Файлы уже в этой папке — выберите другую"
                else -> null
            }
        },
        onConfirmDirectory = onPasteTo,
        onSecondaryAction = onBrowseInExplorer,
        onCancel = onCancelClipboard,
        onCreateFolder = onCreateFolder
    )
}

@Composable
fun SaveIncomingShareDialog(
    itemCount: Int,
    hasSharedTextOnly: Boolean,
    initialDirectory: String,
    rootPath: String,
    showHidden: Boolean,
    isImporting: Boolean,
    storageVolumes: List<StorageVolumeInfo>,
    bookmarks: List<BookmarkItem>,
    onSaveTo: (String) -> Unit,
    onCreateFolder: (parentPath: String, name: String, onCreated: (String) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val subtitle = if (hasSharedTextOnly) {
        "Сохранить переданный текст как .txt файл"
    } else {
        "Файлов к сохранению: $itemCount"
    }

    DirectoryTreePickerDialog(
        stateKey = "$itemCount:$hasSharedTextOnly",
        title = "Сохранить в TextExplorer",
        subtitle = subtitle,
        confirmLabel = "Сохранить сюда",
        secondaryLabel = null,
        cancelLabel = "Отмена",
        initialDirectory = initialDirectory,
        rootPath = rootPath,
        showHidden = showHidden,
        isBusy = isImporting,
        storageVolumes = storageVolumes,
        bookmarks = bookmarks,
        highlightSourcePaths = emptySet(),
        extraValidator = { null },
        onConfirmDirectory = onSaveTo,
        onSecondaryAction = null,
        onCancel = onDismiss,
        onCreateFolder = onCreateFolder
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DirectoryTreePickerDialog(
    stateKey: Any,
    title: String,
    subtitle: String,
    confirmLabel: String,
    secondaryLabel: String?,
    cancelLabel: String,
    initialDirectory: String,
    rootPath: String,
    showHidden: Boolean,
    isBusy: Boolean,
    storageVolumes: List<StorageVolumeInfo>,
    bookmarks: List<BookmarkItem>,
    highlightSourcePaths: Set<String>,
    extraValidator: (File) -> String?,
    onConfirmDirectory: (String) -> Unit,
    onSecondaryAction: (() -> Unit)?,
    onCancel: () -> Unit,
    onCreateFolder: (parentPath: String, name: String, onCreated: (String) -> Unit) -> Unit
) {
    val startDir = remember(initialDirectory, rootPath) {
        val candidate = File(initialDirectory)
        if (initialDirectory != StorageHelper.STORAGE_ROOTS_VIRTUAL_PATH && candidate.exists() && candidate.isDirectory) {
            candidate.absolutePath
        } else {
            rootPath
        }
    }
    var pickerDir by remember(stateKey) { mutableStateOf(startDir) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var subdirs by remember { mutableStateOf<List<FileEntry>>(emptyList()) }
    var isLoadingDirs by remember { mutableStateOf(false) }
    var showCreateSubfolder by remember { mutableStateOf(false) }

    LaunchedEffect(pickerDir, showHidden, reloadKey) {
        isLoadingDirs = true
        subdirs = withContext(Dispatchers.IO) {
            FileRepository.listDirectory(
                directory = File(pickerDir),
                showHidden = showHidden,
                sortOption = SortOption.NAME_ASC,
                filter = FileFilter.DIRECTORIES,
                query = ""
            ).getOrDefault(emptyList())
        }
        isLoadingDirs = false
    }

    val quickShortcuts = remember(rootPath, storageVolumes, bookmarks) {
        val seen = linkedSetOf<String>()
        val items = mutableListOf<Pair<String, String>>()
        fun addIfDir(label: String, path: String) {
            val file = File(path)
            if (file.exists() && file.isDirectory && seen.add(file.absolutePath)) {
                items += label to file.absolutePath
            }
        }
        storageVolumes.forEach { vol -> addIfDir(vol.title, vol.path) }
        addIfDir("Память", rootPath)
        addIfDir("Download", File(rootPath, "Download").absolutePath)
        addIfDir("Documents", File(rootPath, "Documents").absolutePath)
        bookmarks.filter { it.isDirectory }.forEach { bm -> addIfDir(bm.name, bm.path) }
        items
    }

    val validationError = remember(pickerDir, stateKey) {
        val destFile = File(pickerDir)
        if (!destFile.exists() || !destFile.isDirectory) {
            "Папка недоступна"
        } else if (!destFile.canWrite()) {
            "Нет прав на запись в эту папку"
        } else {
            extraValidator(destFile)
        }
    }

    val displayPath = remember(pickerDir, rootPath) {
        if (pickerDir == rootPath) {
            "Память"
        } else if (pickerDir.startsWith("$rootPath/")) {
            "Память/" + pickerDir.removePrefix("$rootPath/")
        } else {
            pickerDir
        }
    }

    val canGoUp = remember(pickerDir) {
        File(pickerDir).parentFile?.canRead() == true
    }

    AlertDialog(
        onDismissRequest = onCancel,
        title = {
            Column {
                Text(
                    text = title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (quickShortcuts.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickShortcuts.forEach { (label, targetPath) ->
                            AssistChip(
                                onClick = { pickerDir = targetPath },
                                label = {
                                    Text(
                                        text = label,
                                        maxLines = 1,
                                        softWrap = false,
                                        color = if (pickerDir == targetPath) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = {
                            File(pickerDir).parentFile?.takeIf { it.canRead() }?.let {
                                pickerDir = it.absolutePath
                            }
                        },
                        enabled = canGoUp && !isBusy,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Default.ArrowUpward, contentDescription = "Вверх", modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = displayPath,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { showCreateSubfolder = true },
                        enabled = File(pickerDir).canWrite() && !isBusy,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Default.CreateNewFolder, contentDescription = "Новая папка", modifier = Modifier.size(18.dp))
                    }
                }

                HorizontalDivider()

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp, max = 250.dp)
                ) {
                    when {
                        isLoadingDirs -> {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .size(28.dp)
                                    .align(Alignment.Center)
                            )
                        }
                        subdirs.isEmpty() -> {
                            Text(
                                text = "Нет вложенных папок — можно выбрать текущую",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(12.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                        else -> {
                            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                                items(subdirs, key = { it.path }) { folder ->
                                    val isSourceDir = folder.path in highlightSourcePaths
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = !isBusy) {
                                                pickerDir = folder.path
                                            }
                                            .padding(horizontal = 6.dp, vertical = 9.dp)
                                            .alpha(if (isSourceDir) 0.55f else 1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Folder,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Text(
                                            text = folder.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (folder.itemCount != null) {
                                            Text(
                                                text = "${folder.itemCount}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                softWrap = false
                                            )
                                        }
                                        Icon(
                                            Icons.Default.ChevronRight,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    HorizontalDivider(
                                        thickness = 0.5.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                    )
                                }
                            }
                        }
                    }
                }

                if (validationError != null) {
                    Text(
                        text = validationError,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TextButton(
                        onClick = onCancel,
                        enabled = !isBusy
                    ) {
                        Text(cancelLabel, maxLines = 1, softWrap = false)
                    }
                    if (secondaryLabel != null && onSecondaryAction != null) {
                        OutlinedButton(
                            onClick = onSecondaryAction,
                            enabled = !isBusy
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(secondaryLabel, maxLines = 1, softWrap = false)
                        }
                    }
                    Button(
                        onClick = { onConfirmDirectory(pickerDir) },
                        enabled = validationError == null && !isBusy
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(confirmLabel, maxLines = 1, softWrap = false)
                    }
                }
            }
        },
        confirmButton = {}
    )

    if (showCreateSubfolder) {
        CreateEntryDialog(
            isFolder = true,
            onDismiss = { showCreateSubfolder = false },
            onConfirm = { folderName ->
                showCreateSubfolder = false
                onCreateFolder(pickerDir, folderName) { createdPath ->
                    pickerDir = createdPath
                    reloadKey++
                }
            }
        )
    }
}
