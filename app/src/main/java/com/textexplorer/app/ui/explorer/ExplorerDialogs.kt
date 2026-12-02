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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BookmarkRemove
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Unarchive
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
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.textexplorer.app.data.files.FileRepository
import com.textexplorer.app.data.files.StorageHelper
import com.textexplorer.app.data.model.BookmarkItem
import com.textexplorer.app.data.model.FileEntry
import com.textexplorer.app.data.model.FolderStats
import com.textexplorer.app.data.model.RecentFileItem
import com.textexplorer.app.data.model.ThemeMode
import com.textexplorer.app.ui.PendingOpenConfirm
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
                    title = "1. Скрытые файлы и навигация",
                    body = "• Файлы и папки, начинающиеся с точки (.env, .gitignore, .config, .nomedia), показываются по умолчанию.\n" +
                        "• Кнопка «глаз» в верхней панели включает/выключает показ скрытых объектов.\n" +
                        "• Долгое нажатие на элемент включает мультивыделение (в шапке показывается суммарный размер)."
                )
                HelpSection(
                    title = "2. Диски, место и размер папок",
                    body = "• Нажмите «↑» из «Памяти» (или «Диски» в пути), чтобы увидеть все накопители, общий объём, занятое и свободное место.\n" +
                        "• При выборе сортировки «Размер (убыв./возр.)» или пункта «Подсчитать размеры папок» папки автоматически сортируются по размеру их содержимого.\n" +
                        "• Также размер содержимого папки вычисляется при открытии её меню «⋮» или окна «Свойства»."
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
