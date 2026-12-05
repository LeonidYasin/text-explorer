package com.textexplorer.app.ui.explorer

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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.textexplorer.app.data.files.StorageHelper
import com.textexplorer.app.data.model.ClipboardOperation
import com.textexplorer.app.data.model.FileEntry
import com.textexplorer.app.data.model.FileFilter
import com.textexplorer.app.data.model.FolderStats
import com.textexplorer.app.data.model.SortOption
import com.textexplorer.app.data.model.StorageVolumeInfo
import com.textexplorer.app.data.model.ThemeMode
import com.textexplorer.app.ui.ExplorerUiState
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExplorerScreen(
    state: ExplorerUiState,
    snackbarHostState: SnackbarHostState,
    onRequestStorageAccess: () -> Unit,
    onOpenDirectory: (String) -> Unit,
    onNavigateUp: () -> Boolean,
    onRefresh: () -> Unit,
    onToggleShowHidden: () -> Unit,
    onSetSortOption: (SortOption) -> Unit,
    onSetFilter: (FileFilter) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleRecursiveSearch: () -> Unit,
    onEntryClick: (FileEntry) -> Unit,
    onOpenAsTextForce: (FileEntry) -> Unit,
    onToggleSelection: (String) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onCreateFile: (String) -> Unit,
    onCreateFolder: (String) -> Unit,
    onCreateFolderInDirectory: (String, String, (String) -> Unit) -> Unit,
    onRenameEntry: (String, String) -> Unit,
    onDuplicateEntry: (String) -> Unit,
    onDeletePaths: (Collection<String>) -> Unit,
    onCopyToClipboard: (Collection<String>, ClipboardOperation) -> Unit,
    onPasteClipboard: () -> Unit,
    onPasteToDirectory: (String) -> Unit,
    onOpenPasteDestination: () -> Unit,
    onDismissPasteDestination: () -> Unit,
    onClearClipboard: () -> Unit,
    onToggleCurrentBookmark: () -> Unit,
    onRemoveBookmark: (String) -> Unit,
    onClearRecents: () -> Unit,
    onOpenRecentFile: (String) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetUiFontScale: (Float) -> Unit,
    onSetEditorFontSizeSp: (Float) -> Unit,
    onSetEditorMonospace: (Boolean) -> Unit,
    onSetEditorWordWrap: (Boolean) -> Unit,
    onSetEditorLineNumbers: (Boolean) -> Unit,
    onSetEditorShowSymbolBar: (Boolean) -> Unit,
    onOpenSystemDocumentPicker: () -> Unit,
    onOpenTerminalHere: (String) -> Unit,
    onOpenInTermux: (String) -> Unit,
    onRunScript: (String) -> Unit,
    onRunScriptInTermux: (String) -> Unit,
    onOpenWithSystem: (String, Boolean) -> Unit,
    onInstallApk: (String) -> Unit,
    onOpenArchive: (String) -> Unit,
    onExtractArchiveHere: (String) -> Unit,
    onCreateZip: (Collection<String>, String) -> Unit,
    onRequestFolderStats: (String) -> Unit,
    onCalculateFolderSizes: () -> Unit,
    onDismissOpenConfirm: () -> Unit,
    onConfirmPendingOpen: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    var showSearchBar by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showSortDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showBookmarksSheet by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var zipTargets by remember { mutableStateOf<Collection<String>?>(null) }
    var fabExpanded by remember { mutableStateOf(false) }

    var createDialogIsFolder by remember { mutableStateOf<Boolean?>(null) }
    var renameTarget by remember { mutableStateOf<FileEntry?>(null) }
    var detailsTarget by remember { mutableStateOf<FileEntry?>(null) }
    var deleteTargets by remember { mutableStateOf<List<FileEntry>?>(null) }

    val inSelectionMode = state.selectedPaths.isNotEmpty()

    BackHandler(enabled = inSelectionMode || showSearchBar || fabExpanded || state.canNavigateUp) {
        when {
            fabExpanded -> fabExpanded = false
            inSelectionMode -> onClearSelection()
            showSearchBar -> {
                showSearchBar = false
                if (state.searchQuery.isNotEmpty()) onSearchQueryChange("")
            }
            else -> onNavigateUp()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (inSelectionMode) {
                val selectedEntries = state.entries.filter { it.path in state.selectedPaths }
                val selectedFilesBytes = selectedEntries.filter { !it.isDirectory }.sumOf { it.sizeBytes }
                val selectedDirsCount = selectedEntries.count { it.isDirectory }
                val selectionSubtitle = buildString {
                    append(StorageHelper.formatSize(selectedFilesBytes))
                    if (selectedDirsCount > 0) {
                        append(" (+ $selectedDirsCount пап.)")
                    }
                }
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
                                text = selectionSubtitle,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    },
                    actions = {
                        val hasSelectedFiles = selectedEntries.any { !it.isDirectory }
                        var showSelectionMore by remember { mutableStateOf(false) }

                        if (hasSelectedFiles) {
                            IconButton(
                                onClick = {
                                    val filesToShare = selectedEntries
                                        .filter { !it.isDirectory }
                                        .map { File(it.path) }
                                    StorageHelper.shareFiles(context, filesToShare)
                                        .onFailure { onShowToast(it.message ?: "Не удалось отправить файлы") }
                                },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Поделиться / Отправить")
                            }
                        }
                        IconButton(
                            onClick = {
                                showSearchBar = false
                                onCopyToClipboard(state.selectedPaths, ClipboardOperation.COPY)
                            },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Копировать")
                        }
                        IconButton(
                            onClick = {
                                showSearchBar = false
                                onCopyToClipboard(state.selectedPaths, ClipboardOperation.MOVE)
                            },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.DriveFileMove, contentDescription = "Переместить")
                        }
                        IconButton(
                            onClick = {
                                deleteTargets = selectedEntries
                            },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Удалить",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { showSelectionMore = true },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(Icons.Default.MoreVert, contentDescription = "Ещё действия")
                            }
                            DropdownMenu(
                                expanded = showSelectionMore,
                                onDismissRequest = { showSelectionMore = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Выделить все") },
                                    leadingIcon = { Icon(Icons.Default.SelectAll, contentDescription = null) },
                                    onClick = {
                                        showSelectionMore = false
                                        onSelectAll()
                                    }
                                )
                                if (state.selectedPaths.size == 1) {
                                    val single = selectedEntries.firstOrNull()
                                    if (single != null) {
                                        DropdownMenuItem(
                                            text = { Text("Переименовать") },
                                            leadingIcon = { Icon(Icons.Default.DriveFileRenameOutline, contentDescription = null) },
                                            onClick = {
                                                showSelectionMore = false
                                                renameTarget = single
                                            }
                                        )
                                    }
                                }
                                DropdownMenuItem(
                                    text = { Text("Сжать в ZIP") },
                                    leadingIcon = { Icon(Icons.Default.FolderZip, contentDescription = null) },
                                    onClick = {
                                        showSelectionMore = false
                                        zipTargets = state.selectedPaths.toList()
                                    }
                                )
                            }
                        }
                    }
                )
            } else {
                val currentFolderName = remember(state.currentDirectory, state.rootPath, state.isStorageRootsView) {
                    when {
                        state.isStorageRootsView -> "Диски"
                        state.currentDirectory == state.rootPath -> "Память"
                        else -> File(state.currentDirectory).name.ifBlank { state.currentDirectory }
                    }
                }
                val subtitleText = if (state.isStorageRootsView) {
                    "Накопителей: ${state.storageVolumes.size}"
                } else {
                    "${state.entries.size} эл. • ${if (state.showHidden) "скр. вкл" else "скр. выкл"}"
                }
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = currentFolderName,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = subtitleText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    actions = {
                        if (!state.isStorageRootsView) {
                            IconButton(
                                onClick = onToggleShowHidden,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = if (state.showHidden) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = if (state.showHidden) "Скрыть скрытые файлы" else "Показать скрытые файлы",
                                    tint = if (state.showHidden) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    showSearchBar = !showSearchBar
                                    if (!showSearchBar && state.searchQuery.isNotEmpty()) {
                                        onSearchQueryChange("")
                                    }
                                },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Поиск",
                                    tint = if (showSearchBar) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { onOpenTerminalHere(state.currentDirectory) },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(Icons.Default.Terminal, contentDescription = "Терминал здесь")
                            }
                        } else {
                            IconButton(onClick = onRefresh) {
                                Icon(Icons.Default.Refresh, contentDescription = "Обновить")
                            }
                        }
                        Box {
                            IconButton(
                                onClick = { showOverflowMenu = true },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(Icons.Default.MoreVert, contentDescription = "Меню")
                            }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Закладки и недавние") },
                                    leadingIcon = { Icon(Icons.Default.Bookmarks, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showBookmarksSheet = true
                                    }
                                )
                                if (!state.isStorageRootsView) {
                                    DropdownMenuItem(
                                        text = { Text("Диски и память") },
                                        leadingIcon = { Icon(Icons.Default.Storage, contentDescription = null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            onOpenDirectory(StorageHelper.STORAGE_ROOTS_VIRTUAL_PATH)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Терминал в этой папке") },
                                        leadingIcon = { Icon(Icons.Default.Terminal, contentDescription = null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            onOpenTerminalHere(state.currentDirectory)
                                        }
                                    )
                                    if (state.isTermuxInstalled) {
                                        DropdownMenuItem(
                                            text = { Text("Открыть папку в Termux") },
                                            leadingIcon = { Icon(Icons.Default.OpenInNew, contentDescription = null) },
                                            onClick = {
                                                showOverflowMenu = false
                                                onOpenInTermux(state.currentDirectory)
                                            }
                                        )
                                    }
                                    HorizontalDivider()
                                    DropdownMenuItem(
                                        text = { Text("Сортировка (${state.sortOption.label})") },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            showSortDialog = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Подсчитать размеры папок") },
                                        onClick = {
                                            showOverflowMenu = false
                                            onCalculateFolderSizes()
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Обновить") },
                                    leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onRefresh()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Открыть через систему…") },
                                    leadingIcon = { Icon(Icons.Default.FolderOpen, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onOpenSystemDocumentPicker()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Настройки") },
                                    leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showSettingsDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Тема оформления") },
                                    leadingIcon = { Icon(Icons.Default.Palette, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showThemeDialog = true
                                    }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Справка (Help)") },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showHelpDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("О программе") },
                                    leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showAboutDialog = true
                                    }
                                )
                            }
                        }
                    }
                )
            }
        },
        floatingActionButton = {
            if (!inSelectionMode && !state.isStorageRootsView) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AnimatedVisibility(visible = fabExpanded) {
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    tonalElevation = 3.dp
                                ) {
                                    Text(
                                        text = "Новая папка",
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                                SmallFloatingActionButton(
                                    onClick = {
                                        fabExpanded = false
                                        createDialogIsFolder = true
                                    }
                                ) {
                                    Icon(Icons.Default.CreateNewFolder, contentDescription = "Новая папка")
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    tonalElevation = 3.dp
                                ) {
                                    Text(
                                        text = "Новый файл",
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                                SmallFloatingActionButton(
                                    onClick = {
                                        fabExpanded = false
                                        createDialogIsFolder = false
                                    }
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.NoteAdd, contentDescription = "Новый файл")
                                }
                            }
                        }
                    }
                    FloatingActionButton(onClick = { fabExpanded = !fabExpanded }) {
                        Icon(
                            imageVector = if (fabExpanded) Icons.Default.Close else Icons.Default.Add,
                            contentDescription = "Создать"
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (!state.hasStorageAccess) {
                PermissionBanner(onGrantClick = onRequestStorageAccess)
            }

            AnimatedVisibility(visible = showSearchBar && !state.isStorageRootsView) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("Поиск по имени файла или папки…") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(Icons.Default.Close, contentDescription = "Очистить")
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = state.isRecursiveSearch,
                            onClick = onToggleRecursiveSearch,
                            label = { Text("Искать в подпапках") }
                        )
                    }
                }
            }

            BreadcrumbBar(
                currentDirectory = state.currentDirectory,
                rootPath = state.rootPath,
                canNavigateUp = state.canNavigateUp,
                showSortAction = !state.isStorageRootsView,
                sortLabel = state.sortOption.label,
                onNavigateUp = { onNavigateUp() },
                onSelectDirectory = onOpenDirectory,
                onOpenSort = { showSortDialog = true },
                onOpenBookmarks = { showBookmarksSheet = true }
            )

            if (!state.isStorageRootsView) {
                FilterChipBar(
                    activeFilter = state.filter,
                    onSelectFilter = onSetFilter
                )

                state.currentVolumeStats?.let { (totalBytes, freeBytes) ->
                    if (totalBytes > 0L) {
                        val usedBytes = (totalBytes - freeBytes).coerceAtLeast(0L)
                        val pct = ((usedBytes * 100.0) / totalBytes).toInt().coerceIn(0, 100)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenDirectory(StorageHelper.STORAGE_ROOTS_VIRTUAL_PATH) }
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Свободно ${StorageHelper.formatSize(freeBytes)} из ${StorageHelper.formatSize(totalBytes)} • $pct%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Диски ›",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            state.clipboard?.let { clip ->
                if (!state.isStorageRootsView) {
                    val destName = remember(state.currentDirectory, state.rootPath) {
                        if (state.currentDirectory == state.rootPath) {
                            "Память"
                        } else {
                            File(state.currentDirectory).name.ifBlank { state.currentDirectory }
                        }
                    }
                    ClipboardBanner(
                        clipboard = clip,
                        destinationLabel = destName,
                        isPasting = state.isPasting,
                        onPickDestination = onOpenPasteDestination,
                        onPaste = onPasteClipboard,
                        onCancel = onClearClipboard
                    )
                }
            }

            HorizontalDivider()

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when {
                    state.isLoading -> {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    }
                    state.isStorageRootsView -> {
                        StorageVolumesList(
                            volumes = state.storageVolumes,
                            onSelectVolume = { vol -> onOpenDirectory(vol.path) }
                        )
                    }
                    state.errorMessage != null -> {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = state.errorMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                            Button(onClick = onRefresh) {
                                Text("Повторить")
                            }
                        }
                    }
                    state.entries.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (state.searchQuery.isNotBlank()) {
                                    "Ничего не найдено по запросу «${state.searchQuery}»"
                                } else {
                                    "Папка пуста"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!state.showHidden) {
                                TextButton(onClick = onToggleShowHidden) {
                                    Text("Показать скрытые файлы")
                                }
                            }
                        }
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 88.dp)
                        ) {
                            items(state.entries, key = { it.path }) { entry ->
                                val isSelected = entry.path in state.selectedPaths
                                FileEntryRow(
                                    entry = entry,
                                    isSelected = isSelected,
                                    inSelectionMode = inSelectionMode,
                                    isTermuxInstalled = state.isTermuxInstalled,
                                    folderStats = state.folderStatsCache[entry.path],
                                    isLoadingFolderStats = entry.path in state.loadingFolderStatsPaths,
                                    showParentSubpath = state.isRecursiveSearch && state.searchQuery.isNotBlank(),
                                    currentDir = state.currentDirectory,
                                    onClick = { onEntryClick(entry) },
                                    onLongClick = { onToggleSelection(entry.path) },
                                    onMenuOpened = {
                                        if (entry.isDirectory) onRequestFolderStats(entry.path)
                                    },
                                    onOpenAsText = { onOpenAsTextForce(entry) },
                                    onOpenWithSystem = { chooser -> onOpenWithSystem(entry.path, chooser) },
                                    onInstallApk = { onInstallApk(entry.path) },
                                    onOpenArchive = { onOpenArchive(entry.path) },
                                    onExtractArchiveHere = { onExtractArchiveHere(entry.path) },
                                    onCompressZip = { zipTargets = listOf(entry.path) },
                                    onRunScript = { onRunScript(entry.path) },
                                    onRunScriptInTermux = { onRunScriptInTermux(entry.path) },
                                    onOpenTerminalHere = { onOpenTerminalHere(entry.path) },
                                    onOpenInTermux = { onOpenInTermux(entry.path) },
                                    onRename = { renameTarget = entry },
                                    onDuplicate = { onDuplicateEntry(entry.path) },
                                    onCopy = {
                                        showSearchBar = false
                                        onCopyToClipboard(listOf(entry.path), ClipboardOperation.COPY)
                                    },
                                    onCut = {
                                        showSearchBar = false
                                        onCopyToClipboard(listOf(entry.path), ClipboardOperation.MOVE)
                                    },
                                    onShare = {
                                        StorageHelper.shareFile(context, File(entry.path))
                                            .onFailure { onShowToast("Не удалось поделиться файлом") }
                                    },
                                    onCopyPath = {
                                        StorageHelper.copyToClipboard(context, "Путь", entry.path)
                                        onShowToast("Путь скопирован")
                                    },
                                    onDetails = { detailsTarget = entry },
                                    onDelete = { deleteTargets = listOf(entry) }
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

    createDialogIsFolder?.let { isFolder ->
        CreateEntryDialog(
            isFolder = isFolder,
            onDismiss = { createDialogIsFolder = null },
            onConfirm = { name ->
                createDialogIsFolder = null
                if (isFolder) onCreateFolder(name) else onCreateFile(name)
            }
        )
    }

    renameTarget?.let { entry ->
        RenameEntryDialog(
            entry = entry,
            onDismiss = { renameTarget = null },
            onConfirm = { newName ->
                renameTarget = null
                onRenameEntry(entry.path, newName)
            }
        )
    }

    deleteTargets?.let { list ->
        DeleteConfirmDialog(
            entries = list,
            onDismiss = { deleteTargets = null },
            onConfirm = {
                val paths = list.map { it.path }
                deleteTargets = null
                onDeletePaths(paths)
            }
        )
    }

    detailsTarget?.let { entry ->
        LaunchedEffect(entry.path) {
            if (entry.isDirectory) {
                onRequestFolderStats(entry.path)
            }
        }
        EntryDetailsDialog(
            entry = entry,
            folderStats = state.folderStatsCache[entry.path],
            isLoadingFolderStats = entry.path in state.loadingFolderStatsPaths,
            onDismiss = { detailsTarget = null },
            onCopyPath = {
                StorageHelper.copyToClipboard(context, "Путь", entry.path)
                onShowToast("Путь скопирован")
            },
            onShare = if (!entry.isDirectory) {
                {
                    StorageHelper.shareFile(context, File(entry.path))
                        .onFailure { onShowToast("Не удалось поделиться") }
                }
            } else {
                null
            }
        )
    }

    state.pendingOpenConfirm?.let { pending ->
        PendingOpenConfirmDialog(
            pending = pending,
            onDismiss = onDismissOpenConfirm,
            onInstallApk = { onInstallApk(pending.entry.path) },
            onOpenArchive = { onOpenArchive(pending.entry.path) },
            onExtractArchiveHere = { onExtractArchiveHere(pending.entry.path) },
            onOpenWithSystem = { chooser -> onOpenWithSystem(pending.entry.path, chooser) },
            onShare = {
                onDismissOpenConfirm()
                StorageHelper.shareFile(context, File(pending.entry.path))
                    .onFailure { onShowToast("Не удалось отправить файл") }
            },
            onOpenAsText = onConfirmPendingOpen
        )
    }

    if (showBookmarksSheet) {
        BookmarksAndRecentsSheet(
            currentDirectory = state.currentDirectory,
            bookmarks = state.bookmarks,
            recentFiles = state.recentFiles,
            onDismiss = { showBookmarksSheet = false },
            onSelectDirectory = onOpenDirectory,
            onSelectRecentFile = onOpenRecentFile,
            onToggleCurrentBookmark = onToggleCurrentBookmark,
            onRemoveBookmark = onRemoveBookmark,
            onClearRecents = onClearRecents
        )
    }

    if (showSortDialog) {
        SortOptionDialog(
            current = state.sortOption,
            onDismiss = { showSortDialog = false },
            onSelect = {
                showSortDialog = false
                onSetSortOption(it)
            }
        )
    }

    if (showThemeDialog) {
        ThemeModeDialog(
            current = state.themeMode,
            onDismiss = { showThemeDialog = false },
            onSelect = {
                showThemeDialog = false
                onSetThemeMode(it)
            }
        )
    }

    zipTargets?.let { targets ->
        val firstBase = targets.firstOrNull()?.let { File(it).nameWithoutExtension } ?: "archive"
        val defaultZip = if (targets.size == 1 && firstBase.isNotBlank()) "$firstBase.zip" else "archive.zip"
        CreateZipDialog(
            defaultName = defaultZip,
            itemCount = targets.size,
            onDismiss = { zipTargets = null },
            onConfirm = { zipName ->
                val list = targets.toList()
                zipTargets = null
                onCreateZip(list, zipName)
            }
        )
    }

    if (showSettingsDialog) {
        SettingsDialog(
            uiFontScale = state.uiFontScale,
            editorFontSizeSp = state.editorFontSizeSp,
            editorMonospace = state.editorMonospace,
            editorWordWrap = state.editorWordWrap,
            editorLineNumbers = state.editorLineNumbers,
            editorShowSymbolBar = state.editorShowSymbolBar,
            showHidden = state.showHidden,
            themeMode = state.themeMode,
            onSetUiFontScale = onSetUiFontScale,
            onSetEditorFontSizeSp = onSetEditorFontSizeSp,
            onSetEditorMonospace = onSetEditorMonospace,
            onSetEditorWordWrap = onSetEditorWordWrap,
            onSetEditorLineNumbers = onSetEditorLineNumbers,
            onSetEditorShowSymbolBar = onSetEditorShowSymbolBar,
            onToggleShowHidden = onToggleShowHidden,
            onSetThemeMode = onSetThemeMode,
            onDismiss = { showSettingsDialog = false }
        )
    }

    if (showHelpDialog) {
        HelpDialog(onDismiss = { showHelpDialog = false })
    }

    if (showAboutDialog) {
        val versionName = remember(context) {
            runCatching {
                context.packageManager.getPackageInfo(context.packageName, 0).versionName
            }.getOrNull() ?: "1.6.0"
        }
        AboutDialog(
            versionName = versionName,
            onDismiss = { showAboutDialog = false }
        )
    }

    if (state.showPasteDestinationDialog && state.clipboard != null) {
        PasteDestinationDialog(
            clipboard = state.clipboard,
            initialDirectory = state.currentDirectory,
            rootPath = state.rootPath,
            showHidden = state.showHidden,
            isPasting = state.isPasting,
            storageVolumes = state.storageVolumes,
            bookmarks = state.bookmarks,
            onPasteTo = onPasteToDirectory,
            onCreateFolder = onCreateFolderInDirectory,
            onBrowseInExplorer = onDismissPasteDestination,
            onCancelClipboard = onClearClipboard
        )
    }
}

@Composable
private fun PermissionBanner(onGrantClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.LockOpen,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Нужен доступ ко всем файлам",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "Для просмотра и редактирования всех папок и скрытых файлов (.env, .gitignore, .config).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Button(onClick = onGrantClick) {
                Text("Выдать")
            }
        }
    }
}

@Composable
private fun BreadcrumbBar(
    currentDirectory: String,
    rootPath: String,
    canNavigateUp: Boolean,
    showSortAction: Boolean,
    sortLabel: String,
    onNavigateUp: () -> Unit,
    onSelectDirectory: (String) -> Unit,
    onOpenSort: () -> Unit,
    onOpenBookmarks: () -> Unit
) {
    val crumbs = remember(currentDirectory, rootPath) {
        StorageHelper.buildBreadcrumbs(currentDirectory, File(rootPath))
    }
    val scrollState = rememberScrollState()
    LaunchedEffect(currentDirectory) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onNavigateUp,
            enabled = canNavigateUp,
            modifier = Modifier.size(36.dp)
        ) {
            Icon(Icons.Default.ArrowUpward, contentDescription = "Вверх", modifier = Modifier.size(18.dp))
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(scrollState),
            verticalAlignment = Alignment.CenterVertically
        ) {
            crumbs.forEachIndexed { index, (label, targetPath) ->
                if (index > 0) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val isLast = index == crumbs.lastIndex
                TextButton(
                    onClick = { if (!isLast) onSelectDirectory(targetPath) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = label,
                        fontWeight = if (isLast) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isLast) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
        if (showSortAction) {
            IconButton(
                onClick = onOpenSort,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Sort,
                    contentDescription = "Сортировка ($sortLabel)",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        IconButton(
            onClick = onOpenBookmarks,
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                Icons.Default.Bookmarks,
                contentDescription = "Закладки и недавние",
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StorageVolumesList(
    volumes: List<StorageVolumeInfo>,
    onSelectVolume: (StorageVolumeInfo) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(volumes, key = { it.id }) { vol ->
            val ratio = if (vol.totalBytes > 0L) {
                (vol.usedBytes.toFloat() / vol.totalBytes.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            val pct = (ratio * 100).toInt()
            val icon = when {
                vol.isPrimary -> Icons.Default.PhoneAndroid
                vol.isRemovable -> Icons.Default.SdStorage
                else -> Icons.Default.Storage
            }

            ElevatedCard(
                onClick = { onSelectVolume(vol) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = vol.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = vol.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (vol.totalBytes > 0L) {
                        LinearProgressIndicator(
                            progress = { ratio },
                            color = if (pct >= 90) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Всего: ${StorageHelper.formatSize(vol.totalBytes)}",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = "Занято: ${StorageHelper.formatSize(vol.usedBytes)} ($pct%)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = "Свободно: ${StorageHelper.formatSize(vol.freeBytes)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterChipBar(
    activeFilter: FileFilter,
    onSelectFilter: (FileFilter) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FileFilter.entries.forEach { filter ->
            FilterChip(
                selected = activeFilter == filter,
                onClick = { onSelectFilter(filter) },
                label = { Text(filter.label, maxLines = 1, softWrap = false) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClipboardBanner(
    clipboard: com.textexplorer.app.data.model.FileClipboard,
    destinationLabel: String,
    isPasting: Boolean,
    onPickDestination: () -> Unit,
    onPaste: () -> Unit,
    onCancel: () -> Unit
) {
    val opLabel = if (clipboard.operation == ClipboardOperation.COPY) "Копировать" else "Переместить"
    val itemSummary = remember(clipboard.sourcePaths) {
        val firstName = clipboard.sourcePaths.firstOrNull()?.let { File(it).name }.orEmpty()
        if (clipboard.sourcePaths.size == 1 && firstName.isNotBlank()) {
            "«$firstName»"
        } else {
            "${clipboard.sourcePaths.size} эл."
        }
    }
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (clipboard.operation == ClipboardOperation.COPY) {
                        Icons.Default.ContentCopy
                    } else {
                        Icons.AutoMirrored.Filled.DriveFileMove
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$opLabel: $itemSummary",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "В папку «$destinationLabel» или выберите другую",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TextButton(
                    onClick = onCancel,
                    enabled = !isPasting
                ) {
                    Text("Отмена", maxLines = 1, softWrap = false)
                }
                OutlinedButton(
                    onClick = onPickDestination,
                    enabled = !isPasting
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Папка…", maxLines = 1, softWrap = false)
                }
                Button(
                    onClick = onPaste,
                    enabled = !isPasting
                ) {
                    if (isPasting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("Вставить", maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileEntryRow(
    entry: FileEntry,
    isSelected: Boolean,
    inSelectionMode: Boolean,
    isTermuxInstalled: Boolean,
    folderStats: FolderStats?,
    isLoadingFolderStats: Boolean,
    showParentSubpath: Boolean,
    currentDir: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMenuOpened: () -> Unit,
    onOpenAsText: () -> Unit,
    onOpenWithSystem: (Boolean) -> Unit,
    onInstallApk: () -> Unit,
    onOpenArchive: () -> Unit,
    onExtractArchiveHere: () -> Unit,
    onCompressZip: () -> Unit,
    onRunScript: () -> Unit,
    onRunScriptInTermux: () -> Unit,
    onOpenTerminalHere: () -> Unit,
    onOpenInTermux: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onCopy: () -> Unit,
    onCut: () -> Unit,
    onShare: () -> Unit,
    onCopyPath: () -> Unit,
    onDetails: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    val rowBackground = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.surface
    }

    val icon = when {
        entry.isDirectory -> Icons.Default.Folder
        entry.isApk -> Icons.Default.Android
        entry.isArchive -> Icons.Default.FolderZip
        entry.isScript -> Icons.Default.Terminal
        entry.extension in setOf("kt", "kts", "java", "py", "js", "ts", "json", "xml", "yaml", "yml", "sh", "html", "css", "c", "cpp", "rs", "go") -> Icons.Default.Code
        entry.isLikelyText -> Icons.Default.Description
        else -> Icons.AutoMirrored.Filled.InsertDriveFile
    }

    val iconTint = when {
        entry.isDirectory -> MaterialTheme.colorScheme.primary
        entry.isApk -> MaterialTheme.colorScheme.tertiary
        entry.isArchive -> MaterialTheme.colorScheme.secondary
        entry.isScript -> MaterialTheme.colorScheme.secondary
        entry.isLikelyText -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBackground)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconTint.copy(alpha = if (entry.isHidden) 0.08f else 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Выбрано",
                    tint = MaterialTheme.colorScheme.primary
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.alpha(if (entry.isHidden) 0.72f else 1f)
                )
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = entry.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (entry.isDirectory) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .alpha(if (entry.isHidden) 0.8f else 1f)
                )
                if (entry.isHidden) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "скрытый",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
                if (!entry.canWrite) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "RO",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            val meta = buildString {
                if (entry.isDirectory) {
                    append(entry.itemCount?.let { "$it элем." } ?: "Папка")
                    when {
                        folderStats != null -> {
                            append(" • ")
                            append(StorageHelper.formatSize(folderStats.totalSizeBytes))
                        }
                        isLoadingFolderStats -> append(" • подсчёт…")
                    }
                } else {
                    append(StorageHelper.formatSize(entry.sizeBytes))
                }
                append(" • ")
                append(StorageHelper.formatDateTime(entry.lastModifiedMs))
            }
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (showParentSubpath) {
                val rel = entry.path.removePrefix(currentDir).trimStart('/')
                if (rel != entry.name) {
                    Text(
                        text = rel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (!inSelectionMode) {
            Box {
                IconButton(onClick = {
                    menuExpanded = true
                    onMenuOpened()
                }) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = "Действия",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    val sizeSummary = when {
                        !entry.isDirectory -> "Размер: ${StorageHelper.formatSize(entry.sizeBytes)} (${entry.sizeBytes} Б)"
                        isLoadingFolderStats -> "Содержимое: подсчёт…"
                        folderStats != null -> "Содержимое: ${StorageHelper.formatSize(folderStats.totalSizeBytes)} • ${folderStats.fileCount} файл., ${folderStats.folderCount} пап."
                        else -> entry.itemCount?.let { "Элементов: $it" } ?: "Папка"
                    }
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = entry.name,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = sizeSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    HorizontalDivider()
                    if (entry.isDirectory) {
                        DropdownMenuItem(
                            text = { Text("Открыть терминал здесь") },
                            leadingIcon = { Icon(Icons.Default.Terminal, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onOpenTerminalHere()
                            }
                        )
                        if (isTermuxInstalled) {
                            DropdownMenuItem(
                                text = { Text("Открыть в Termux") },
                                leadingIcon = { Icon(Icons.Default.OpenInNew, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenInTermux()
                                }
                            )
                        }
                        HorizontalDivider()
                    } else {
                        if (entry.isApk) {
                            DropdownMenuItem(
                                text = { Text("Установить APK") },
                                leadingIcon = { Icon(Icons.Default.Android, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onInstallApk()
                                }
                            )
                        }
                        if (entry.isArchive) {
                            DropdownMenuItem(
                                text = { Text("Просмотреть архив") },
                                leadingIcon = { Icon(Icons.Default.FolderZip, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenArchive()
                                }
                            )
                            if (!entry.isApk) {
                                DropdownMenuItem(
                                    text = { Text("Распаковать целиком") },
                                    leadingIcon = { Icon(Icons.Default.Unarchive, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        onExtractArchiveHere()
                                    }
                                )
                            }
                        }
                        if (entry.isScript) {
                            DropdownMenuItem(
                                text = { Text("Выполнить скрипт") },
                                leadingIcon = { Icon(Icons.Default.PlayArrow, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onRunScript()
                                }
                            )
                            if (isTermuxInstalled) {
                                DropdownMenuItem(
                                    text = { Text("Выполнить в Termux") },
                                    leadingIcon = { Icon(Icons.Default.OpenInNew, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        onRunScriptInTermux()
                                    }
                                )
                            }
                        }
                        DropdownMenuItem(
                            text = { Text("Поделиться / Отправить") },
                            leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onShare()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Открыть в приложении") },
                            leadingIcon = { Icon(Icons.Default.OpenInNew, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onOpenWithSystem(false)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Открыть с помощью…") },
                            onClick = {
                                menuExpanded = false
                                onOpenWithSystem(true)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Открыть как текст") },
                            onClick = {
                                menuExpanded = false
                                onOpenAsText()
                            }
                        )
                        HorizontalDivider()
                    }
                    DropdownMenuItem(
                        text = { Text("Сжать в ZIP") },
                        leadingIcon = { Icon(Icons.Default.FolderZip, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onCompressZip()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Переименовать") },
                        onClick = {
                            menuExpanded = false
                            onRename()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Дублировать") },
                        onClick = {
                            menuExpanded = false
                            onDuplicate()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Копировать") },
                        leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onCopy()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Переместить") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.DriveFileMove, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onCut()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Копировать путь") },
                        onClick = {
                            menuExpanded = false
                            onCopyPath()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Свойства") },
                        onClick = {
                            menuExpanded = false
                            onDetails()
                        }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Удалить", color = MaterialTheme.colorScheme.error) },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SortOptionDialog(
    current: SortOption,
    onDismiss: () -> Unit,
    onSelect: (SortOption) -> Unit
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Сортировка") },
        text = {
            Column {
                SortOption.entries.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = { onSelect(option) })
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = option == current, onClick = { onSelect(option) })
                        Spacer(Modifier.width(8.dp))
                        Text(option.label)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Закрыть") }
        }
    )
}

@Composable
private fun ThemeModeDialog(
    current: ThemeMode,
    onDismiss: () -> Unit,
    onSelect: (ThemeMode) -> Unit
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Тема оформления") },
        text = {
            Column {
                ThemeMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = { onSelect(mode) })
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = mode == current, onClick = { onSelect(mode) })
                        Spacer(Modifier.width(8.dp))
                        Text(mode.label)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Закрыть") }
        }
    )
}
