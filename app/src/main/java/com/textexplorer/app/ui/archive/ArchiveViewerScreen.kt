package com.textexplorer.app.ui.archive

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.textexplorer.app.data.archive.ArchiveFolderItem
import com.textexplorer.app.data.archive.ArchiveManager
import com.textexplorer.app.data.files.StorageHelper
import com.textexplorer.app.ui.ArchiveViewerUiState
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchiveViewerScreen(
    state: ArchiveViewerUiState,
    currentExplorerDir: String,
    snackbarHostState: SnackbarHostState,
    onClose: () -> Unit,
    onNavigateFolder: (String) -> Unit,
    onNavigateUp: () -> Boolean,
    onSearchQueryChange: (String) -> Unit,
    onToggleSelection: (String) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onPreviewEntry: (ArchiveFolderItem) -> Unit,
    onDismissPreview: () -> Unit,
    onExtractAll: (destinationDir: String) -> Unit,
    onExtractSelection: (paths: Set<String>, destinationDir: String, stripPrefix: String) -> Unit
) {
    var showSearchBar by remember { mutableStateOf(false) }
    var pendingExtractPaths by remember { mutableStateOf<Set<String>?>(null) }
    var showExtractDialog by remember { mutableStateOf(false) }

    val inSelectionMode = state.selectedPaths.isNotEmpty()

    BackHandler {
        when {
            inSelectionMode -> onClearSelection()
            showSearchBar -> {
                showSearchBar = false
                if (state.searchQuery.isNotEmpty()) onSearchQueryChange("")
            }
            state.currentFolder.isNotEmpty() -> onNavigateUp()
            else -> onClose()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (inSelectionMode) {
                val selectedBytes = state.visibleItems
                    .filter { it.path in state.selectedPaths }
                    .sumOf { it.sizeBytes.coerceAtLeast(0L) }
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ),
                    navigationIcon = {
                        IconButton(onClick = onClearSelection) {
                            Icon(Icons.Default.Close, contentDescription = "Снять выделение")
                        }
                    },
                    title = {
                        Column {
                            Text("Выбрано: ${state.selectedPaths.size}")
                            Text(
                                text = "Размер: ${StorageHelper.formatSize(selectedBytes)}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = onSelectAll) {
                            Icon(Icons.Default.SelectAll, contentDescription = "Выделить все")
                        }
                        TextButton(
                            onClick = {
                                pendingExtractPaths = state.selectedPaths
                                showExtractDialog = true
                            },
                            enabled = !state.isExtracting
                        ) {
                            Icon(Icons.Default.Unarchive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Извлечь")
                        }
                    }
                )
            } else {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = onClose) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = state.archiveName,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${state.formatLabel} • ${state.totalFileCount} файл. • ${StorageHelper.formatSize(state.totalUncompressedBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            showSearchBar = !showSearchBar
                            if (!showSearchBar && state.searchQuery.isNotEmpty()) {
                                onSearchQueryChange("")
                            }
                        }) {
                            Icon(Icons.Default.Search, contentDescription = "Поиск в архиве")
                        }
                        TextButton(
                            onClick = {
                                pendingExtractPaths = null
                                showExtractDialog = true
                            },
                            enabled = !state.isLoading && !state.isExtracting
                        ) {
                            Icon(Icons.Default.Unarchive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Всё")
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (state.isExtracting) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                state.progressText?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }

            AnimatedVisibility(visible = showSearchBar) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Поиск внутри архива…") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Очистить")
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            ArchiveBreadcrumbBar(
                currentFolder = state.currentFolder,
                onNavigateUp = { onNavigateUp() },
                onNavigateFolder = onNavigateFolder
            )

            HorizontalDivider()

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when {
                    state.isLoading -> {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    }
                    state.errorMessage != null -> {
                        Text(
                            text = state.errorMessage,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(24.dp)
                        )
                    }
                    state.visibleItems.isEmpty() -> {
                        Text(
                            text = if (state.searchQuery.isNotBlank()) "Ничего не найдено в архиве" else "Папка в архиве пуста",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(24.dp)
                        )
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            items(state.visibleItems, key = { it.path }) { item ->
                                ArchiveItemRow(
                                    item = item,
                                    isSelected = item.path in state.selectedPaths,
                                    inSelectionMode = inSelectionMode,
                                    onClick = {
                                        if (inSelectionMode) {
                                            onToggleSelection(item.path)
                                        } else if (item.isDirectory) {
                                            onNavigateFolder(item.path)
                                        } else {
                                            onPreviewEntry(item)
                                        }
                                    },
                                    onLongClick = { onToggleSelection(item.path) },
                                    onExtractSingle = {
                                        pendingExtractPaths = setOf(item.path)
                                        showExtractDialog = true
                                    },
                                    onPreview = { onPreviewEntry(item) }
                                )
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExtractDialog) {
        val archiveFile = File(state.archivePath)
        val archiveParent = archiveFile.parentFile?.absolutePath ?: currentExplorerDir
        val suggestedSubdir = File(
            archiveParent,
            ArchiveManager.stripArchiveExtension(state.archiveName)
        ).absolutePath

        ExtractDestinationDialog(
            isFullArchive = pendingExtractPaths == null,
            selectedCount = pendingExtractPaths?.size ?: 0,
            suggestedSubdir = suggestedSubdir,
            archiveParentDir = archiveParent,
            currentExplorerDir = currentExplorerDir,
            onDismiss = { showExtractDialog = false },
            onConfirm = { destPath ->
                showExtractDialog = false
                val paths = pendingExtractPaths
                if (paths == null) {
                    onExtractAll(destPath)
                } else {
                    onExtractSelection(paths, destPath, state.currentFolder)
                }
            }
        )
    }

    state.preview?.let { preview ->
        AlertDialog(
            onDismissRequest = onDismissPreview,
            title = {
                Text(
                    text = preview.fileName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = preview.entryPath,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (preview.isBinary) {
                        Text(
                            text = "Файл выглядит бинарным (${StorageHelper.formatSize(preview.byteSize)}). Вы можете распаковать его на диск и открыть системным приложением.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 120.dp, max = 360.dp)
                        ) {
                            SelectionContainer {
                                Text(
                                    text = preview.textContent,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    modifier = Modifier
                                        .verticalScroll(rememberScrollState())
                                        .padding(10.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val path = preview.entryPath
                    onDismissPreview()
                    pendingExtractPaths = setOf(path)
                    showExtractDialog = true
                }) {
                    Text("Распаковать")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissPreview) { Text("Закрыть") }
            }
        )
    }
}

@Composable
private fun ArchiveBreadcrumbBar(
    currentFolder: String,
    onNavigateUp: () -> Unit,
    onNavigateFolder: (String) -> Unit
) {
    val segments = remember(currentFolder) {
        if (currentFolder.isBlank()) emptyList() else currentFolder.split('/').filter { it.isNotEmpty() }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onNavigateUp,
            enabled = segments.isNotEmpty(),
            modifier = Modifier.size(36.dp)
        ) {
            Icon(Icons.Default.ArrowUpward, contentDescription = "Вверх", modifier = Modifier.size(18.dp))
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = { if (segments.isNotEmpty()) onNavigateFolder("") },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Icon(Icons.Default.FolderZip, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Архив",
                    fontWeight = if (segments.isEmpty()) FontWeight.SemiBold else FontWeight.Normal
                )
            }
            var acc = ""
            segments.forEachIndexed { idx, seg ->
                acc = if (acc.isEmpty()) seg else "$acc/$seg"
                val targetPath = acc
                val isLast = idx == segments.lastIndex
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(
                    onClick = { if (!isLast) onNavigateFolder(targetPath) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = seg,
                        fontWeight = if (isLast) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ArchiveItemRow(
    item: ArchiveFolderItem,
    isSelected: Boolean,
    inSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onExtractSingle: () -> Unit,
    onPreview: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    val rowBackground = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.surface
    }

    val icon = when {
        item.isDirectory -> Icons.Default.Folder
        com.textexplorer.app.data.files.FileTypeDetector.isKnownTextName(item.name) -> Icons.Default.Description
        else -> Icons.AutoMirrored.Filled.InsertDriveFile
    }
    val tint = if (item.isDirectory) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBackground)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Icon(Icons.Default.CheckCircle, contentDescription = "Выбрано", tint = MaterialTheme.colorScheme.primary)
            } else {
                Icon(icon, contentDescription = null, tint = tint)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (item.isDirectory) FontWeight.Medium else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val meta = buildString {
                if (item.isDirectory) {
                    append("${item.itemCount} файл. • ${StorageHelper.formatSize(item.sizeBytes)}")
                } else {
                    append(if (item.sizeBytes >= 0) StorageHelper.formatSize(item.sizeBytes) else "размер неизвестен")
                    if (item.compressedSizeBytes >= 0) {
                        append(" (сжато: ${StorageHelper.formatSize(item.compressedSizeBytes)})")
                    }
                }
                if (item.lastModifiedMs > 0) {
                    append(" • ")
                    append(StorageHelper.formatDateTime(item.lastModifiedMs))
                }
            }
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!inSelectionMode) {
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Действия")
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    if (!item.isDirectory) {
                        DropdownMenuItem(
                            text = { Text("Просмотреть содержимое") },
                            onClick = {
                                menuExpanded = false
                                onPreview()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(if (item.isDirectory) "Распаковать папку" else "Распаковать файл") },
                        leadingIcon = { Icon(Icons.Default.Unarchive, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onExtractSingle()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ExtractDestinationDialog(
    isFullArchive: Boolean,
    selectedCount: Int,
    suggestedSubdir: String,
    archiveParentDir: String,
    currentExplorerDir: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val options = remember(suggestedSubdir, archiveParentDir, currentExplorerDir, isFullArchive) {
        buildList {
            if (isFullArchive) {
                add("В отдельную папку (${File(suggestedSubdir).name})" to suggestedSubdir)
                add("В папку рядом с архивом" to archiveParentDir)
                if (currentExplorerDir != archiveParentDir) {
                    add("В текущую папку проводника" to currentExplorerDir)
                }
            } else {
                add("В текущую папку проводника (${File(currentExplorerDir).name})" to currentExplorerDir)
                if (archiveParentDir != currentExplorerDir) {
                    add("В папку рядом с архивом" to archiveParentDir)
                }
                add("В папку «${File(suggestedSubdir).name}»" to suggestedSubdir)
            }
        }
    }

    var selectedIdx by remember { mutableIntStateOf(0) }
    var customPath by remember(options) { mutableStateOf(options.first().second) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (isFullArchive) "Распаковать архив целиком" else "Распаковать выбранное ($selectedCount)"
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                options.forEachIndexed { idx, (label, path) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedIdx = idx
                                customPath = path
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedIdx == idx,
                            onClick = {
                                selectedIdx = idx
                                customPath = path
                            }
                        )
                        Spacer(Modifier.width(6.dp))
                        Column {
                            Text(label, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                path,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = customPath,
                    onValueChange = {
                        selectedIdx = -1
                        customPath = it
                    },
                    label = { Text("Папка назначения") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(customPath.trim()) },
                enabled = customPath.trim().isNotEmpty()
            ) {
                Text("Распаковать")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}
