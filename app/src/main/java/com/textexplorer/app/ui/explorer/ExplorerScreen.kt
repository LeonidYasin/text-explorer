package com.textexplorer.app.ui.explorer

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Movie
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
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material.icons.filled.ViewList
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
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.textexplorer.app.data.files.StorageHelper
import com.textexplorer.app.data.files.ThumbnailCache
import com.textexplorer.app.data.model.BookmarkItem
import com.textexplorer.app.data.model.ClipboardOperation
import com.textexplorer.app.data.model.ConflictResolution
import com.textexplorer.app.data.model.ExplorerViewMode
import com.textexplorer.app.data.model.FileEntry
import com.textexplorer.app.data.model.FileFilter
import com.textexplorer.app.data.model.FolderStats
import com.textexplorer.app.data.model.SortOption
import com.textexplorer.app.data.model.StorageVolumeInfo
import com.textexplorer.app.data.model.ThemeMode
import com.textexplorer.app.ui.ExplorerTabState
import com.textexplorer.app.ui.ExplorerUiState
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExplorerScreen(
    state: ExplorerUiState,
    snackbarHostState: SnackbarHostState,
    onRequestStorageAccess: () -> Unit,
    onOpenDirectory: (path: String, tabId: String) -> Unit,
    onNavigateUp: (tabId: String) -> Boolean,
    onRefresh: (tabId: String) -> Unit,
    onToggleShowHidden: () -> Unit,
    onSetSortOption: (SortOption, tabId: String) -> Unit,
    onSetFilter: (FileFilter, tabId: String) -> Unit,
    onToggleViewMode: (tabId: String) -> Unit,
    onSetSearchVisible: (Boolean, tabId: String) -> Unit,
    onSearchQueryChange: (String, tabId: String) -> Unit,
    onToggleRecursiveSearch: (tabId: String) -> Unit,
    onOpenNewTab: (initialPath: String?) -> Unit,
    onSelectTab: (tabId: String) -> Unit,
    onFocusPaneTab: (tabId: String) -> Unit,
    onCloseTab: (tabId: String) -> Unit,
    onToggleSplitView: () -> Unit,
    onEntryClick: (FileEntry, tabId: String) -> Unit,
    onOpenAsTextForce: (FileEntry) -> Unit,
    onOpenImageViewer: (String, List<FileEntry>) -> Unit,
    onToggleSelection: (String, tabId: String) -> Unit,
    onSelectAll: (tabId: String) -> Unit,
    onClearSelection: (tabId: String) -> Unit,
    onConfirmPickedSelection: () -> Unit,
    onCancelPicker: () -> Unit,
    onSaveIncomingShareTo: (String) -> Unit,
    onDismissIncomingShare: () -> Unit,
    onCreateFile: (String) -> Unit,
    onCreateFolder: (String) -> Unit,
    onCreateFolderInDirectory: (String, String, (String) -> Unit) -> Unit,
    onRenameEntry: (String, String) -> Unit,
    onDuplicateEntry: (String) -> Unit,
    onMoveToTrash: (Collection<String>) -> Unit,
    onDeletePermanently: (Collection<String>) -> Unit,
    onOpenTrash: () -> Unit,
    onCopyToClipboard: (Collection<String>, ClipboardOperation, tabId: String) -> Unit,
    onPasteClipboard: () -> Unit,
    onPasteToDirectory: (String) -> Unit,
    onOpenPasteDestination: () -> Unit,
    onDismissPasteDestination: () -> Unit,
    onResolvePasteConflict: (ConflictResolution, Boolean) -> Unit,
    onCancelPasteConflict: () -> Unit,
    onClearClipboard: () -> Unit,
    onToggleCurrentBookmark: (tabId: String) -> Unit,
    onToggleBookmark: (path: String, isDirectory: Boolean) -> Unit,
    onRenameBookmark: (path: String, newName: String) -> Unit,
    onRemoveBookmark: (String) -> Unit,
    onClearRecents: () -> Unit,
    onOpenBookmarkOrPath: (String, tabId: String) -> Unit,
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
    onCalculateFolderSizes: (tabId: String) -> Unit,
    onDismissOpenConfirm: () -> Unit,
    onConfirmPendingOpen: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscapeOrWide = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
        configuration.screenWidthDp >= 600

    val activeTab = state.activeTab
    var showOverflowMenu by remember { mutableStateOf(false) }
    var sortDialogTabId by remember { mutableStateOf<String?>(null) }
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

    val inSelectionMode = activeTab.selectedPaths.isNotEmpty()
    val pickerMode = state.pickerConfig

    BackHandler(enabled = inSelectionMode || activeTab.isSearchVisible || fabExpanded || activeTab.canNavigateUp) {
        when {
            fabExpanded -> fabExpanded = false
            inSelectionMode -> onClearSelection(activeTab.id)
            activeTab.isSearchVisible -> onSetSearchVisible(false, activeTab.id)
            else -> onNavigateUp(activeTab.id)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (inSelectionMode) {
                val selectedEntries = activeTab.entries.filter { it.path in activeTab.selectedPaths }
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
                        IconButton(onClick = { onClearSelection(activeTab.id) }) {
                            Icon(Icons.Default.Close, contentDescription = "Снять выделение")
                        }
                    },
                    title = {
                        Column {
                            Text("Выбрано: ${activeTab.selectedPaths.size}")
                            Text(
                                text = selectionSubtitle,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    },
                    actions = {
                        val hasSelectedFiles = selectedEntries.any { !it.isDirectory }
                        if (pickerMode != null) {
                            if (hasSelectedFiles) {
                                TextButton(onClick = onConfirmPickedSelection) {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Выбрать", maxLines = 1, softWrap = false)
                                }
                            }
                        } else {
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
                                    onCopyToClipboard(activeTab.selectedPaths, ClipboardOperation.COPY, activeTab.id)
                                },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Копировать")
                            }
                            IconButton(
                                onClick = {
                                    onCopyToClipboard(activeTab.selectedPaths, ClipboardOperation.MOVE, activeTab.id)
                                },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.DriveFileMove, contentDescription = "Переместить")
                            }
                            IconButton(
                                onClick = { deleteTargets = selectedEntries },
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
                                            onSelectAll(activeTab.id)
                                        }
                                    )
                                    if (activeTab.selectedPaths.size == 1) {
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
                                            zipTargets = activeTab.selectedPaths.toList()
                                        }
                                    )
                                }
                            }
                        }
                    }
                )
            } else {
                val currentFolderName = remember(activeTab.currentDirectory, state.rootPath, activeTab.isStorageRootsView) {
                    activeTab.displayTitle(state.rootPath)
                }
                val subtitleText = if (pickerMode != null) {
                    if (pickerMode.allowMultiple) "Выбор файлов (долгое нажатие — несколько)" else "Нажмите файл для выбора"
                } else if (activeTab.isStorageRootsView) {
                    "Накопителей: ${state.storageVolumes.size}"
                } else {
                    "${activeTab.entries.size} эл. • ${if (state.showHidden) "скр. вкл" else "скр. выкл"}"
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
                                color = if (pickerMode != null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    actions = {
                        if (!activeTab.isStorageRootsView) {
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
                                onClick = { onSetSearchVisible(!activeTab.isSearchVisible, activeTab.id) },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Поиск",
                                    tint = if (activeTab.isSearchVisible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (pickerMode == null) {
                                IconButton(
                                    onClick = { onOpenTerminalHere(activeTab.currentDirectory) },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(Icons.Default.Terminal, contentDescription = "Терминал здесь")
                                }
                            }
                        } else {
                            IconButton(onClick = { onRefresh(activeTab.id) }) {
                                Icon(Icons.Default.Refresh, contentDescription = "Обновить")
                            }
                        }
                        if (pickerMode != null) {
                            TextButton(onClick = onCancelPicker) {
                                Text("Отмена", maxLines = 1, softWrap = false)
                            }
                        } else {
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
                                        text = { Text(if (state.isSplitView) "Закрыть 2-е окно" else "Режим 2 окон (Split)") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (isLandscapeOrWide) Icons.Default.ViewColumn else Icons.Default.ViewAgenda,
                                                contentDescription = null
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            onToggleSplitView()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Новая вкладка") },
                                        leadingIcon = { Icon(Icons.Default.Tab, contentDescription = null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            onOpenNewTab(null)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Закладки и недавние") },
                                        leadingIcon = { Icon(Icons.Default.Bookmarks, contentDescription = null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            showBookmarksSheet = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            val label = if (state.trashCount > 0) {
                                                "Корзина (${state.trashCount})"
                                            } else {
                                                "Корзина"
                                            }
                                            Text(label)
                                        },
                                        leadingIcon = { Icon(Icons.Default.DeleteSweep, contentDescription = null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            onOpenTrash()
                                        }
                                    )
                                    if (!activeTab.isStorageRootsView) {
                                        DropdownMenuItem(
                                            text = { Text("Диски и память") },
                                            leadingIcon = { Icon(Icons.Default.Storage, contentDescription = null) },
                                            onClick = {
                                                showOverflowMenu = false
                                                onOpenDirectory(StorageHelper.STORAGE_ROOTS_VIRTUAL_PATH, activeTab.id)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Терминал в этой папке") },
                                            leadingIcon = { Icon(Icons.Default.Terminal, contentDescription = null) },
                                            onClick = {
                                                showOverflowMenu = false
                                                onOpenTerminalHere(activeTab.currentDirectory)
                                            }
                                        )
                                        if (state.isTermuxInstalled) {
                                            DropdownMenuItem(
                                                text = { Text("Открыть папку в Termux") },
                                                leadingIcon = { Icon(Icons.Default.OpenInNew, contentDescription = null) },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    onOpenInTermux(activeTab.currentDirectory)
                                                }
                                            )
                                        }
                                        HorizontalDivider()
                                        DropdownMenuItem(
                                            text = { Text("Сортировка (${activeTab.sortOption.label})") },
                                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = null) },
                                            onClick = {
                                                showOverflowMenu = false
                                                sortDialogTabId = activeTab.id
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    if (activeTab.viewMode == ExplorerViewMode.LIST) {
                                                        "Вид: Сетка"
                                                    } else {
                                                        "Вид: Список"
                                                    }
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    if (activeTab.viewMode == ExplorerViewMode.LIST) Icons.Default.GridView else Icons.Default.ViewList,
                                                    contentDescription = null
                                                )
                                            },
                                            onClick = {
                                                showOverflowMenu = false
                                                onToggleViewMode(activeTab.id)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Подсчитать размеры папок") },
                                            onClick = {
                                                showOverflowMenu = false
                                                onCalculateFolderSizes(activeTab.id)
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("Обновить") },
                                        leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            onRefresh(activeTab.id)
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
                    }
                )
            }
        },
        floatingActionButton = {
            if (!inSelectionMode && !activeTab.isStorageRootsView && pickerMode == null) {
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

            BrowserTabBar(
                tabs = state.tabs,
                activeTabId = state.activeTabId,
                primaryTabId = state.primaryTabId,
                secondaryTabId = state.secondaryTabId,
                isSplitView = state.isSplitView,
                isLandscapeOrWide = isLandscapeOrWide,
                rootPath = state.rootPath,
                onSelectTab = onSelectTab,
                onCloseTab = onCloseTab,
                onNewTab = { onOpenNewTab(null) },
                onToggleSplit = onToggleSplitView
            )

            HorizontalDivider()

            state.clipboard?.let { clip ->
                if (!activeTab.isStorageRootsView) {
                    val destName = remember(activeTab.currentDirectory, state.rootPath) {
                        activeTab.displayTitle(state.rootPath)
                    }
                    ClipboardBanner(
                        clipboard = clip,
                        destinationLabel = destName,
                        isPasting = state.isPasting,
                        onPickDestination = onOpenPasteDestination,
                        onPaste = onPasteClipboard,
                        onCancel = onClearClipboard
                    )
                    HorizontalDivider()
                }
            }

            val renderPane: @Composable (ExplorerTabState, Modifier, Int?) -> Unit = { tab, paneMod, paneNumber ->
                val isFocusedPane = !state.isSplitView || tab.id == state.activeTabId
                val paneBorderColor = if (state.isSplitView && isFocusedPane) {
                    MaterialTheme.colorScheme.primary
                } else {
                    Color.Transparent
                }
                Column(
                    modifier = paneMod
                        .then(
                            if (state.isSplitView) {
                                Modifier.border(
                                    width = if (isFocusedPane) 1.5.dp else 0.dp,
                                    color = paneBorderColor
                                )
                            } else {
                                Modifier
                            }
                        )
                        .clickable(
                            enabled = state.isSplitView && !isFocusedPane,
                            onClick = { onFocusPaneTab(tab.id) }
                        )
                ) {
                    if (state.isSplitView && paneNumber != null) {
                        Surface(
                            color = if (isFocusedPane) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onFocusPaneTab(tab.id) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Окно $paneNumber: ${tab.displayTitle(state.rootPath)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isFocusedPane) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isFocusedPane) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${tab.entries.size} эл.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    ExplorerPaneContent(
                        tab = tab,
                        state = state,
                        inSelectionMode = tab.selectedPaths.isNotEmpty(),
                        isPickerMode = pickerMode != null,
                        onOpenDirectory = { path ->
                            onFocusPaneTab(tab.id)
                            onOpenDirectory(path, tab.id)
                        },
                        onNavigateUp = {
                            onFocusPaneTab(tab.id)
                            onNavigateUp(tab.id)
                        },
                        onRefresh = {
                            onFocusPaneTab(tab.id)
                            onRefresh(tab.id)
                        },
                        onSetFilter = { filter ->
                            onFocusPaneTab(tab.id)
                            onSetFilter(filter, tab.id)
                        },
                        onSearchQueryChange = { q ->
                            onFocusPaneTab(tab.id)
                            onSearchQueryChange(q, tab.id)
                        },
                        onToggleRecursiveSearch = {
                            onFocusPaneTab(tab.id)
                            onToggleRecursiveSearch(tab.id)
                        },
                        onOpenSort = {
                            onFocusPaneTab(tab.id)
                            sortDialogTabId = tab.id
                        },
                        onToggleViewMode = {
                            onFocusPaneTab(tab.id)
                            onToggleViewMode(tab.id)
                        },
                        onToggleCurrentBookmark = {
                            onFocusPaneTab(tab.id)
                            onToggleCurrentBookmark(tab.id)
                        },
                        onOpenBookmarks = {
                            onFocusPaneTab(tab.id)
                            showBookmarksSheet = true
                        },
                        onOpenTrash = onOpenTrash,
                        onToggleShowHidden = onToggleShowHidden,
                        onEntryClick = { entry -> onEntryClick(entry, tab.id) },
                        onLongClick = { entry ->
                            onFocusPaneTab(tab.id)
                            onToggleSelection(entry.path, tab.id)
                        },
                        onRequestFolderStats = onRequestFolderStats,
                        onOpenInNewTab = { dirPath -> onOpenNewTab(dirPath) },
                        onOpenAsTextForce = onOpenAsTextForce,
                        onOpenImageViewer = { path -> onOpenImageViewer(path, tab.entries) },
                        onOpenWithSystem = onOpenWithSystem,
                        onInstallApk = onInstallApk,
                        onOpenArchive = onOpenArchive,
                        onExtractArchiveHere = onExtractArchiveHere,
                        onCompressZip = { path -> zipTargets = listOf(path) },
                        onRunScript = onRunScript,
                        onRunScriptInTermux = onRunScriptInTermux,
                        onOpenTerminalHere = onOpenTerminalHere,
                        onOpenInTermux = onOpenInTermux,
                        onRename = { entry -> renameTarget = entry },
                        onDuplicate = onDuplicateEntry,
                        onCopy = { path -> onCopyToClipboard(listOf(path), ClipboardOperation.COPY, tab.id) },
                        onCut = { path -> onCopyToClipboard(listOf(path), ClipboardOperation.MOVE, tab.id) },
                        onToggleBookmark = onToggleBookmark,
                        onCopyPath = { path ->
                            StorageHelper.copyToClipboard(context, "Путь", path)
                            onShowToast("Путь скопирован")
                        },
                        onDetails = { entry -> detailsTarget = entry },
                        onDelete = { entry -> deleteTargets = listOf(entry) },
                        onShareFile = { path ->
                            StorageHelper.shareFile(context, File(path))
                                .onFailure { onShowToast("Не удалось поделиться файлом") }
                        }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val secTab = state.secondaryTab
                if (state.isSplitView && secTab != null) {
                    if (isLandscapeOrWide) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            renderPane(
                                state.primaryTab,
                                Modifier.weight(1f).fillMaxHeight(),
                                1
                            )
                            VerticalDivider(thickness = 2.dp)
                            renderPane(
                                secTab,
                                Modifier.weight(1f).fillMaxHeight(),
                                2
                            )
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxSize()) {
                            renderPane(
                                state.primaryTab,
                                Modifier.weight(1f).fillMaxWidth(),
                                1
                            )
                            HorizontalDivider(thickness = 2.dp)
                            renderPane(
                                secTab,
                                Modifier.weight(1f).fillMaxWidth(),
                                2
                            )
                        }
                    }
                } else {
                    renderPane(
                        activeTab,
                        Modifier.fillMaxSize(),
                        null
                    )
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
            onMoveToTrash = {
                val paths = list.map { it.path }
                deleteTargets = null
                onMoveToTrash(paths)
            },
            onDeletePermanently = {
                val paths = list.map { it.path }
                deleteTargets = null
                onDeletePermanently(paths)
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
            currentDirectory = activeTab.currentDirectory,
            isStorageRootsView = activeTab.isStorageRootsView,
            bookmarks = state.bookmarks,
            recentFiles = state.recentFiles,
            onDismiss = { showBookmarksSheet = false },
            onSelectBookmark = { item -> onOpenBookmarkOrPath(item.path, activeTab.id) },
            onSelectRecentFile = { path -> onOpenBookmarkOrPath(path, activeTab.id) },
            onToggleCurrentBookmark = { onToggleCurrentBookmark(activeTab.id) },
            onRenameBookmark = onRenameBookmark,
            onRemoveBookmark = onRemoveBookmark,
            onClearRecents = onClearRecents
        )
    }

    sortDialogTabId?.let { targetTabId ->
        val tabForSort = state.tabs.firstOrNull { it.id == targetTabId } ?: activeTab
        SortOptionDialog(
            current = tabForSort.sortOption,
            onDismiss = { sortDialogTabId = null },
            onSelect = { opt ->
                sortDialogTabId = null
                onSetSortOption(opt, targetTabId)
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
            }.getOrNull() ?: "1.7.0"
        }
        AboutDialog(
            versionName = versionName,
            onDismiss = { showAboutDialog = false }
        )
    }

    if (state.showPasteDestinationDialog && state.clipboard != null) {
        PasteDestinationDialog(
            clipboard = state.clipboard,
            initialDirectory = activeTab.currentDirectory,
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

    state.incomingShare?.let { incoming ->
        SaveIncomingShareDialog(
            itemCount = incoming.uris.size,
            hasSharedTextOnly = incoming.uris.isEmpty() && !incoming.sharedText.isNullOrBlank(),
            initialDirectory = activeTab.currentDirectory,
            rootPath = state.rootPath,
            showHidden = state.showHidden,
            isImporting = incoming.isImporting,
            storageVolumes = state.storageVolumes,
            bookmarks = state.bookmarks,
            onSaveTo = onSaveIncomingShareTo,
            onCreateFolder = onCreateFolderInDirectory,
            onDismiss = onDismissIncomingShare
        )
    }

    state.pasteConflict?.let { conflict ->
        PasteConflictDialog(
            conflict = conflict,
            onResolve = onResolvePasteConflict,
            onCancel = onCancelPasteConflict
        )
    }
}

@Composable
private fun BrowserTabBar(
    tabs: List<ExplorerTabState>,
    activeTabId: String,
    primaryTabId: String,
    secondaryTabId: String?,
    isSplitView: Boolean,
    isLandscapeOrWide: Boolean,
    rootPath: String,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNewTab: () -> Unit,
    onToggleSplit: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val isActive = tab.id == activeTabId
                    val isVisiblePane = isSplitView && (tab.id == primaryTabId || tab.id == secondaryTabId)
                    val bg = when {
                        isActive -> MaterialTheme.colorScheme.primaryContainer
                        isVisiblePane -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                        else -> MaterialTheme.colorScheme.surface
                    }
                    val fg = when {
                        isActive -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val border = if (isActive) {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                    } else {
                        BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                    }

                    Surface(
                        color = bg,
                        shape = RoundedCornerShape(10.dp),
                        border = border,
                        modifier = Modifier.clickable { onSelectTab(tab.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 8.dp, end = if (tabs.size > 1) 4.dp else 8.dp, top = 5.dp, bottom = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (tab.isStorageRootsView) Icons.Default.Storage else Icons.Default.Folder,
                                contentDescription = null,
                                tint = fg,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = tab.displayTitle(rootPath),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                color = fg,
                                maxLines = 1,
                                softWrap = false
                            )
                            if (tabs.size > 1) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Закрыть вкладку",
                                    tint = fg.copy(alpha = 0.8f),
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .clickable { onCloseTab(tab.id) }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.width(4.dp))

            IconButton(
                onClick = onNewTab,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Новая вкладка",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = onToggleSplit,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = if (isLandscapeOrWide) Icons.Default.ViewColumn else Icons.Default.ViewAgenda,
                    contentDescription = if (isSplitView) "Одно окно" else "Два окна",
                    modifier = Modifier.size(18.dp),
                    tint = if (isSplitView) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ExplorerPaneContent(
    tab: ExplorerTabState,
    state: ExplorerUiState,
    inSelectionMode: Boolean,
    isPickerMode: Boolean,
    onOpenDirectory: (String) -> Unit,
    onNavigateUp: () -> Boolean,
    onRefresh: () -> Unit,
    onSetFilter: (FileFilter) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleRecursiveSearch: () -> Unit,
    onOpenSort: () -> Unit,
    onToggleViewMode: () -> Unit,
    onToggleCurrentBookmark: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenTrash: () -> Unit,
    onToggleShowHidden: () -> Unit,
    onEntryClick: (FileEntry) -> Unit,
    onLongClick: (FileEntry) -> Unit,
    onRequestFolderStats: (String) -> Unit,
    onOpenInNewTab: (String) -> Unit,
    onOpenAsTextForce: (FileEntry) -> Unit,
    onOpenImageViewer: (String) -> Unit,
    onOpenWithSystem: (String, Boolean) -> Unit,
    onInstallApk: (String) -> Unit,
    onOpenArchive: (String) -> Unit,
    onExtractArchiveHere: (String) -> Unit,
    onCompressZip: (String) -> Unit,
    onRunScript: (String) -> Unit,
    onRunScriptInTermux: (String) -> Unit,
    onOpenTerminalHere: (String) -> Unit,
    onOpenInTermux: (String) -> Unit,
    onRename: (FileEntry) -> Unit,
    onDuplicate: (String) -> Unit,
    onCopy: (String) -> Unit,
    onCut: (String) -> Unit,
    onToggleBookmark: (path: String, isDirectory: Boolean) -> Unit,
    onCopyPath: (String) -> Unit,
    onDetails: (FileEntry) -> Unit,
    onDelete: (FileEntry) -> Unit,
    onShareFile: (String) -> Unit
) {
    val bookmarkedPaths = remember(state.bookmarks) {
        state.bookmarks.map { it.path }.toSet()
    }
    val isCurrentDirBookmarked = tab.currentDirectory in bookmarkedPaths

    Column(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(visible = tab.isSearchVisible && !tab.isStorageRootsView) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = tab.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Поиск по имени файла или папки…") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (tab.searchQuery.isNotEmpty()) {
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
                        selected = tab.isRecursiveSearch,
                        onClick = onToggleRecursiveSearch,
                        label = { Text("Искать в подпапках") }
                    )
                }
            }
        }

        BreadcrumbBar(
            currentDirectory = tab.currentDirectory,
            rootPath = state.rootPath,
            canNavigateUp = tab.canNavigateUp,
            showSortAction = !tab.isStorageRootsView,
            sortLabel = tab.sortOption.label,
            viewMode = tab.viewMode,
            isCurrentBookmarked = isCurrentDirBookmarked,
            onNavigateUp = { onNavigateUp() },
            onSelectDirectory = onOpenDirectory,
            onOpenSort = onOpenSort,
            onToggleViewMode = onToggleViewMode,
            onToggleCurrentBookmark = onToggleCurrentBookmark,
            onOpenBookmarks = onOpenBookmarks
        )

        if (!tab.isStorageRootsView) {
            FilterChipBar(
                activeFilter = tab.filter,
                onSelectFilter = onSetFilter
            )

            tab.currentVolumeStats?.let { (totalBytes, freeBytes) ->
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

        HorizontalDivider()

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                tab.isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                tab.isStorageRootsView -> {
                    StorageVolumesList(
                        volumes = state.storageVolumes,
                        trashCount = state.trashCount,
                        trashSizeBytes = state.trashSizeBytes,
                        onSelectVolume = { vol -> onOpenDirectory(vol.path) },
                        onOpenTrash = onOpenTrash
                    )
                }
                tab.errorMessage != null -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = tab.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        Button(onClick = onRefresh) {
                            Text("Повторить")
                        }
                    }
                }
                tab.entries.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (tab.searchQuery.isNotBlank()) {
                                "Ничего не найдено по запросу «${tab.searchQuery}»"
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
                tab.viewMode == ExplorerViewMode.GRID -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 108.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 88.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        gridItems(tab.entries, key = { it.path }) { entry ->
                            val isSelected = entry.path in tab.selectedPaths
                            val isBookmarked = entry.path in bookmarkedPaths
                            FileEntryGridCard(
                                entry = entry,
                                isSelected = isSelected,
                                isBookmarked = isBookmarked,
                                inSelectionMode = inSelectionMode,
                                isPickerMode = isPickerMode,
                                isTermuxInstalled = state.isTermuxInstalled,
                                folderStats = state.folderStatsCache[entry.path],
                                isLoadingFolderStats = entry.path in state.loadingFolderStatsPaths,
                                onClick = { onEntryClick(entry) },
                                onLongClick = { onLongClick(entry) },
                                onMenuOpened = {
                                    if (entry.isDirectory) onRequestFolderStats(entry.path)
                                },
                                onOpenInNewTab = { onOpenInNewTab(entry.path) },
                                onOpenImage = { onOpenImageViewer(entry.path) },
                                onOpenAsText = { onOpenAsTextForce(entry) },
                                onOpenWithSystem = { chooser -> onOpenWithSystem(entry.path, chooser) },
                                onInstallApk = { onInstallApk(entry.path) },
                                onOpenArchive = { onOpenArchive(entry.path) },
                                onExtractArchiveHere = { onExtractArchiveHere(entry.path) },
                                onCompressZip = { onCompressZip(entry.path) },
                                onRunScript = { onRunScript(entry.path) },
                                onRunScriptInTermux = { onRunScriptInTermux(entry.path) },
                                onOpenTerminalHere = { onOpenTerminalHere(entry.path) },
                                onOpenInTermux = { onOpenInTermux(entry.path) },
                                onToggleBookmark = { onToggleBookmark(entry.path, entry.isDirectory) },
                                onRename = { onRename(entry) },
                                onDuplicate = { onDuplicate(entry.path) },
                                onCopy = { onCopy(entry.path) },
                                onCut = { onCut(entry.path) },
                                onShare = { onShareFile(entry.path) },
                                onCopyPath = { onCopyPath(entry.path) },
                                onDetails = { onDetails(entry) },
                                onDelete = { onDelete(entry) }
                            )
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 88.dp)
                    ) {
                        items(tab.entries, key = { it.path }) { entry ->
                            val isSelected = entry.path in tab.selectedPaths
                            val isBookmarked = entry.path in bookmarkedPaths
                            FileEntryRow(
                                entry = entry,
                                isSelected = isSelected,
                                isBookmarked = isBookmarked,
                                inSelectionMode = inSelectionMode,
                                isPickerMode = isPickerMode,
                                isTermuxInstalled = state.isTermuxInstalled,
                                folderStats = state.folderStatsCache[entry.path],
                                isLoadingFolderStats = entry.path in state.loadingFolderStatsPaths,
                                showParentSubpath = tab.isRecursiveSearch && tab.searchQuery.isNotBlank(),
                                currentDir = tab.currentDirectory,
                                onClick = { onEntryClick(entry) },
                                onLongClick = { onLongClick(entry) },
                                onMenuOpened = {
                                    if (entry.isDirectory) onRequestFolderStats(entry.path)
                                },
                                onOpenInNewTab = { onOpenInNewTab(entry.path) },
                                onOpenImage = { onOpenImageViewer(entry.path) },
                                onOpenAsText = { onOpenAsTextForce(entry) },
                                onOpenWithSystem = { chooser -> onOpenWithSystem(entry.path, chooser) },
                                onInstallApk = { onInstallApk(entry.path) },
                                onOpenArchive = { onOpenArchive(entry.path) },
                                onExtractArchiveHere = { onExtractArchiveHere(entry.path) },
                                onCompressZip = { onCompressZip(entry.path) },
                                onRunScript = { onRunScript(entry.path) },
                                onRunScriptInTermux = { onRunScriptInTermux(entry.path) },
                                onOpenTerminalHere = { onOpenTerminalHere(entry.path) },
                                onOpenInTermux = { onOpenInTermux(entry.path) },
                                onToggleBookmark = { onToggleBookmark(entry.path, entry.isDirectory) },
                                onRename = { onRename(entry) },
                                onDuplicate = { onDuplicate(entry.path) },
                                onCopy = { onCopy(entry.path) },
                                onCut = { onCut(entry.path) },
                                onShare = { onShareFile(entry.path) },
                                onCopyPath = { onCopyPath(entry.path) },
                                onDetails = { onDetails(entry) },
                                onDelete = { onDelete(entry) }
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
    viewMode: ExplorerViewMode,
    isCurrentBookmarked: Boolean,
    onNavigateUp: () -> Unit,
    onSelectDirectory: (String) -> Unit,
    onOpenSort: () -> Unit,
    onToggleViewMode: () -> Unit,
    onToggleCurrentBookmark: () -> Unit,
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
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onNavigateUp,
            enabled = canNavigateUp,
            modifier = Modifier.size(34.dp)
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
                        modifier = Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val isLast = index == crumbs.lastIndex
                TextButton(
                    onClick = { if (!isLast) onSelectDirectory(targetPath) },
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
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
                onClick = onToggleViewMode,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = if (viewMode == ExplorerViewMode.LIST) Icons.Default.GridView else Icons.Default.ViewList,
                    contentDescription = if (viewMode == ExplorerViewMode.LIST) "Сетка" else "Список",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onOpenSort,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Sort,
                    contentDescription = "Сортировка ($sortLabel)",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onToggleCurrentBookmark,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = if (isCurrentBookmarked) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = if (isCurrentBookmarked) "Убрать папку из закладок" else "Добавить папку в закладки",
                    modifier = Modifier.size(18.dp),
                    tint = if (isCurrentBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        IconButton(
            onClick = onOpenBookmarks,
            modifier = Modifier.size(34.dp)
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
    trashCount: Int,
    trashSizeBytes: Long,
    onSelectVolume: (StorageVolumeInfo) -> Unit,
    onOpenTrash: () -> Unit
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
        item(key = "trash_bin") {
            ElevatedCard(
                onClick = onOpenTrash,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Корзина",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (trashCount > 0) {
                                "$trashCount эл. • ${StorageHelper.formatSize(trashSizeBytes)}"
                            } else {
                                "Пуста • удалённые файлы можно восстановить"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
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
                        text = "В активную папку «$destinationLabel» или выберите другую",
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

@Composable
private fun rememberEntryIconAndTint(entry: FileEntry): Pair<ImageVector, Color> {
    val icon = when {
        entry.isDirectory -> Icons.Default.Folder
        entry.isApk -> Icons.Default.Android
        entry.isArchive -> Icons.Default.FolderZip
        entry.isImage -> Icons.Default.Image
        entry.isVideo -> Icons.Default.Movie
        entry.isScript -> Icons.Default.Terminal
        entry.extension in setOf("kt", "kts", "java", "py", "js", "ts", "json", "xml", "yaml", "yml", "sh", "html", "css", "c", "cpp", "rs", "go") -> Icons.Default.Code
        entry.isLikelyText -> Icons.Default.Description
        else -> Icons.AutoMirrored.Filled.InsertDriveFile
    }
    val tint = when {
        entry.isDirectory -> MaterialTheme.colorScheme.primary
        entry.isApk -> MaterialTheme.colorScheme.tertiary
        entry.isArchive -> MaterialTheme.colorScheme.secondary
        entry.isImage -> MaterialTheme.colorScheme.primary
        entry.isVideo -> MaterialTheme.colorScheme.secondary
        entry.isScript -> MaterialTheme.colorScheme.secondary
        entry.isLikelyText -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    return icon to tint
}

@Composable
private fun EntryThumbnailOrIcon(
    entry: FileEntry,
    isSelected: Boolean,
    sizeDp: Dp,
    cornerDp: Dp,
    targetThumbPx: Int
) {
    val context = LocalContext.current
    val (icon, iconTint) = rememberEntryIconAndTint(entry)
    val shouldLoadThumb = !entry.isDirectory && (entry.isImage || entry.isVideo || entry.isApk)
    var thumbBitmap by remember(entry.path, entry.lastModifiedMs, targetThumbPx) {
        mutableStateOf<ImageBitmap?>(null)
    }
    if (shouldLoadThumb) {
        LaunchedEffect(entry.path, entry.lastModifiedMs, targetThumbPx) {
            thumbBitmap = ThumbnailCache.loadEntryThumbnail(context, entry, targetThumbPx)
        }
    }

    Box(
        modifier = Modifier
            .size(sizeDp)
            .clip(RoundedCornerShape(cornerDp))
            .background(iconTint.copy(alpha = if (entry.isHidden) 0.08f else 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        val loaded = thumbBitmap
        if (loaded != null) {
            Image(
                bitmap = loaded,
                contentDescription = entry.name,
                contentScale = if (entry.isApk) ContentScale.Fit else ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (entry.isHidden) 0.72f else 1f)
            )
            if (entry.isVideo) {
                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.size(22.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.padding(3.dp)
                    )
                }
            }
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier
                    .size(sizeDp * 0.55f)
                    .alpha(if (entry.isHidden) 0.72f else 1f)
            )
        }

        if (isSelected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Выбрано",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileEntryRow(
    entry: FileEntry,
    isSelected: Boolean,
    isBookmarked: Boolean,
    inSelectionMode: Boolean,
    isPickerMode: Boolean,
    isTermuxInstalled: Boolean,
    folderStats: FolderStats?,
    isLoadingFolderStats: Boolean,
    showParentSubpath: Boolean,
    currentDir: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMenuOpened: () -> Unit,
    onOpenInNewTab: () -> Unit,
    onOpenImage: () -> Unit,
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
    onToggleBookmark: () -> Unit,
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
        EntryThumbnailOrIcon(
            entry = entry,
            isSelected = isSelected,
            sizeDp = 42.dp,
            cornerDp = 10.dp,
            targetThumbPx = 128
        )

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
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
                if (isBookmarked) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "В закладках",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                }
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

        if (!inSelectionMode && !isPickerMode) {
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
                FileEntryContextMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    entry = entry,
                    isBookmarked = isBookmarked,
                    isTermuxInstalled = isTermuxInstalled,
                    folderStats = folderStats,
                    isLoadingFolderStats = isLoadingFolderStats,
                    onOpenInNewTab = onOpenInNewTab,
                    onOpenImage = onOpenImage,
                    onOpenAsText = onOpenAsText,
                    onOpenWithSystem = onOpenWithSystem,
                    onInstallApk = onInstallApk,
                    onOpenArchive = onOpenArchive,
                    onExtractArchiveHere = onExtractArchiveHere,
                    onCompressZip = onCompressZip,
                    onRunScript = onRunScript,
                    onRunScriptInTermux = onRunScriptInTermux,
                    onOpenTerminalHere = onOpenTerminalHere,
                    onOpenInTermux = onOpenInTermux,
                    onToggleBookmark = onToggleBookmark,
                    onRename = onRename,
                    onDuplicate = onDuplicate,
                    onCopy = onCopy,
                    onCut = onCut,
                    onShare = onShare,
                    onCopyPath = onCopyPath,
                    onDetails = onDetails,
                    onDelete = onDelete
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileEntryGridCard(
    entry: FileEntry,
    isSelected: Boolean,
    isBookmarked: Boolean,
    inSelectionMode: Boolean,
    isPickerMode: Boolean,
    isTermuxInstalled: Boolean,
    folderStats: FolderStats?,
    isLoadingFolderStats: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMenuOpened: () -> Unit,
    onOpenInNewTab: () -> Unit,
    onOpenImage: () -> Unit,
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
    onToggleBookmark: () -> Unit,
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

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.25f),
                contentAlignment = Alignment.Center
            ) {
                EntryThumbnailOrIcon(
                    entry = entry,
                    isSelected = isSelected,
                    sizeDp = 76.dp,
                    cornerDp = 12.dp,
                    targetThumbPx = 220
                )
                if (isBookmarked) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .size(16.dp)
                    )
                }
                if (!inSelectionMode && !isPickerMode) {
                    Box(modifier = Modifier.align(Alignment.TopEnd)) {
                        IconButton(
                            onClick = {
                                menuExpanded = true
                                onMenuOpened()
                            },
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = "Действия",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FileEntryContextMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            entry = entry,
                            isBookmarked = isBookmarked,
                            isTermuxInstalled = isTermuxInstalled,
                            folderStats = folderStats,
                            isLoadingFolderStats = isLoadingFolderStats,
                            onOpenInNewTab = onOpenInNewTab,
                            onOpenImage = onOpenImage,
                            onOpenAsText = onOpenAsText,
                            onOpenWithSystem = onOpenWithSystem,
                            onInstallApk = onInstallApk,
                            onOpenArchive = onOpenArchive,
                            onExtractArchiveHere = onExtractArchiveHere,
                            onCompressZip = onCompressZip,
                            onRunScript = onRunScript,
                            onRunScriptInTermux = onRunScriptInTermux,
                            onOpenTerminalHere = onOpenTerminalHere,
                            onOpenInTermux = onOpenInTermux,
                            onToggleBookmark = onToggleBookmark,
                            onRename = onRename,
                            onDuplicate = onDuplicate,
                            onCopy = onCopy,
                            onCut = onCut,
                            onShare = onShare,
                            onCopyPath = onCopyPath,
                            onDetails = onDetails,
                            onDelete = onDelete
                        )
                    }
                }
            }

            Text(
                text = entry.name,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (entry.isDirectory) FontWeight.Medium else FontWeight.Normal,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = if (entry.isDirectory) {
                    entry.itemCount?.let { "$it эл." } ?: "Папка"
                } else {
                    StorageHelper.formatSize(entry.sizeBytes)
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun FileEntryContextMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    entry: FileEntry,
    isBookmarked: Boolean,
    isTermuxInstalled: Boolean,
    folderStats: FolderStats?,
    isLoadingFolderStats: Boolean,
    onOpenInNewTab: () -> Unit,
    onOpenImage: () -> Unit,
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
    onToggleBookmark: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onCopy: () -> Unit,
    onCut: () -> Unit,
    onShare: () -> Unit,
    onCopyPath: () -> Unit,
    onDetails: () -> Unit,
    onDelete: () -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest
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
                text = { Text("Открыть в новой вкладке") },
                leadingIcon = { Icon(Icons.Default.Tab, contentDescription = null) },
                onClick = {
                    onDismissRequest()
                    onOpenInNewTab()
                }
            )
            DropdownMenuItem(
                text = { Text("Открыть терминал здесь") },
                leadingIcon = { Icon(Icons.Default.Terminal, contentDescription = null) },
                onClick = {
                    onDismissRequest()
                    onOpenTerminalHere()
                }
            )
            if (isTermuxInstalled) {
                DropdownMenuItem(
                    text = { Text("Открыть в Termux") },
                    leadingIcon = { Icon(Icons.Default.OpenInNew, contentDescription = null) },
                    onClick = {
                        onDismissRequest()
                        onOpenInTermux()
                    }
                )
            }
            HorizontalDivider()
        } else {
            if (entry.isImage) {
                DropdownMenuItem(
                    text = { Text("Просмотреть фото") },
                    leadingIcon = { Icon(Icons.Default.Image, contentDescription = null) },
                    onClick = {
                        onDismissRequest()
                        onOpenImage()
                    }
                )
            }
            if (entry.isApk) {
                DropdownMenuItem(
                    text = { Text("Установить APK") },
                    leadingIcon = { Icon(Icons.Default.Android, contentDescription = null) },
                    onClick = {
                        onDismissRequest()
                        onInstallApk()
                    }
                )
            }
            if (entry.isArchive) {
                DropdownMenuItem(
                    text = { Text("Просмотреть архив") },
                    leadingIcon = { Icon(Icons.Default.FolderZip, contentDescription = null) },
                    onClick = {
                        onDismissRequest()
                        onOpenArchive()
                    }
                )
                if (!entry.isApk) {
                    DropdownMenuItem(
                        text = { Text("Распаковать целиком") },
                        leadingIcon = { Icon(Icons.Default.Unarchive, contentDescription = null) },
                        onClick = {
                            onDismissRequest()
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
                        onDismissRequest()
                        onRunScript()
                    }
                )
                if (isTermuxInstalled) {
                    DropdownMenuItem(
                        text = { Text("Выполнить в Termux") },
                        leadingIcon = { Icon(Icons.Default.OpenInNew, contentDescription = null) },
                        onClick = {
                            onDismissRequest()
                            onRunScriptInTermux()
                        }
                    )
                }
            }
            DropdownMenuItem(
                text = { Text("Поделиться / Отправить") },
                leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                onClick = {
                    onDismissRequest()
                    onShare()
                }
            )
            DropdownMenuItem(
                text = { Text("Открыть в приложении") },
                leadingIcon = { Icon(Icons.Default.OpenInNew, contentDescription = null) },
                onClick = {
                    onDismissRequest()
                    onOpenWithSystem(false)
                }
            )
            DropdownMenuItem(
                text = { Text("Открыть с помощью…") },
                onClick = {
                    onDismissRequest()
                    onOpenWithSystem(true)
                }
            )
            DropdownMenuItem(
                text = { Text("Открыть как текст") },
                onClick = {
                    onDismissRequest()
                    onOpenAsText()
                }
            )
            HorizontalDivider()
        }
        DropdownMenuItem(
            text = { Text(if (isBookmarked) "Убрать из закладок" else "В закладки") },
            leadingIcon = {
                Icon(
                    imageVector = if (isBookmarked) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = null
                )
            },
            onClick = {
                onDismissRequest()
                onToggleBookmark()
            }
        )
        DropdownMenuItem(
            text = { Text("Сжать в ZIP") },
            leadingIcon = { Icon(Icons.Default.FolderZip, contentDescription = null) },
            onClick = {
                onDismissRequest()
                onCompressZip()
            }
        )
        DropdownMenuItem(
            text = { Text("Переименовать") },
            onClick = {
                onDismissRequest()
                onRename()
            }
        )
        DropdownMenuItem(
            text = { Text("Дублировать") },
            onClick = {
                onDismissRequest()
                onDuplicate()
            }
        )
        DropdownMenuItem(
            text = { Text("Копировать") },
            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
            onClick = {
                onDismissRequest()
                onCopy()
            }
        )
        DropdownMenuItem(
            text = { Text("Переместить") },
            leadingIcon = { Icon(Icons.AutoMirrored.Filled.DriveFileMove, contentDescription = null) },
            onClick = {
                onDismissRequest()
                onCut()
            }
        )
        DropdownMenuItem(
            text = { Text("Копировать путь") },
            onClick = {
                onDismissRequest()
                onCopyPath()
            }
        )
        DropdownMenuItem(
            text = { Text("Свойства") },
            onClick = {
                onDismissRequest()
                onDetails()
            }
        )
        HorizontalDivider()
        DropdownMenuItem(
            text = { Text("Удалить", color = MaterialTheme.colorScheme.error) },
            onClick = {
                onDismissRequest()
                onDelete()
            }
        )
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
