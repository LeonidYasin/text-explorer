package com.textexplorer.app.ui

import android.app.Application
import android.net.Uri
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.textexplorer.app.data.archive.ArchiveEntry
import com.textexplorer.app.data.archive.ArchiveFolderItem
import com.textexplorer.app.data.archive.ArchiveManager
import com.textexplorer.app.data.files.FileRepository
import com.textexplorer.app.data.files.FileTypeDetector
import com.textexplorer.app.data.files.LineEnding
import com.textexplorer.app.data.files.StorageHelper
import com.textexplorer.app.data.files.TextEncoding
import com.textexplorer.app.data.files.TrashManager
import com.textexplorer.app.data.model.BookmarkItem
import com.textexplorer.app.data.model.ClipboardOperation
import com.textexplorer.app.data.model.ConflictResolution
import com.textexplorer.app.data.model.ExplorerViewMode
import com.textexplorer.app.data.model.FileClipboard
import com.textexplorer.app.data.model.FileEntry
import com.textexplorer.app.data.model.FileFilter
import com.textexplorer.app.data.model.FolderStats
import com.textexplorer.app.data.model.RecentFileItem
import com.textexplorer.app.data.model.SortOption
import com.textexplorer.app.data.model.StorageVolumeInfo
import com.textexplorer.app.data.model.ThemeMode
import com.textexplorer.app.data.model.TrashItem
import com.textexplorer.app.data.prefs.AppPreferences
import com.textexplorer.app.data.shell.BuiltinResult
import com.textexplorer.app.data.shell.ShellProcessRunner
import com.textexplorer.app.data.shell.ShellSession
import com.textexplorer.app.data.shell.TerminalLine
import com.textexplorer.app.data.shell.TerminalLineKind
import com.textexplorer.app.data.shell.TermuxHelper
import com.textexplorer.app.data.shell.TermuxLaunchResult
import com.textexplorer.app.ui.editor.CursorPosition
import com.textexplorer.app.ui.editor.TextEditorHelper
import com.textexplorer.app.ui.editor.TextStats
import com.textexplorer.app.ui.editor.UndoRedoManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class ExplorerTabState(
    val id: String = UUID.randomUUID().toString(),
    val currentDirectory: String,
    val canNavigateUp: Boolean = false,
    val entries: List<FileEntry> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val sortOption: SortOption = SortOption.NAME_ASC,
    val filter: FileFilter = FileFilter.ALL,
    val searchQuery: String = "",
    val isSearchVisible: Boolean = false,
    val isRecursiveSearch: Boolean = false,
    val selectedPaths: Set<String> = emptySet(),
    val currentVolumeStats: Pair<Long, Long>? = null,
    val viewMode: ExplorerViewMode = ExplorerViewMode.LIST
) {
    val isStorageRootsView: Boolean
        get() = currentDirectory == StorageHelper.STORAGE_ROOTS_VIRTUAL_PATH

    fun displayTitle(rootPath: String): String = when {
        isStorageRootsView -> "Диски"
        currentDirectory == rootPath -> "Память"
        else -> File(currentDirectory).name.ifBlank { currentDirectory }
    }
}

data class PickerConfig(
    val allowMultiple: Boolean = false,
    val mimeFilter: String = "*/*"
)

data class IncomingShareState(
    val uris: List<Uri>,
    val sharedText: String?,
    val isImporting: Boolean = false
)

data class ImageViewerUiState(
    val imagePaths: List<String>,
    val currentIndex: Int
) {
    val currentPath: String
        get() = imagePaths.getOrElse(currentIndex) { "" }
}

data class ExplorerUiState(
    val hasStorageAccess: Boolean = false,
    val rootPath: String = "",
    val tabs: List<ExplorerTabState> = emptyList(),
    val activeTabId: String = "",
    val primaryTabId: String = "",
    val secondaryTabId: String? = null,
    val isSplitView: Boolean = false,
    val showHidden: Boolean = true,
    val clipboard: FileClipboard? = null,
    val isPasting: Boolean = false,
    val showPasteDestinationDialog: Boolean = false,
    val pasteConflict: PasteConflictPrompt? = null,
    val trashCount: Int = 0,
    val trashSizeBytes: Long = 0L,
    val pickerConfig: PickerConfig? = null,
    val incomingShare: IncomingShareState? = null,
    val bookmarks: List<BookmarkItem> = emptyList(),
    val recentFiles: List<RecentFileItem> = emptyList(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val uiFontScale: Float = 0f,
    val editorFontSizeSp: Float = 14f,
    val editorMonospace: Boolean = true,
    val editorWordWrap: Boolean = true,
    val editorLineNumbers: Boolean = true,
    val editorShowSymbolBar: Boolean = true,
    val isTermuxInstalled: Boolean = false,
    val storageVolumes: List<StorageVolumeInfo> = emptyList(),
    val folderStatsCache: Map<String, FolderStats> = emptyMap(),
    val loadingFolderStatsPaths: Set<String> = emptySet(),
    val pendingOpenConfirm: PendingOpenConfirm? = null
) {
    val activeTab: ExplorerTabState
        get() = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()

    val primaryTab: ExplorerTabState
        get() = tabs.firstOrNull { it.id == primaryTabId } ?: tabs.first()

    val secondaryTab: ExplorerTabState?
        get() = secondaryTabId?.let { sec -> tabs.firstOrNull { it.id == sec } }

    val currentDirectory: String
        get() = activeTab.currentDirectory
    val canNavigateUp: Boolean
        get() = activeTab.canNavigateUp
    val entries: List<FileEntry>
        get() = activeTab.entries
    val isLoading: Boolean
        get() = activeTab.isLoading
    val errorMessage: String?
        get() = activeTab.errorMessage
    val sortOption: SortOption
        get() = activeTab.sortOption
    val filter: FileFilter
        get() = activeTab.filter
    val searchQuery: String
        get() = activeTab.searchQuery
    val isSearchVisible: Boolean
        get() = activeTab.isSearchVisible
    val isRecursiveSearch: Boolean
        get() = activeTab.isRecursiveSearch
    val selectedPaths: Set<String>
        get() = activeTab.selectedPaths
    val currentVolumeStats: Pair<Long, Long>?
        get() = activeTab.currentVolumeStats
    val viewMode: ExplorerViewMode
        get() = activeTab.viewMode
    val isStorageRootsView: Boolean
        get() = activeTab.isStorageRootsView
}

data class PendingOpenConfirm(
    val entry: FileEntry,
    val isBinaryWarning: Boolean,
    val isLargeWarning: Boolean
)

data class PasteConflictPrompt(
    val source: FileEntry,
    val existingTarget: FileEntry,
    val operation: ClipboardOperation,
    val remainingCount: Int
)

private data class PendingPasteBatch(
    val remainingSources: MutableList<String>,
    val destinationDir: File,
    val operation: ClipboardOperation,
    var processedCount: Int = 0,
    var skippedCount: Int = 0,
    var applyToAll: ConflictResolution? = null
)

data class EditorUiState(
    val filePath: String?,
    val externalUri: Uri?,
    val fileName: String,
    val isHidden: Boolean,
    val canWrite: Boolean,
    val isScript: Boolean = false,
    val value: TextFieldValue,
    val originalText: String,
    val originalEncoding: TextEncoding,
    val originalLineEnding: LineEnding,
    val encoding: TextEncoding,
    val lineEnding: LineEnding,
    val isSaving: Boolean = false,
    val isLoading: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val fontSizeSp: Float = 14f,
    val monospace: Boolean = true,
    val wordWrap: Boolean = true,
    val showLineNumbers: Boolean = true,
    val showSymbolBar: Boolean = true,
    val showFindBar: Boolean = false,
    val findQuery: String = "",
    val replaceQuery: String = "",
    val matchCase: Boolean = false,
    val matches: List<IntRange> = emptyList(),
    val activeMatchIndex: Int = -1,
    val cursorPosition: CursorPosition = CursorPosition(1, 1),
    val stats: TextStats = TextStats(1, 0, 0),
    val showDiscardDialog: Boolean = false
) {
    val isDirty: Boolean
        get() = value.text != originalText ||
            encoding != originalEncoding ||
            lineEnding != originalLineEnding
}

data class TerminalUiState(
    val workingDirectory: String,
    val lines: List<TerminalLine> = emptyList(),
    val commandHistory: List<String> = emptyList(),
    val isRunning: Boolean = false,
    val lastExitCode: Int? = null
)

data class ArchivePreviewState(
    val entryPath: String,
    val fileName: String,
    val textContent: String,
    val isBinary: Boolean,
    val byteSize: Long
)

data class ArchiveViewerUiState(
    val archivePath: String,
    val archiveName: String,
    val formatLabel: String,
    val allEntries: List<ArchiveEntry> = emptyList(),
    val currentFolder: String = "",
    val visibleItems: List<ArchiveFolderItem> = emptyList(),
    val searchQuery: String = "",
    val selectedPaths: Set<String> = emptySet(),
    val totalFileCount: Int = 0,
    val totalUncompressedBytes: Long = 0L,
    val isLoading: Boolean = true,
    val isExtracting: Boolean = false,
    val progressText: String? = null,
    val errorMessage: String? = null,
    val preview: ArchivePreviewState? = null
)

sealed interface UiActionEvent {
    data object RequestUnknownAppSourcesPermission : UiActionEvent
    data object RequestTermuxPermission : UiActionEvent
    data class ReturnPickedFiles(val paths: List<String>) : UiActionEvent
}

private sealed interface PendingTermuxAction {
    data class OpenDirectory(val dirPath: String) : PendingTermuxAction
    data class RunScript(val scriptPath: String) : PendingTermuxAction
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = AppPreferences(application)
    private val trashManager = TrashManager.create(application)
    private val undoManager = UndoRedoManager()
    private val shellRunner = ShellProcessRunner()
    private var shellSession: ShellSession? = null
    private var terminalJob: Job? = null
    private var nextTerminalLineId: Long = 1L
    private var pendingApkInstallPath: String? = null
    private var pendingTermuxAction: PendingTermuxAction? = null
    private var pendingPasteBatch: PendingPasteBatch? = null

    private val initialDir = StorageHelper.resolveInitialDirectory(
        application,
        prefs.lastDirectory
    ).absolutePath

    private val initialTab = ExplorerTabState(
        id = "tab_1",
        currentDirectory = initialDir,
        sortOption = prefs.sortOption,
        viewMode = prefs.explorerViewMode
    )

    private val _explorerState = MutableStateFlow(
        ExplorerUiState(
            hasStorageAccess = StorageHelper.hasAllFilesAccess(application),
            rootPath = StorageHelper.getPrimaryRoot().absolutePath,
            tabs = listOf(initialTab),
            activeTabId = initialTab.id,
            primaryTabId = initialTab.id,
            secondaryTabId = null,
            isSplitView = false,
            showHidden = prefs.showHiddenFiles,
            bookmarks = prefs.getBookmarks(),
            recentFiles = prefs.getRecentFiles(),
            themeMode = prefs.themeMode,
            uiFontScale = prefs.uiFontScale,
            editorFontSizeSp = prefs.editorFontSizeSp,
            editorMonospace = prefs.editorMonospace,
            editorWordWrap = prefs.editorWordWrap,
            editorLineNumbers = prefs.editorLineNumbers,
            editorShowSymbolBar = prefs.editorShowSymbolBar,
            isTermuxInstalled = TermuxHelper.isTermuxInstalled(application)
        )
    )
    val explorerState: StateFlow<ExplorerUiState> = _explorerState.asStateFlow()

    private val _editorState = MutableStateFlow<EditorUiState?>(null)
    val editorState: StateFlow<EditorUiState?> = _editorState.asStateFlow()

    private val _terminalState = MutableStateFlow<TerminalUiState?>(null)
    val terminalState: StateFlow<TerminalUiState?> = _terminalState.asStateFlow()

    private val _archiveState = MutableStateFlow<ArchiveViewerUiState?>(null)
    val archiveState: StateFlow<ArchiveViewerUiState?> = _archiveState.asStateFlow()

    private val _imageViewerState = MutableStateFlow<ImageViewerUiState?>(null)
    val imageViewerState: StateFlow<ImageViewerUiState?> = _imageViewerState.asStateFlow()

    private val _trashState = MutableStateFlow<List<TrashItem>?>(null)
    val trashState: StateFlow<List<TrashItem>?> = _trashState.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _actionEvents = MutableSharedFlow<UiActionEvent>(extraBufferCapacity = 8)
    val actionEvents: SharedFlow<UiActionEvent> = _actionEvents.asSharedFlow()

    private val loadJobs = mutableMapOf<String, Job>()
    private var folderSizingJob: Job? = null

    init {
        loadCurrentDirectory()
        refreshTrashSummary()
    }

    private fun updateTab(
        tabId: String,
        transform: (ExplorerTabState) -> ExplorerTabState
    ) {
        _explorerState.update { state ->
            state.copy(
                tabs = state.tabs.map { tab ->
                    if (tab.id == tabId) transform(tab) else tab
                }
            )
        }
    }

    private fun visibleTabIds(state: ExplorerUiState = _explorerState.value): List<String> {
        return if (state.isSplitView && state.secondaryTabId != null) {
            listOf(state.primaryTabId, state.secondaryTabId).distinct()
        } else {
            listOf(state.activeTabId)
        }
    }

    private fun reloadVisibleTabs() {
        visibleTabIds().forEach { loadTabDirectory(it) }
    }

    fun setPickerConfig(config: PickerConfig?) {
        _explorerState.update { state ->
            val clearedTabs = if (config != null) {
                state.tabs.map { it.copy(selectedPaths = emptySet()) }
            } else {
                state.tabs
            }
            state.copy(
                pickerConfig = config,
                tabs = clearedTabs
            )
        }
    }

    fun confirmPickedSelection() {
        val selected = _explorerState.value.activeTab.entries
            .filter { !it.isDirectory && it.path in _explorerState.value.activeTab.selectedPaths }
            .map { it.path }
        if (selected.isEmpty()) {
            emitMessage("Выберите хотя бы один файл")
            return
        }
        _actionEvents.tryEmit(UiActionEvent.ReturnPickedFiles(selected))
    }

    fun startIncomingShare(uris: List<Uri>, sharedText: String?) {
        if (uris.isEmpty() && sharedText.isNullOrBlank()) return
        _editorState.value = null
        _terminalState.value = null
        _archiveState.value = null
        _imageViewerState.value = null
        _explorerState.update {
            it.copy(incomingShare = IncomingShareState(uris = uris, sharedText = sharedText))
        }
    }

    fun dismissIncomingShare() {
        _explorerState.update { it.copy(incomingShare = null) }
    }

    fun saveIncomingShareToDirectory(destPath: String) {
        val share = _explorerState.value.incomingShare ?: return
        if (share.isImporting) return
        val destDir = File(destPath)
        _explorerState.update { it.copy(incomingShare = share.copy(isImporting = true)) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                StorageHelper.importSharedUrisToDirectory(
                    context = getApplication(),
                    uris = share.uris,
                    sharedText = share.sharedText,
                    destinationDir = destDir
                )
            }
            result.fold(
                onSuccess = { savedFiles ->
                    _explorerState.update { it.copy(incomingShare = null, folderStatsCache = emptyMap()) }
                    openDirectory(destDir.absolutePath)
                    reloadVisibleTabs()
                    emitMessage("Сохранено в «${destDir.name}»: ${savedFiles.size}")
                },
                onFailure = { err ->
                    _explorerState.update {
                        it.copy(incomingShare = it.incomingShare?.copy(isImporting = false))
                    }
                    emitMessage(err.message ?: "Ошибка сохранения файлов")
                }
            )
        }
    }

    fun openNewTab(
        initialPath: String? = null,
        switchToTab: Boolean = true
    ) {
        val state = _explorerState.value
        val fallbackDir = if (state.activeTab.isStorageRootsView) {
            state.rootPath
        } else {
            state.activeTab.currentDirectory
        }
        val targetPath = initialPath ?: fallbackDir
        val newTab = ExplorerTabState(
            id = "tab_${System.currentTimeMillis()}_${state.tabs.size}",
            currentDirectory = targetPath,
            sortOption = state.activeTab.sortOption,
            viewMode = state.activeTab.viewMode
        )
        _explorerState.update { cur ->
            val updatedTabs = cur.tabs + newTab
            if (!switchToTab) {
                cur.copy(tabs = updatedTabs)
            } else if (cur.isSplitView) {
                val replaceSecondary = cur.activeTabId == cur.secondaryTabId
                cur.copy(
                    tabs = updatedTabs,
                    activeTabId = newTab.id,
                    primaryTabId = if (!replaceSecondary) newTab.id else cur.primaryTabId,
                    secondaryTabId = if (replaceSecondary) newTab.id else cur.secondaryTabId
                )
            } else {
                cur.copy(
                    tabs = updatedTabs,
                    activeTabId = newTab.id,
                    primaryTabId = newTab.id
                )
            }
        }
        loadTabDirectory(newTab.id)
    }

    fun selectTab(tabId: String) {
        val state = _explorerState.value
        if (state.tabs.none { it.id == tabId }) return
        _explorerState.update { cur ->
            if (!cur.isSplitView) {
                cur.copy(activeTabId = tabId, primaryTabId = tabId)
            } else if (tabId == cur.primaryTabId || tabId == cur.secondaryTabId) {
                cur.copy(activeTabId = tabId)
            } else {
                val replaceSecondary = cur.activeTabId == cur.secondaryTabId
                cur.copy(
                    activeTabId = tabId,
                    primaryTabId = if (!replaceSecondary) tabId else cur.primaryTabId,
                    secondaryTabId = if (replaceSecondary) tabId else cur.secondaryTabId
                )
            }
        }
        val chosen = _explorerState.value.tabs.firstOrNull { it.id == tabId }
        if (chosen != null && chosen.entries.isEmpty() && !chosen.isStorageRootsView && !chosen.isLoading) {
            loadTabDirectory(tabId)
        }
    }

    fun focusPaneTab(tabId: String) {
        if (_explorerState.value.tabs.any { it.id == tabId }) {
            _explorerState.update { it.copy(activeTabId = tabId) }
        }
    }

    fun closeTab(tabId: String) {
        val state = _explorerState.value
        if (state.tabs.size <= 1) {
            openDirectory(StorageHelper.STORAGE_ROOTS_VIRTUAL_PATH, tabId)
            return
        }
        loadJobs.remove(tabId)?.cancel()
        val removedIdx = state.tabs.indexOfFirst { it.id == tabId }.coerceAtLeast(0)
        val remaining = state.tabs.filterNot { it.id == tabId }
        val fallbackTab = remaining[removedIdx.coerceAtMost(remaining.lastIndex)]

        val nextPrimary = if (state.primaryTabId == tabId) {
            remaining.firstOrNull { it.id != state.secondaryTabId }?.id ?: fallbackTab.id
        } else {
            state.primaryTabId
        }
        val nextSecondary = when {
            remaining.size < 2 -> null
            state.secondaryTabId == tabId -> remaining.firstOrNull { it.id != nextPrimary }?.id
            else -> state.secondaryTabId
        }
        val nextActive = when {
            state.activeTabId != tabId -> state.activeTabId
            else -> fallbackTab.id
        }
        val nextSplit = state.isSplitView && nextSecondary != null && nextPrimary != nextSecondary

        _explorerState.update {
            it.copy(
                tabs = remaining,
                activeTabId = nextActive,
                primaryTabId = nextPrimary,
                secondaryTabId = nextSecondary,
                isSplitView = nextSplit
            )
        }
        loadTabDirectory(nextActive)
        if (nextSplit && nextSecondary != null && nextSecondary != nextActive) {
            loadTabDirectory(nextSecondary)
        }
    }

    fun toggleSplitView() {
        val state = _explorerState.value
        if (state.isSplitView) {
            _explorerState.update { cur ->
                cur.copy(
                    isSplitView = false,
                    primaryTabId = cur.activeTabId
                )
            }
            return
        }

        if (state.tabs.size < 2) {
            val secondDir = if (state.activeTab.isStorageRootsView) {
                state.rootPath
            } else {
                state.activeTab.currentDirectory
            }
            val secondTab = ExplorerTabState(
                id = "tab_${System.currentTimeMillis()}_split",
                currentDirectory = secondDir,
                sortOption = state.activeTab.sortOption,
                viewMode = state.activeTab.viewMode
            )
            _explorerState.update { cur ->
                cur.copy(
                    tabs = cur.tabs + secondTab,
                    primaryTabId = cur.activeTabId,
                    secondaryTabId = secondTab.id,
                    isSplitView = true
                )
            }
            loadTabDirectory(secondTab.id)
        } else {
            val primaryId = state.activeTabId
            val secondaryId = state.secondaryTabId?.takeIf { it != primaryId && state.tabs.any { t -> t.id == it } }
                ?: state.tabs.first { it.id != primaryId }.id
            _explorerState.update { cur ->
                cur.copy(
                    primaryTabId = primaryId,
                    secondaryTabId = secondaryId,
                    isSplitView = true
                )
            }
            loadTabDirectory(primaryId)
            loadTabDirectory(secondaryId)
        }
    }

    fun refreshPermissionAndReload() {
        val granted = StorageHelper.hasAllFilesAccess(getApplication())
        val wasGranted = _explorerState.value.hasStorageAccess
        val termuxInstalled = TermuxHelper.isTermuxInstalled(getApplication())
        _explorerState.update {
            it.copy(
                hasStorageAccess = granted,
                isTermuxInstalled = termuxInstalled
            )
        }
        retryPendingApkInstallIfAllowed()
        if (granted && !wasGranted) {
            val primary = StorageHelper.getPrimaryRoot()
            if (primary.exists() && primary.canRead()) {
                openDirectory(primary.absolutePath)
                return
            }
        }
        reloadVisibleTabs()
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.themeMode = mode
        _explorerState.update { it.copy(themeMode = mode) }
    }

    fun setUiFontScale(scale: Float) {
        prefs.uiFontScale = scale
        _explorerState.update { it.copy(uiFontScale = prefs.uiFontScale) }
    }

    fun setEditorFontSizeSp(sizeSp: Float) {
        prefs.editorFontSizeSp = sizeSp
        val clamped = prefs.editorFontSizeSp
        _explorerState.update { it.copy(editorFontSizeSp = clamped) }
        _editorState.update { it?.copy(fontSizeSp = clamped) }
    }

    fun setEditorMonospaceSetting(enabled: Boolean) {
        prefs.editorMonospace = enabled
        _explorerState.update { it.copy(editorMonospace = enabled) }
        _editorState.update { it?.copy(monospace = enabled) }
    }

    fun setEditorWordWrapSetting(enabled: Boolean) {
        prefs.editorWordWrap = enabled
        _explorerState.update { it.copy(editorWordWrap = enabled) }
        _editorState.update { it?.copy(wordWrap = enabled) }
    }

    fun setEditorLineNumbersSetting(enabled: Boolean) {
        prefs.editorLineNumbers = enabled
        _explorerState.update { it.copy(editorLineNumbers = enabled) }
        _editorState.update { it?.copy(showLineNumbers = enabled) }
    }

    fun setEditorShowSymbolBarSetting(enabled: Boolean) {
        prefs.editorShowSymbolBar = enabled
        _explorerState.update { it.copy(editorShowSymbolBar = enabled) }
        _editorState.update { it?.copy(showSymbolBar = enabled) }
    }

    fun openDirectory(
        path: String,
        tabId: String = _explorerState.value.activeTabId
    ) {
        if (path == StorageHelper.STORAGE_ROOTS_VIRTUAL_PATH) {
            folderSizingJob?.cancel()
            updateTab(tabId) {
                it.copy(
                    currentDirectory = StorageHelper.STORAGE_ROOTS_VIRTUAL_PATH,
                    selectedPaths = emptySet(),
                    searchQuery = "",
                    isSearchVisible = false,
                    isRecursiveSearch = false,
                    errorMessage = null
                )
            }
            loadTabDirectory(tabId)
            return
        }
        val target = File(path)
        if (!target.exists() || !target.isDirectory) {
            emitMessage("Папка недоступна: $path")
            return
        }
        prefs.lastDirectory = target.absolutePath
        updateTab(tabId) {
            it.copy(
                currentDirectory = target.absolutePath,
                selectedPaths = emptySet(),
                searchQuery = if (it.isRecursiveSearch) "" else it.searchQuery,
                isSearchVisible = if (it.isRecursiveSearch) false else it.isSearchVisible,
                isRecursiveSearch = false,
                errorMessage = null
            )
        }
        loadTabDirectory(tabId)
    }

    fun navigateUp(tabId: String = _explorerState.value.activeTabId): Boolean {
        val state = _explorerState.value
        val tab = state.tabs.firstOrNull { it.id == tabId } ?: return false
        if (tab.isStorageRootsView) return false

        val current = File(tab.currentDirectory)
        val atKnownVolumeRoot = state.storageVolumes.any { it.path == current.absolutePath } ||
            current.absolutePath == state.rootPath
        if (atKnownVolumeRoot) {
            openDirectory(StorageHelper.STORAGE_ROOTS_VIRTUAL_PATH, tabId)
            return true
        }

        val parent = current.parentFile
        if (parent != null && parent.canRead()) {
            openDirectory(parent.absolutePath, tabId)
            return true
        }

        openDirectory(StorageHelper.STORAGE_ROOTS_VIRTUAL_PATH, tabId)
        return true
    }

    fun loadCurrentDirectory() {
        reloadVisibleTabs()
    }

    fun loadTabDirectory(tabId: String = _explorerState.value.activeTabId) {
        loadJobs[tabId]?.cancel()
        folderSizingJob?.cancel()
        loadJobs[tabId] = viewModelScope.launch {
            val state = _explorerState.value
            val tab = state.tabs.firstOrNull { it.id == tabId } ?: return@launch
            if (tab.isStorageRootsView) {
                updateTab(tabId) {
                    it.copy(isLoading = true, canNavigateUp = false, errorMessage = null)
                }
                val volumes = withContext(Dispatchers.IO) {
                    StorageHelper.getStorageVolumes(getApplication())
                }
                _explorerState.update { cur ->
                    cur.copy(storageVolumes = volumes)
                }
                updateTab(tabId) {
                    it.copy(
                        entries = emptyList(),
                        currentVolumeStats = null,
                        isLoading = false,
                        canNavigateUp = false,
                        errorMessage = null
                    )
                }
                return@launch
            }

            val dir = File(tab.currentDirectory)
            updateTab(tabId) {
                it.copy(isLoading = true, canNavigateUp = true, errorMessage = null)
            }

            val folderSizeMap = state.folderStatsCache.mapValues { it.value.totalSizeBytes }
            val resultPair = withContext(Dispatchers.IO) {
                val volumes = if (state.storageVolumes.isEmpty()) {
                    StorageHelper.getStorageVolumes(getApplication())
                } else {
                    state.storageVolumes
                }
                val diskStats = StorageHelper.readStatFs(dir.absolutePath)
                val listResult = if (tab.isRecursiveSearch && tab.searchQuery.isNotBlank()) {
                    delay(180)
                    FileRepository.searchRecursive(
                        rootDirectory = dir,
                        query = tab.searchQuery,
                        showHidden = state.showHidden,
                        sortOption = tab.sortOption,
                        filter = tab.filter,
                        folderSizes = folderSizeMap
                    )
                } else {
                    FileRepository.listDirectory(
                        directory = dir,
                        showHidden = state.showHidden,
                        sortOption = tab.sortOption,
                        filter = tab.filter,
                        query = tab.searchQuery,
                        folderSizes = folderSizeMap
                    )
                }
                Triple(volumes, diskStats, listResult)
            }

            val (volumes, diskStats, result) = resultPair
            _explorerState.update { cur ->
                if (cur.storageVolumes != volumes) cur.copy(storageVolumes = volumes) else cur
            }
            result.fold(
                onSuccess = { list ->
                    updateTab(tabId) {
                        it.copy(
                            currentVolumeStats = diskStats,
                            entries = list,
                            isLoading = false,
                            errorMessage = null,
                            canNavigateUp = true
                        )
                    }
                    val currentSort = _explorerState.value.tabs.firstOrNull { it.id == tabId }?.sortOption
                    if (currentSort == SortOption.SIZE_DESC || currentSort == SortOption.SIZE_ASC) {
                        computeVisibleFolderSizes(list, tabId = tabId)
                    }
                },
                onFailure = { err ->
                    updateTab(tabId) {
                        it.copy(
                            currentVolumeStats = diskStats,
                            entries = emptyList(),
                            isLoading = false,
                            errorMessage = err.message ?: "Ошибка чтения папки",
                            canNavigateUp = true
                        )
                    }
                }
            )
        }
    }

    fun refreshCurrentDirectory(tabId: String = _explorerState.value.activeTabId) {
        _explorerState.update { it.copy(folderStatsCache = emptyMap()) }
        loadTabDirectory(tabId)
    }

    fun calculateAllVisibleFolderSizes(tabId: String = _explorerState.value.activeTabId) {
        val list = _explorerState.value.tabs.firstOrNull { it.id == tabId }?.entries.orEmpty()
        if (list.any { it.isDirectory }) {
            computeVisibleFolderSizes(list, forceRecompute = true, tabId = tabId)
        }
    }

    private fun computeVisibleFolderSizes(
        entries: List<FileEntry>,
        forceRecompute: Boolean = false,
        tabId: String = _explorerState.value.activeTabId
    ) {
        val dirsToMeasure = entries.filter { it.isDirectory && it.canRead }
        if (dirsToMeasure.isEmpty()) return

        folderSizingJob?.cancel()
        folderSizingJob = viewModelScope.launch {
            val missing = if (forceRecompute) {
                dirsToMeasure
            } else {
                dirsToMeasure.filter { it.path !in _explorerState.value.folderStatsCache }
            }
            if (missing.isEmpty()) {
                resortWithCachedFolderSizes(tabId)
                return@launch
            }
            _explorerState.update { cur ->
                cur.copy(loadingFolderStatsPaths = cur.loadingFolderStatsPaths + missing.map { it.path })
            }
            for (dirEntry in missing) {
                val stats = withContext(Dispatchers.IO) {
                    FileRepository.computeFolderStats(File(dirEntry.path)).getOrNull()
                }
                _explorerState.update { cur ->
                    val newCache = if (stats != null) {
                        cur.folderStatsCache + (dirEntry.path to stats)
                    } else {
                        cur.folderStatsCache
                    }
                    val sizeMap = newCache.mapValues { it.value.totalSizeBytes }
                    val updatedTabs = cur.tabs.map { t ->
                        if (t.id == tabId && (t.sortOption == SortOption.SIZE_DESC || t.sortOption == SortOption.SIZE_ASC)) {
                            t.copy(entries = FileRepository.sortEntries(t.entries, t.sortOption, sizeMap))
                        } else {
                            t
                        }
                    }
                    cur.copy(
                        folderStatsCache = newCache,
                        loadingFolderStatsPaths = cur.loadingFolderStatsPaths - dirEntry.path,
                        tabs = updatedTabs
                    )
                }
            }
        }
    }

    private fun resortWithCachedFolderSizes(tabId: String = _explorerState.value.activeTabId) {
        _explorerState.update { cur ->
            val sizeMap = cur.folderStatsCache.mapValues { it.value.totalSizeBytes }
            val updatedTabs = cur.tabs.map { t ->
                if (t.id == tabId) {
                    t.copy(entries = FileRepository.sortEntries(t.entries, t.sortOption, sizeMap))
                } else {
                    t
                }
            }
            cur.copy(tabs = updatedTabs)
        }
    }

    fun toggleShowHidden() {
        val next = !_explorerState.value.showHidden
        prefs.showHiddenFiles = next
        _explorerState.update { state ->
            state.copy(
                showHidden = next,
                tabs = state.tabs.map { it.copy(selectedPaths = emptySet()) }
            )
        }
        reloadVisibleTabs()
    }

    fun setSortOption(
        option: SortOption,
        tabId: String = _explorerState.value.activeTabId
    ) {
        prefs.sortOption = option
        updateTab(tabId) { it.copy(sortOption = option) }
        loadTabDirectory(tabId)
    }

    fun setFilter(
        filter: FileFilter,
        tabId: String = _explorerState.value.activeTabId
    ) {
        updateTab(tabId) { it.copy(filter = filter, selectedPaths = emptySet()) }
        loadTabDirectory(tabId)
    }

    fun toggleViewMode(tabId: String = _explorerState.value.activeTabId) {
        val currentMode = _explorerState.value.tabs.firstOrNull { it.id == tabId }?.viewMode
            ?: ExplorerViewMode.LIST
        val nextMode = if (currentMode == ExplorerViewMode.LIST) {
            ExplorerViewMode.GRID
        } else {
            ExplorerViewMode.LIST
        }
        prefs.explorerViewMode = nextMode
        updateTab(tabId) { it.copy(viewMode = nextMode) }
    }

    fun setSearchVisible(
        visible: Boolean,
        tabId: String = _explorerState.value.activeTabId
    ) {
        val wasNonEmpty = _explorerState.value.tabs.firstOrNull { it.id == tabId }?.searchQuery?.isNotEmpty() == true
        updateTab(tabId) {
            if (!visible) {
                it.copy(isSearchVisible = false, searchQuery = "", isRecursiveSearch = false)
            } else {
                it.copy(isSearchVisible = true)
            }
        }
        if (!visible && wasNonEmpty) {
            loadTabDirectory(tabId)
        }
    }

    fun setSearchQuery(
        query: String,
        tabId: String = _explorerState.value.activeTabId
    ) {
        updateTab(tabId) { it.copy(searchQuery = query) }
        loadTabDirectory(tabId)
    }

    fun toggleRecursiveSearch(tabId: String = _explorerState.value.activeTabId) {
        updateTab(tabId) { it.copy(isRecursiveSearch = !it.isRecursiveSearch) }
        if (_explorerState.value.tabs.firstOrNull { it.id == tabId }?.searchQuery?.isNotBlank() == true) {
            loadTabDirectory(tabId)
        }
    }

    fun toggleSelection(
        path: String,
        tabId: String = _explorerState.value.activeTabId
    ) {
        updateTab(tabId) { tab ->
            val next = if (path in tab.selectedPaths) {
                tab.selectedPaths - path
            } else {
                tab.selectedPaths + path
            }
            tab.copy(selectedPaths = next)
        }
    }

    fun selectAllVisible(tabId: String = _explorerState.value.activeTabId) {
        val isPicker = _explorerState.value.pickerConfig != null
        updateTab(tabId) { tab ->
            val targets = if (isPicker) tab.entries.filter { !it.isDirectory } else tab.entries
            tab.copy(selectedPaths = targets.map { it.path }.toSet())
        }
    }

    fun clearSelection(tabId: String = _explorerState.value.activeTabId) {
        updateTab(tabId) { it.copy(selectedPaths = emptySet()) }
    }

    fun createNewFile(name: String, openAfterCreate: Boolean = true) {
        viewModelScope.launch {
            val dir = File(_explorerState.value.currentDirectory)
            val result = withContext(Dispatchers.IO) {
                FileRepository.createFile(dir, name)
            }
            result.fold(
                onSuccess = { created ->
                    if (created.name.startsWith(".") && !_explorerState.value.showHidden) {
                        prefs.showHiddenFiles = true
                        _explorerState.update { it.copy(showHidden = true) }
                    }
                    reloadVisibleTabs()
                    emitMessage("Создан файл «${created.name}»")
                    if (openAfterCreate) {
                        openFileInEditor(created.absolutePath)
                    }
                },
                onFailure = { emitMessage(it.message ?: "Ошибка создания файла") }
            )
        }
    }

    fun createNewFolder(name: String) {
        createFolderInDirectory(_explorerState.value.currentDirectory, name)
    }

    fun createFolderInDirectory(
        parentPath: String,
        name: String,
        onCreated: ((String) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val dir = File(parentPath)
            val result = withContext(Dispatchers.IO) {
                FileRepository.createDirectory(dir, name)
            }
            result.fold(
                onSuccess = { created ->
                    if (created.name.startsWith(".") && !_explorerState.value.showHidden) {
                        prefs.showHiddenFiles = true
                        _explorerState.update { it.copy(showHidden = true) }
                    }
                    _explorerState.update { it.copy(folderStatsCache = emptyMap()) }
                    reloadVisibleTabs()
                    emitMessage("Создана папка «${created.name}»")
                    onCreated?.invoke(created.absolutePath)
                },
                onFailure = { emitMessage(it.message ?: "Ошибка создания папки") }
            )
        }
    }

    fun renameEntry(path: String, newName: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                FileRepository.renameEntry(File(path), newName)
            }
            result.fold(
                onSuccess = { renamed ->
                    _explorerState.update { state ->
                        state.copy(
                            folderStatsCache = emptyMap(),
                            tabs = state.tabs.map { it.copy(selectedPaths = emptySet()) }
                        )
                    }
                    reloadVisibleTabs()
                    emitMessage("Переименовано в «${renamed.name}»")
                },
                onFailure = { emitMessage(it.message ?: "Ошибка переименования") }
            )
        }
    }

    fun duplicateEntry(path: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                FileRepository.duplicateFile(File(path))
            }
            result.fold(
                onSuccess = { copy ->
                    _explorerState.update { it.copy(folderStatsCache = emptyMap()) }
                    reloadVisibleTabs()
                    emitMessage("Создана копия «${copy.name}»")
                },
                onFailure = { emitMessage(it.message ?: "Ошибка копирования") }
            )
        }
    }

    fun refreshTrashSummary() {
        viewModelScope.launch {
            val items = withContext(Dispatchers.IO) { trashManager.listItems() }
            val totalSize = items.sumOf { it.sizeBytes.coerceAtLeast(0L) }
            _explorerState.update {
                it.copy(trashCount = items.size, trashSizeBytes = totalSize)
            }
            if (_trashState.value != null) {
                _trashState.value = items
            }
        }
    }

    fun openTrash() {
        viewModelScope.launch {
            val items = withContext(Dispatchers.IO) { trashManager.listItems() }
            _explorerState.update {
                it.copy(
                    trashCount = items.size,
                    trashSizeBytes = items.sumOf { entry -> entry.sizeBytes.coerceAtLeast(0L) }
                )
            }
            _trashState.value = items
        }
    }

    fun closeTrash() {
        _trashState.value = null
    }

    fun restoreTrashItems(itemIds: Collection<String>) {
        if (itemIds.isEmpty()) return
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                trashManager.restoreItems(itemIds)
            }
            result.fold(
                onSuccess = { count ->
                    _explorerState.update { it.copy(folderStatsCache = emptyMap()) }
                    refreshTrashSummary()
                    reloadVisibleTabs()
                    emitMessage("Восстановлено из корзины: $count")
                },
                onFailure = { emitMessage(it.message ?: "Ошибка восстановления") }
            )
        }
    }

    fun deleteTrashPermanently(itemIds: Collection<String>) {
        if (itemIds.isEmpty()) return
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                trashManager.deletePermanently(itemIds)
            }
            result.fold(
                onSuccess = { count ->
                    refreshTrashSummary()
                    emitMessage("Удалено навсегда: $count")
                },
                onFailure = { emitMessage(it.message ?: "Ошибка удаления") }
            )
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                trashManager.emptyTrash()
            }
            result.fold(
                onSuccess = { count ->
                    refreshTrashSummary()
                    emitMessage("Корзина очищена ($count)")
                },
                onFailure = { emitMessage(it.message ?: "Ошибка очистки корзины") }
            )
        }
    }

    fun movePathsToTrash(paths: Collection<String>) {
        if (paths.isEmpty()) return
        viewModelScope.launch {
            val files = paths.map { File(it) }
            val result = withContext(Dispatchers.IO) {
                trashManager.moveToTrash(files)
            }
            result.fold(
                onSuccess = { count ->
                    _explorerState.update { state ->
                        state.copy(
                            folderStatsCache = emptyMap(),
                            tabs = state.tabs.map { it.copy(selectedPaths = emptySet()) }
                        )
                    }
                    refreshTrashSummary()
                    reloadVisibleTabs()
                    emitMessage("Перемещено в корзину: $count")
                },
                onFailure = { emitMessage(it.message ?: "Не удалось переместить в корзину") }
            )
        }
    }

    fun deletePaths(paths: Collection<String>) {
        if (paths.isEmpty()) return
        viewModelScope.launch {
            val files = paths.map { File(it) }
            val result = withContext(Dispatchers.IO) {
                FileRepository.deleteEntries(files)
            }
            result.fold(
                onSuccess = { count ->
                    _explorerState.update { state ->
                        state.copy(
                            folderStatsCache = emptyMap(),
                            tabs = state.tabs.map { it.copy(selectedPaths = emptySet()) }
                        )
                    }
                    reloadVisibleTabs()
                    emitMessage("Удалено навсегда: $count")
                },
                onFailure = { emitMessage(it.message ?: "Ошибка удаления") }
            )
        }
    }

    fun copyToClipboard(
        paths: Collection<String>,
        operation: ClipboardOperation,
        tabId: String = _explorerState.value.activeTabId
    ) {
        if (paths.isEmpty()) return
        val tab = _explorerState.value.tabs.firstOrNull { it.id == tabId }
        val wasSearching = tab != null && (tab.searchQuery.isNotEmpty() || tab.isRecursiveSearch)
        _explorerState.update { state ->
            state.copy(
                clipboard = FileClipboard(paths.toList(), operation),
                showPasteDestinationDialog = false,
                tabs = state.tabs.map { t ->
                    if (t.id == tabId) {
                        t.copy(
                            selectedPaths = emptySet(),
                            searchQuery = "",
                            isSearchVisible = false,
                            isRecursiveSearch = false
                        )
                    } else {
                        t.copy(selectedPaths = emptySet())
                    }
                }
            )
        }
        if (wasSearching) {
            loadTabDirectory(tabId)
        }
        val label = if (operation == ClipboardOperation.COPY) "Скопировано" else "К перемещению"
        emitMessage("$label: ${paths.size}. Откройте нужную папку или вкладку и нажмите «Вставить».")
    }

    fun openPasteDestinationDialog() {
        if (_explorerState.value.clipboard == null) return
        _explorerState.update { it.copy(showPasteDestinationDialog = true) }
    }

    fun dismissPasteDestinationDialog() {
        _explorerState.update { it.copy(showPasteDestinationDialog = false) }
    }

    fun clearClipboard() {
        pendingPasteBatch = null
        _explorerState.update {
            it.copy(
                clipboard = null,
                showPasteDestinationDialog = false,
                pasteConflict = null,
                isPasting = false
            )
        }
    }

    fun pasteClipboard(targetDirectoryPath: String? = null) {
        val state = _explorerState.value
        val clip = state.clipboard ?: return
        if (state.isPasting) return
        val rawDest = targetDirectoryPath ?: state.activeTab.currentDirectory
        if (rawDest == StorageHelper.STORAGE_ROOTS_VIRTUAL_PATH) {
            emitMessage("Откройте накопитель или папку для вставки")
            return
        }
        val destDir = File(rawDest)
        if (!destDir.exists() || !destDir.isDirectory || !destDir.canWrite()) {
            emitMessage("Нет прав на запись в выбранную папку")
            return
        }

        val batch = PendingPasteBatch(
            remainingSources = clip.sourcePaths.toMutableList(),
            destinationDir = destDir,
            operation = clip.operation
        )
        pendingPasteBatch = batch
        _explorerState.update {
            it.copy(
                isPasting = true,
                showPasteDestinationDialog = false,
                pasteConflict = null
            )
        }
        continuePendingPasteBatch()
    }

    fun resolvePasteConflict(resolution: ConflictResolution, applyToAll: Boolean) {
        val batch = pendingPasteBatch ?: return
        if (batch.remainingSources.isEmpty()) return
        if (applyToAll) {
            batch.applyToAll = resolution
        }
        val sourcePath = batch.remainingSources.removeAt(0)
        _explorerState.update { it.copy(pasteConflict = null, isPasting = true) }

        viewModelScope.launch {
            val outcomeResult = withContext(Dispatchers.IO) {
                FileRepository.copyOrMoveSingle(
                    source = File(sourcePath),
                    destinationDir = batch.destinationDir,
                    operation = batch.operation,
                    conflictResolution = resolution
                )
            }
            outcomeResult.fold(
                onSuccess = { outcome ->
                    if (outcome == FileRepository.CopyMoveOutcome.SKIPPED) {
                        batch.skippedCount++
                    } else {
                        batch.processedCount++
                    }
                    continuePendingPasteBatch()
                },
                onFailure = { err ->
                    finishPasteBatchWithError(err.message ?: "Ошибка вставки")
                }
            )
        }
    }

    fun cancelPasteConflict() {
        pendingPasteBatch = null
        _explorerState.update {
            it.copy(
                pasteConflict = null,
                clipboard = null,
                isPasting = false,
                showPasteDestinationDialog = false,
                folderStatsCache = emptyMap()
            )
        }
        reloadVisibleTabs()
        emitMessage("Операция вставки отменена")
    }

    private fun continuePendingPasteBatch() {
        val batch = pendingPasteBatch ?: return
        viewModelScope.launch {
            val stepResult = withContext(Dispatchers.IO) {
                runCatching {
                    val destCanonical = batch.destinationDir.canonicalPath
                    while (batch.remainingSources.isNotEmpty()) {
                        val srcPath = batch.remainingSources.first()
                        val srcFile = File(srcPath)
                        if (!srcFile.exists()) {
                            throw java.io.IOException("Источник не найден: ${srcFile.name}")
                        }
                        val srcCanonical = srcFile.canonicalPath
                        if (srcFile.isDirectory &&
                            (destCanonical == srcCanonical || destCanonical.startsWith("$srcCanonical${File.separator}"))
                        ) {
                            throw java.io.IOException("Нельзя ${if (batch.operation == ClipboardOperation.COPY) "копировать" else "переместить"} папку «${srcFile.name}» внутрь самой себя")
                        }

                        val rawTarget = File(batch.destinationDir, srcFile.name)
                        val sameParentMove = batch.operation == ClipboardOperation.MOVE &&
                            srcFile.parentFile?.canonicalPath == destCanonical

                        if (rawTarget.exists() && !sameParentMove) {
                            val policy = batch.applyToAll
                            if (policy == null) {
                                return@runCatching PasteConflictPrompt(
                                    source = FileRepository.toFileEntry(srcFile),
                                    existingTarget = FileRepository.toFileEntry(rawTarget),
                                    operation = batch.operation,
                                    remainingCount = (batch.remainingSources.size - 1).coerceAtLeast(0)
                                )
                            } else {
                                batch.remainingSources.removeAt(0)
                                val out = FileRepository.copyOrMoveSingle(
                                    source = srcFile,
                                    destinationDir = batch.destinationDir,
                                    operation = batch.operation,
                                    conflictResolution = policy
                                ).getOrThrow()
                                if (out == FileRepository.CopyMoveOutcome.SKIPPED) {
                                    batch.skippedCount++
                                } else {
                                    batch.processedCount++
                                }
                            }
                        } else if (sameParentMove) {
                            batch.remainingSources.removeAt(0)
                            batch.skippedCount++
                        } else {
                            batch.remainingSources.removeAt(0)
                            val out = FileRepository.copyOrMoveSingle(
                                source = srcFile,
                                destinationDir = batch.destinationDir,
                                operation = batch.operation,
                                conflictResolution = ConflictResolution.KEEP_BOTH
                            ).getOrThrow()
                            if (out == FileRepository.CopyMoveOutcome.SKIPPED) {
                                batch.skippedCount++
                            } else {
                                batch.processedCount++
                            }
                        }
                    }
                    null
                }
            }

            stepResult.fold(
                onSuccess = { conflict ->
                    if (conflict != null) {
                        _explorerState.update { it.copy(pasteConflict = conflict, isPasting = false) }
                    } else {
                        pendingPasteBatch = null
                        _explorerState.update {
                            it.copy(
                                clipboard = null,
                                showPasteDestinationDialog = false,
                                pasteConflict = null,
                                isPasting = false,
                                folderStatsCache = emptyMap()
                            )
                        }
                        reloadVisibleTabs()
                        val destName = batch.destinationDir.name.ifBlank { batch.destinationDir.absolutePath }
                        val actionText = if (batch.operation == ClipboardOperation.COPY) "Скопировано" else "Перемещено"
                        val msg = buildString {
                            if (batch.processedCount > 0) {
                                append("$actionText в «$destName»: ${batch.processedCount}")
                            } else {
                                append("Операция завершена")
                            }
                            if (batch.skippedCount > 0) {
                                append(" (пропущено: ${batch.skippedCount})")
                            }
                        }
                        emitMessage(msg)
                    }
                },
                onFailure = { err ->
                    finishPasteBatchWithError(err.message ?: "Ошибка вставки")
                }
            )
        }
    }

    private fun finishPasteBatchWithError(message: String) {
        pendingPasteBatch = null
        _explorerState.update {
            it.copy(
                isPasting = false,
                pasteConflict = null,
                folderStatsCache = emptyMap()
            )
        }
        reloadVisibleTabs()
        emitMessage(message)
    }

    fun toggleCurrentDirectoryBookmark(tabId: String = _explorerState.value.activeTabId) {
        val tab = _explorerState.value.tabs.firstOrNull { it.id == tabId } ?: return
        if (tab.isStorageRootsView) return
        toggleBookmark(path = tab.currentDirectory, isDirectory = true)
    }

    fun toggleBookmark(
        path: String,
        customName: String? = null,
        isDirectory: Boolean? = null
    ) {
        val existing = _explorerState.value.bookmarks
        val alreadyExists = existing.any { it.path == path }
        val updated = if (alreadyExists) {
            existing.filterNot { it.path == path }
        } else {
            val file = File(path)
            val resolvedName = customName?.trim()?.takeIf { it.isNotEmpty() }
                ?: file.name.ifBlank { path }
            val resolvedIsDir = isDirectory ?: file.isDirectory
            existing + BookmarkItem(name = resolvedName, path = path, isDirectory = resolvedIsDir)
        }
        prefs.saveBookmarks(updated)
        _explorerState.update { it.copy(bookmarks = updated) }
        val label = File(path).name.ifBlank { path }
        emitMessage(if (alreadyExists) "Убрано из закладок: «$label»" else "Добавлено в закладки: «$label»")
    }

    fun renameBookmark(path: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        val updated = _explorerState.value.bookmarks.map {
            if (it.path == path) it.copy(name = trimmed) else it
        }
        prefs.saveBookmarks(updated)
        _explorerState.update { it.copy(bookmarks = updated) }
        emitMessage("Закладка переименована в «$trimmed»")
    }

    fun removeBookmark(path: String) {
        val updated = _explorerState.value.bookmarks.filterNot { it.path == path }
        prefs.saveBookmarks(updated)
        _explorerState.update { it.copy(bookmarks = updated) }
    }

    fun clearRecentFiles() {
        prefs.clearRecentFiles()
        _explorerState.update { it.copy(recentFiles = emptyList()) }
    }

    fun openBookmarkOrPath(path: String, tabId: String = _explorerState.value.activeTabId) {
        val file = File(path)
        if (!file.exists()) {
            emitMessage("Объект больше не существует")
            return
        }
        if (file.isDirectory) {
            openDirectory(file.absolutePath, tabId)
            return
        }
        val entry = FileRepository.toFileEntry(file)
        if (entry.isImage) {
            openImageViewer(entry.path, listOf(entry))
        } else if (entry.isArchive && !entry.isApk) {
            openArchiveViewer(entry.path)
        } else {
            openFileInEditor(entry.path)
        }
    }

    fun onEntryClick(
        entry: FileEntry,
        tabId: String = _explorerState.value.activeTabId
    ) {
        val state = _explorerState.value
        val tab = state.tabs.firstOrNull { it.id == tabId } ?: state.activeTab
        if (tabId != state.activeTabId) {
            _explorerState.update { it.copy(activeTabId = tabId) }
        }

        val picker = state.pickerConfig
        if (picker != null) {
            if (entry.isDirectory) {
                openDirectory(entry.path, tabId)
                return
            }
            if (picker.allowMultiple && tab.selectedPaths.isNotEmpty()) {
                toggleSelection(entry.path, tabId)
            } else {
                _actionEvents.tryEmit(UiActionEvent.ReturnPickedFiles(listOf(entry.path)))
            }
            return
        }

        if (tab.selectedPaths.isNotEmpty()) {
            toggleSelection(entry.path, tabId)
            return
        }
        if (entry.isDirectory) {
            openDirectory(entry.path, tabId)
            return
        }
        if (entry.isImage) {
            openImageViewer(entry.path, tab.entries)
            return
        }
        val isLarge = entry.sizeBytes > FileRepository.MAX_RECOMMENDED_TEXT_BYTES
        val isBinary = !entry.isLikelyText
        if (isBinary || isLarge) {
            _explorerState.update {
                it.copy(
                    pendingOpenConfirm = PendingOpenConfirm(
                        entry = entry,
                        isBinaryWarning = isBinary,
                        isLargeWarning = isLarge
                    )
                )
            }
        } else {
            openFileInEditor(entry.path)
        }
    }

    fun openImageViewer(path: String, siblingEntries: List<FileEntry>) {
        val imageList = siblingEntries.filter { !it.isDirectory && it.isImage }.map { it.path }
        val resolved = if (path in imageList) imageList else listOf(path)
        val idx = resolved.indexOf(path).coerceAtLeast(0)
        prefs.recordRecentFile(File(path).name, path)
        _explorerState.update { it.copy(recentFiles = prefs.getRecentFiles(), pendingOpenConfirm = null) }
        _imageViewerState.value = ImageViewerUiState(
            imagePaths = resolved,
            currentIndex = idx
        )
    }

    fun selectImageViewerIndex(index: Int) {
        _imageViewerState.update { cur ->
            if (cur == null || index !in cur.imagePaths.indices) cur
            else cur.copy(currentIndex = index)
        }
    }

    fun closeImageViewer() {
        _imageViewerState.value = null
    }

    fun deleteImageInViewer(path: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                trashManager.moveToTrash(listOf(File(path)))
            }
            result.fold(
                onSuccess = {
                    val cur = _imageViewerState.value
                    if (cur != null) {
                        val remaining = cur.imagePaths.filterNot { it == path }
                        if (remaining.isEmpty()) {
                            _imageViewerState.value = null
                        } else {
                            _imageViewerState.value = ImageViewerUiState(
                                imagePaths = remaining,
                                currentIndex = cur.currentIndex.coerceIn(0, remaining.lastIndex)
                            )
                        }
                    }
                    _explorerState.update { it.copy(folderStatsCache = emptyMap()) }
                    refreshTrashSummary()
                    reloadVisibleTabs()
                    emitMessage("В корзине: ${File(path).name}")
                },
                onFailure = { emitMessage(it.message ?: "Ошибка удаления") }
            )
        }
    }

    fun dismissOpenConfirm() {
        _explorerState.update { it.copy(pendingOpenConfirm = null) }
    }

    fun confirmPendingOpen() {
        val entry = _explorerState.value.pendingOpenConfirm?.entry ?: return
        _explorerState.update { it.copy(pendingOpenConfirm = null) }
        openFileInEditor(entry.path)
    }

    fun openFileInEditor(path: String, forcedEncoding: TextEncoding? = null) {
        viewModelScope.launch {
            val file = File(path)
            val result = withContext(Dispatchers.IO) {
                FileRepository.readTextFile(file, forcedEncoding)
            }
            result.fold(
                onSuccess = { loaded ->
                    undoManager.reset(loaded.text)
                    prefs.recordRecentFile(loaded.name, loaded.path)
                    _explorerState.update { it.copy(recentFiles = prefs.getRecentFiles()) }
                    _editorState.value = buildEditorState(
                        filePath = loaded.path,
                        externalUri = null,
                        fileName = loaded.name,
                        isHidden = loaded.isHidden,
                        canWrite = loaded.canWrite,
                        text = loaded.text,
                        encoding = loaded.encoding,
                        lineEnding = loaded.lineEnding
                    )
                },
                onFailure = { emitMessage(it.message ?: "Не удалось открыть файл") }
            )
        }
    }

    fun openExternalUri(uri: Uri) {
        if (uri.scheme == "file" && uri.path != null) {
            openFileInEditor(uri.path!!)
            return
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                StorageHelper.readUriAsText(getApplication(), uri)
            }
            result.fold(
                onSuccess = { (displayName, decoded) ->
                    undoManager.reset(decoded.text)
                    _editorState.value = buildEditorState(
                        filePath = null,
                        externalUri = uri,
                        fileName = displayName,
                        isHidden = displayName.startsWith("."),
                        canWrite = true,
                        text = decoded.text,
                        encoding = decoded.encoding,
                        lineEnding = decoded.lineEnding
                    )
                },
                onFailure = { emitMessage(it.message ?: "Не удалось открыть внешний файл") }
            )
        }
    }

    private fun buildEditorState(
        filePath: String?,
        externalUri: Uri?,
        fileName: String,
        isHidden: Boolean,
        canWrite: Boolean,
        text: String,
        encoding: TextEncoding,
        lineEnding: LineEnding
    ): EditorUiState {
        return EditorUiState(
            filePath = filePath,
            externalUri = externalUri,
            fileName = fileName,
            isHidden = isHidden,
            canWrite = canWrite,
            isScript = FileTypeDetector.isScriptName(fileName) || text.startsWith("#!"),
            value = TextFieldValue(text, TextRange(0)),
            originalText = text,
            originalEncoding = encoding,
            originalLineEnding = lineEnding,
            encoding = encoding,
            lineEnding = lineEnding,
            canUndo = undoManager.canUndo,
            canRedo = undoManager.canRedo,
            fontSizeSp = prefs.editorFontSizeSp,
            monospace = prefs.editorMonospace,
            wordWrap = prefs.editorWordWrap,
            showLineNumbers = prefs.editorLineNumbers,
            showSymbolBar = prefs.editorShowSymbolBar,
            cursorPosition = CursorPosition(1, 1),
            stats = TextEditorHelper.computeStats(text)
        )
    }

    fun onEditorValueChange(newValue: TextFieldValue) {
        val current = _editorState.value ?: return
        val textChanged = newValue.text != current.value.text
        if (textChanged) {
            undoManager.recordChange(
                newText = newValue.text,
                selectionStart = newValue.selection.start,
                selectionEnd = newValue.selection.end
            )
        }
        val cursorOffset = newValue.selection.end
        val cursorPos = TextEditorHelper.computeCursorPosition(newValue.text, cursorOffset)
        val stats = if (textChanged) TextEditorHelper.computeStats(newValue.text) else current.stats
        val matches = if (current.showFindBar && textChanged && current.findQuery.isNotEmpty()) {
            TextEditorHelper.findMatches(newValue.text, current.findQuery, current.matchCase)
        } else {
            current.matches
        }
        val activeIndex = if (matches.isEmpty()) -1 else current.activeMatchIndex.coerceIn(0, matches.lastIndex)

        _editorState.value = current.copy(
            value = newValue,
            canUndo = undoManager.canUndo,
            canRedo = undoManager.canRedo,
            cursorPosition = cursorPos,
            stats = stats,
            matches = matches,
            activeMatchIndex = activeIndex
        )
    }

    fun undo() {
        val current = _editorState.value ?: return
        val snapshot = undoManager.undo() ?: return
        applySnapshot(current, snapshot)
    }

    fun redo() {
        val current = _editorState.value ?: return
        val snapshot = undoManager.redo() ?: return
        applySnapshot(current, snapshot)
    }

    private fun applySnapshot(
        current: EditorUiState,
        snapshot: com.textexplorer.app.ui.editor.EditorSnapshot
    ) {
        val selection = TextRange(snapshot.selectionStart, snapshot.selectionEnd)
        val cursorPos = TextEditorHelper.computeCursorPosition(snapshot.text, selection.end)
        val matches = if (current.showFindBar && current.findQuery.isNotEmpty()) {
            TextEditorHelper.findMatches(snapshot.text, current.findQuery, current.matchCase)
        } else {
            current.matches
        }
        _editorState.value = current.copy(
            value = TextFieldValue(snapshot.text, selection),
            canUndo = undoManager.canUndo,
            canRedo = undoManager.canRedo,
            cursorPosition = cursorPos,
            stats = TextEditorHelper.computeStats(snapshot.text),
            matches = matches,
            activeMatchIndex = if (matches.isEmpty()) -1 else 0
        )
    }

    fun insertSnippet(snippet: String) {
        val current = _editorState.value ?: return
        val text = current.value.text
        val start = current.value.selection.min.coerceIn(0, text.length)
        val end = current.value.selection.max.coerceIn(start, text.length)
        val updated = buildString {
            append(text, 0, start)
            append(snippet)
            append(text, end, text.length)
        }
        val newCursor = start + snippet.length
        undoManager.recordChange(updated, newCursor, newCursor, forceNewStep = true)
        val newValue = TextFieldValue(updated, TextRange(newCursor))
        _editorState.value = current.copy(
            value = newValue,
            canUndo = undoManager.canUndo,
            canRedo = undoManager.canRedo,
            cursorPosition = TextEditorHelper.computeCursorPosition(updated, newCursor),
            stats = TextEditorHelper.computeStats(updated)
        )
    }

    fun saveEditorFile() {
        val current = _editorState.value ?: return
        viewModelScope.launch {
            _editorState.update { it?.copy(isSaving = true) }
            val result = withContext(Dispatchers.IO) {
                when {
                    current.filePath != null -> {
                        FileRepository.writeTextFile(
                            file = File(current.filePath),
                            content = current.value.text,
                            encoding = current.encoding,
                            lineEnding = current.lineEnding
                        )
                    }
                    current.externalUri != null -> {
                        StorageHelper.writeTextToUri(
                            context = getApplication(),
                            uri = current.externalUri,
                            content = current.value.text,
                            encoding = current.encoding,
                            lineEnding = current.lineEnding
                        )
                    }
                    else -> Result.failure(IllegalStateException("Не указан путь для сохранения"))
                }
            }
            result.fold(
                onSuccess = {
                    _editorState.update { state ->
                        state?.copy(
                            isSaving = false,
                            originalText = state.value.text,
                            originalEncoding = state.encoding,
                            originalLineEnding = state.lineEnding
                        )
                    }
                    loadCurrentDirectory()
                    emitMessage("Сохранено: ${current.fileName}")
                },
                onFailure = { err ->
                    _editorState.update { it?.copy(isSaving = false) }
                    emitMessage(err.message ?: "Ошибка сохранения")
                }
            )
        }
    }

    fun saveEditorFileAs(newFileName: String) {
        val current = _editorState.value ?: return
        val validationError = FileRepository.validateEntryName(newFileName)
        if (validationError != null) {
            emitMessage(validationError)
            return
        }
        val trimmed = newFileName.trim()
        val parentDir = current.filePath?.let { File(it).parentFile }
            ?: File(_explorerState.value.currentDirectory)
        val target = File(parentDir, trimmed)

        viewModelScope.launch {
            _editorState.update { it?.copy(isSaving = true) }
            val result = withContext(Dispatchers.IO) {
                FileRepository.writeTextFile(
                    file = target,
                    content = current.value.text,
                    encoding = current.encoding,
                    lineEnding = current.lineEnding
                )
            }
            result.fold(
                onSuccess = {
                    prefs.recordRecentFile(target.name, target.absolutePath)
                    _explorerState.update { it.copy(recentFiles = prefs.getRecentFiles()) }
                    _editorState.update { state ->
                        state?.copy(
                            filePath = target.absolutePath,
                            externalUri = null,
                            fileName = target.name,
                            isHidden = target.name.startsWith("."),
                            canWrite = true,
                            isScript = FileTypeDetector.isScriptName(target.name) || state.value.text.startsWith("#!"),
                            isSaving = false,
                            originalText = state.value.text,
                            originalEncoding = state.encoding,
                            originalLineEnding = state.lineEnding
                        )
                    }
                    loadCurrentDirectory()
                    emitMessage("Сохранено как «${target.name}»")
                },
                onFailure = { err ->
                    _editorState.update { it?.copy(isSaving = false) }
                    emitMessage(err.message ?: "Ошибка сохранения")
                }
            )
        }
    }

    fun reloadEditorWithEncoding(encoding: TextEncoding) {
        val current = _editorState.value ?: return
        if (current.filePath != null) {
            openFileInEditor(current.filePath, forcedEncoding = encoding)
        } else if (current.externalUri != null) {
            viewModelScope.launch {
                val result = withContext(Dispatchers.IO) {
                    StorageHelper.readUriAsText(getApplication(), current.externalUri, encoding)
                }
                result.fold(
                    onSuccess = { (_, decoded) ->
                        undoManager.reset(decoded.text)
                        _editorState.update { state ->
                            state?.copy(
                                value = TextFieldValue(decoded.text, TextRange(0)),
                                originalText = decoded.text,
                                originalEncoding = decoded.encoding,
                                originalLineEnding = decoded.lineEnding,
                                encoding = decoded.encoding,
                                lineEnding = decoded.lineEnding,
                                canUndo = false,
                                canRedo = false,
                                cursorPosition = CursorPosition(1, 1),
                                stats = TextEditorHelper.computeStats(decoded.text)
                            )
                        }
                    },
                    onFailure = { emitMessage(it.message ?: "Ошибка смены кодировки") }
                )
            }
        }
    }

    fun setTargetEncoding(encoding: TextEncoding) {
        _editorState.update { it?.copy(encoding = encoding) }
    }

    fun setTargetLineEnding(lineEnding: LineEnding) {
        _editorState.update { it?.copy(lineEnding = lineEnding) }
    }

    fun adjustFontSize(deltaSp: Float) {
        val current = _editorState.value ?: return
        val updated = (current.fontSizeSp + deltaSp).coerceIn(11f, 24f)
        prefs.editorFontSizeSp = updated
        _editorState.value = current.copy(fontSizeSp = updated)
    }

    fun toggleMonospace() {
        val current = _editorState.value ?: return
        val next = !current.monospace
        prefs.editorMonospace = next
        _editorState.value = current.copy(monospace = next)
    }

    fun toggleWordWrap() {
        val current = _editorState.value ?: return
        val next = !current.wordWrap
        prefs.editorWordWrap = next
        _editorState.value = current.copy(wordWrap = next)
    }

    fun toggleLineNumbers() {
        val current = _editorState.value ?: return
        val next = !current.showLineNumbers
        prefs.editorLineNumbers = next
        _editorState.value = current.copy(showLineNumbers = next)
    }

    fun toggleSymbolBar() {
        val current = _editorState.value ?: return
        val next = !current.showSymbolBar
        prefs.editorShowSymbolBar = next
        _editorState.value = current.copy(showSymbolBar = next)
    }

    fun toggleFindBar() {
        val current = _editorState.value ?: return
        val next = !current.showFindBar
        val matches = if (next && current.findQuery.isNotEmpty()) {
            TextEditorHelper.findMatches(current.value.text, current.findQuery, current.matchCase)
        } else {
            emptyList()
        }
        _editorState.value = current.copy(
            showFindBar = next,
            matches = matches,
            activeMatchIndex = if (matches.isEmpty()) -1 else 0
        )
    }

    fun onFindQueryChange(query: String) {
        val current = _editorState.value ?: return
        val matches = TextEditorHelper.findMatches(current.value.text, query, current.matchCase)
        val updatedState = current.copy(
            findQuery = query,
            matches = matches,
            activeMatchIndex = if (matches.isEmpty()) -1 else 0
        )
        _editorState.value = if (matches.isNotEmpty()) {
            selectMatch(updatedState, 0)
        } else {
            updatedState
        }
    }

    fun onReplaceQueryChange(query: String) {
        _editorState.update { it?.copy(replaceQuery = query) }
    }

    fun toggleMatchCase() {
        val current = _editorState.value ?: return
        val nextMatchCase = !current.matchCase
        val matches = TextEditorHelper.findMatches(current.value.text, current.findQuery, nextMatchCase)
        val updatedState = current.copy(
            matchCase = nextMatchCase,
            matches = matches,
            activeMatchIndex = if (matches.isEmpty()) -1 else 0
        )
        _editorState.value = if (matches.isNotEmpty()) {
            selectMatch(updatedState, 0)
        } else {
            updatedState
        }
    }

    fun nextMatch() {
        val current = _editorState.value ?: return
        if (current.matches.isEmpty()) return
        val next = (current.activeMatchIndex + 1) % current.matches.size
        _editorState.value = selectMatch(current, next)
    }

    fun prevMatch() {
        val current = _editorState.value ?: return
        if (current.matches.isEmpty()) return
        val prev = if (current.activeMatchIndex <= 0) current.matches.lastIndex else current.activeMatchIndex - 1
        _editorState.value = selectMatch(current, prev)
    }

    fun replaceCurrentMatch() {
        val current = _editorState.value ?: return
        val idx = current.activeMatchIndex
        if (idx !in current.matches.indices) return
        val targetRange = current.matches[idx]
        val (newText, newCursor) = TextEditorHelper.replaceRange(
            current.value.text,
            targetRange,
            current.replaceQuery
        )
        undoManager.recordChange(newText, newCursor, newCursor, forceNewStep = true)
        val matches = TextEditorHelper.findMatches(newText, current.findQuery, current.matchCase)
        val nextIdx = if (matches.isEmpty()) -1 else idx.coerceIn(0, matches.lastIndex)
        val base = current.copy(
            value = TextFieldValue(newText, TextRange(newCursor)),
            canUndo = undoManager.canUndo,
            canRedo = undoManager.canRedo,
            cursorPosition = TextEditorHelper.computeCursorPosition(newText, newCursor),
            stats = TextEditorHelper.computeStats(newText),
            matches = matches,
            activeMatchIndex = nextIdx
        )
        _editorState.value = if (nextIdx >= 0) selectMatch(base, nextIdx) else base
    }

    fun replaceAllMatches() {
        val current = _editorState.value ?: return
        if (current.findQuery.isEmpty()) return
        val (newText, count) = TextEditorHelper.replaceAll(
            current.value.text,
            current.findQuery,
            current.replaceQuery,
            current.matchCase
        )
        if (count == 0) {
            emitMessage("Совпадений не найдено")
            return
        }
        val cursor = current.value.selection.start.coerceIn(0, newText.length)
        undoManager.recordChange(newText, cursor, cursor, forceNewStep = true)
        _editorState.value = current.copy(
            value = TextFieldValue(newText, TextRange(cursor)),
            canUndo = undoManager.canUndo,
            canRedo = undoManager.canRedo,
            cursorPosition = TextEditorHelper.computeCursorPosition(newText, cursor),
            stats = TextEditorHelper.computeStats(newText),
            matches = emptyList(),
            activeMatchIndex = -1
        )
        emitMessage("Заменено совпадений: $count")
    }

    private fun selectMatch(state: EditorUiState, matchIndex: Int): EditorUiState {
        val range = state.matches[matchIndex]
        val sel = TextRange(range.first, range.last + 1)
        return state.copy(
            value = state.value.copy(selection = sel),
            activeMatchIndex = matchIndex,
            cursorPosition = TextEditorHelper.computeCursorPosition(state.value.text, sel.end)
        )
    }

    fun goToLine(lineNumber: Int) {
        val current = _editorState.value ?: return
        val offset = TextEditorHelper.computeOffsetForLine(current.value.text, lineNumber)
        _editorState.value = current.copy(
            value = current.value.copy(selection = TextRange(offset)),
            cursorPosition = TextEditorHelper.computeCursorPosition(current.value.text, offset)
        )
    }

    fun requestCloseEditor() {
        val current = _editorState.value ?: return
        if (current.isDirty) {
            _editorState.value = current.copy(showDiscardDialog = true)
        } else {
            _editorState.value = null
        }
    }

    fun dismissDiscardDialog() {
        _editorState.update { it?.copy(showDiscardDialog = false) }
    }

    fun discardAndCloseEditor() {
        _editorState.value = null
    }

    fun saveAndCloseEditor() {
        val current = _editorState.value ?: return
        viewModelScope.launch {
            _editorState.update { it?.copy(isSaving = true, showDiscardDialog = false) }
            val result = withContext(Dispatchers.IO) {
                when {
                    current.filePath != null -> FileRepository.writeTextFile(
                        File(current.filePath),
                        current.value.text,
                        current.encoding,
                        current.lineEnding
                    )
                    current.externalUri != null -> StorageHelper.writeTextToUri(
                        getApplication(),
                        current.externalUri,
                        current.value.text,
                        current.encoding,
                        current.lineEnding
                    )
                    else -> Result.failure(IllegalStateException("Не указан путь"))
                }
            }
            result.fold(
                onSuccess = {
                    _editorState.value = null
                    loadCurrentDirectory()
                    emitMessage("Сохранено: ${current.fileName}")
                },
                onFailure = { err ->
                    _editorState.update { it?.copy(isSaving = false) }
                    emitMessage(err.message ?: "Ошибка сохранения")
                }
            )
        }
    }

    private fun emitMessage(message: String) {
        _events.tryEmit(message)
    }

    // --- System Open & APK Install ---

    fun openFileWithSystem(path: String, forceChooser: Boolean = false) {
        _explorerState.update { it.copy(pendingOpenConfirm = null) }
        val file = File(path)
        if (!file.exists()) {
            emitMessage("Файл не найден: ${file.name}")
            return
        }
        StorageHelper.openWithSystemApp(getApplication(), file, forceChooser)
            .onFailure { emitMessage(it.message ?: "Нет подходящего приложения для открытия") }
    }

    fun installApkFile(path: String) {
        _explorerState.update { it.copy(pendingOpenConfirm = null) }
        val file = File(path)
        if (!file.exists()) {
            emitMessage("APK не найден: ${file.name}")
            return
        }
        StorageHelper.installApk(getApplication(), file).fold(
            onSuccess = { result ->
                if (result == StorageHelper.InstallApkResult.NEEDS_PERMISSION) {
                    pendingApkInstallPath = path
                    emitMessage("Разрешите установку из этого источника")
                    _actionEvents.tryEmit(UiActionEvent.RequestUnknownAppSourcesPermission)
                } else {
                    pendingApkInstallPath = null
                }
            },
            onFailure = { err ->
                pendingApkInstallPath = null
                emitMessage(err.message ?: "Не удалось запустить установщик APK")
            }
        )
    }

    private fun retryPendingApkInstallIfAllowed() {
        val pendingPath = pendingApkInstallPath ?: return
        if (StorageHelper.canInstallPackages(getApplication())) {
            pendingApkInstallPath = null
            installApkFile(pendingPath)
        }
    }

    // --- Termux Integration ---

    fun openDirectoryInTermux(dirPath: String) {
        val dir = File(dirPath)
        if (!dir.exists() || !dir.isDirectory) {
            emitMessage("Папка недоступна")
            return
        }
        handleTermuxLaunch(
            action = PendingTermuxAction.OpenDirectory(dir.absolutePath),
            result = TermuxHelper.openDirectoryInTermux(getApplication(), dir)
        )
    }

    fun runScriptInTermux(scriptPath: String, saveIfEditorDirty: Boolean = false) {
        if (saveIfEditorDirty) {
            saveEditorSyncIfNeeded(scriptPath) {
                launchScriptInTermuxInternal(scriptPath)
            }
        } else {
            launchScriptInTermuxInternal(scriptPath)
        }
    }

    private fun launchScriptInTermuxInternal(scriptPath: String) {
        val file = File(scriptPath)
        if (!file.exists()) {
            emitMessage("Скрипт не найден")
            return
        }
        handleTermuxLaunch(
            action = PendingTermuxAction.RunScript(file.absolutePath),
            result = TermuxHelper.runScriptInTermux(getApplication(), file)
        )
    }

    private fun handleTermuxLaunch(action: PendingTermuxAction, result: TermuxLaunchResult) {
        when (result) {
            TermuxLaunchResult.Launched -> {
                pendingTermuxAction = null
                emitMessage("Запущено в Termux")
            }
            TermuxLaunchResult.NotInstalled -> {
                pendingTermuxAction = null
                emitMessage("Termux не установлен на устройстве")
            }
            TermuxLaunchResult.NeedsPermission -> {
                pendingTermuxAction = action
                _actionEvents.tryEmit(UiActionEvent.RequestTermuxPermission)
            }
            is TermuxLaunchResult.FailedWithClipboardFallback -> {
                pendingTermuxAction = null
                emitMessage("Команда скопирована и открыт Termux (для автозапуска нужен allow-external-apps=true)")
            }
        }
    }

    fun onTermuxPermissionResult(granted: Boolean) {
        val action = pendingTermuxAction
        pendingTermuxAction = null
        if (!granted || action == null) {
            if (!granted) emitMessage("Нет разрешения Termux RUN_COMMAND")
            return
        }
        when (action) {
            is PendingTermuxAction.OpenDirectory -> openDirectoryInTermux(action.dirPath)
            is PendingTermuxAction.RunScript -> launchScriptInTermuxInternal(action.scriptPath)
        }
    }

    // --- Built-in Terminal & Script Runner ---

    fun openTerminalInDirectory(dirPath: String) {
        val dir = File(dirPath).takeIf { it.exists() && it.isDirectory }
            ?: File(_explorerState.value.currentDirectory)
        val home = StorageHelper.getPrimaryRoot()
        shellSession = ShellSession(initialDirectory = dir, homeDirectory = home)
        _terminalState.value = TerminalUiState(
            workingDirectory = dir.absolutePath,
            lines = listOf(
                newTerminalLine("Рабочая папка: ${dir.absolutePath}", TerminalLineKind.SYSTEM),
                newTerminalLine("Оболочка: ${shellRunner.pickShellBinary()} (поддерживаются cd, pwd, export, clear и утилиты Android)", TerminalLineKind.SYSTEM)
            ),
            commandHistory = _terminalState.value?.commandHistory ?: emptyList(),
            isRunning = false,
            lastExitCode = null
        )
    }

    fun closeTerminal() {
        stopTerminalProcess()
        _terminalState.value = null
        loadCurrentDirectory()
    }

    fun clearTerminal() {
        _terminalState.update { it?.copy(lines = emptyList()) }
    }

    fun stopTerminalProcess() {
        terminalJob?.cancel()
        terminalJob = null
        shellRunner.stopActiveProcess()
        _terminalState.update { state ->
            state?.let {
                it.copy(
                    isRunning = false,
                    lines = if (it.isRunning) {
                        appendTerminalLine(it.lines, "Процесс остановлен пользователем", TerminalLineKind.SYSTEM)
                    } else {
                        it.lines
                    }
                )
            }
        }
    }

    fun runScriptInBuiltinTerminal(scriptPath: String, saveIfEditorDirty: Boolean = false) {
        if (saveIfEditorDirty) {
            saveEditorSyncIfNeeded(scriptPath) {
                executeScriptInBuiltinTerminal(scriptPath)
            }
        } else {
            executeScriptInBuiltinTerminal(scriptPath)
        }
    }

    private fun executeScriptInBuiltinTerminal(scriptPath: String) {
        val file = File(scriptPath)
        if (!file.exists() || !file.isFile) {
            emitMessage("Скрипт не найден")
            return
        }
        val parentDir = file.parentFile ?: File(_explorerState.value.currentDirectory)
        openTerminalInDirectory(parentDir.absolutePath)

        val ext = FileTypeDetector.extractExtension(file.name)
        if (ext in setOf("py", "js", "mjs", "rb", "pl", "lua")) {
            _terminalState.update { state ->
                state?.copy(
                    lines = appendTerminalLine(
                        state.lines,
                        "Примечание: во встроенной оболочке Android обычно нет интерпретатора .$ext — при ошибке используйте запуск в Termux.",
                        TerminalLineKind.SYSTEM
                    )
                )
            }
        }

        val cmd = shellRunner.buildScriptCommand(file)
        runTerminalCommand(cmd)
    }

    fun runTerminalCommand(rawCommand: String) {
        val trimmed = rawCommand.trim()
        if (trimmed.isEmpty()) return

        val currentTerminal = _terminalState.value ?: return
        if (currentTerminal.isRunning) {
            emitMessage("Дождитесь завершения текущей команды или нажмите Стоп")
            return
        }

        val session = shellSession ?: ShellSession(
            File(currentTerminal.workingDirectory),
            StorageHelper.getPrimaryRoot()
        ).also { shellSession = it }

        val updatedHistory = (listOf(trimmed) + currentTerminal.commandHistory.filterNot { it == trimmed }).take(50)
        _terminalState.update { state ->
            state?.copy(
                lines = appendTerminalLine(state.lines, "$ $trimmed", TerminalLineKind.COMMAND),
                commandHistory = updatedHistory,
                lastExitCode = null
            )
        }

        when (val builtin = session.tryHandleBuiltin(trimmed)) {
            BuiltinResult.Clear -> {
                _terminalState.update { it?.copy(lines = emptyList()) }
                return
            }
            BuiltinResult.Silent -> return
            is BuiltinResult.Output -> {
                _terminalState.update { state ->
                    state?.copy(lines = appendTerminalLine(state.lines, builtin.text, TerminalLineKind.STDOUT))
                }
                return
            }
            is BuiltinResult.DirectoryChanged -> {
                _terminalState.update { state ->
                    state?.copy(
                        workingDirectory = builtin.newDir.absolutePath,
                        lines = appendTerminalLine(state.lines, builtin.newDir.absolutePath, TerminalLineKind.SYSTEM)
                    )
                }
                return
            }
            is BuiltinResult.Error -> {
                _terminalState.update { state ->
                    state?.copy(
                        lines = appendTerminalLine(state.lines, builtin.message, TerminalLineKind.STDERR),
                        lastExitCode = 1
                    )
                }
                return
            }
            null -> Unit
        }

        _terminalState.update { it?.copy(isRunning = true) }
        terminalJob = viewModelScope.launch {
            val result = shellRunner.runCommand(
                command = trimmed,
                workingDir = session.currentDirectory,
                extraEnv = session.envVars,
                onStdout = { line ->
                    _terminalState.update { state ->
                        state?.copy(lines = appendTerminalLine(state.lines, line, TerminalLineKind.STDOUT))
                    }
                },
                onStderr = { line ->
                    _terminalState.update { state ->
                        state?.copy(lines = appendTerminalLine(state.lines, line, TerminalLineKind.STDERR))
                    }
                }
            )
            result.fold(
                onSuccess = { exitCode ->
                    _terminalState.update { state ->
                        state?.copy(
                            isRunning = false,
                            lastExitCode = exitCode,
                            lines = appendTerminalLine(state.lines, "[Код завершения: $exitCode]", TerminalLineKind.SYSTEM)
                        )
                    }
                },
                onFailure = { err ->
                    _terminalState.update { state ->
                        state?.copy(
                            isRunning = false,
                            lastExitCode = -1,
                            lines = appendTerminalLine(
                                state.lines,
                                err.message ?: "Ошибка запуска команды",
                                TerminalLineKind.STDERR
                            )
                        )
                    }
                }
            )
        }
    }

    fun sendTerminalInput(input: String) {
        val currentTerminal = _terminalState.value ?: return
        if (!currentTerminal.isRunning) return
        viewModelScope.launch {
            val ok = shellRunner.sendInputLine(input)
            if (ok) {
                _terminalState.update { state ->
                    state?.copy(lines = appendTerminalLine(state.lines, "> $input", TerminalLineKind.COMMAND))
                }
            } else {
                emitMessage("Поток ввода процесса закрыт")
            }
        }
    }

    fun saveTerminalLogToFile() {
        val state = _terminalState.value ?: return
        val dir = File(state.workingDirectory)
        val content = state.lines.joinToString("\n") { it.text }
        val fileName = "terminal-log-${System.currentTimeMillis()}.txt"
        viewModelScope.launch {
            val target = File(dir, fileName)
            val result = withContext(Dispatchers.IO) {
                FileRepository.writeTextFile(
                    file = target,
                    content = content,
                    encoding = TextEncoding.UTF_8,
                    lineEnding = LineEnding.LF
                )
            }
            result.fold(
                onSuccess = {
                    loadCurrentDirectory()
                    emitMessage("Лог сохранён: ${target.name}")
                },
                onFailure = { emitMessage(it.message ?: "Не удалось сохранить лог") }
            )
        }
    }

    private fun saveEditorSyncIfNeeded(targetPath: String, onSaved: () -> Unit) {
        val current = _editorState.value
        if (current == null || current.filePath != targetPath || !current.isDirty) {
            onSaved()
            return
        }
        viewModelScope.launch {
            _editorState.update { it?.copy(isSaving = true) }
            val result = withContext(Dispatchers.IO) {
                FileRepository.writeTextFile(
                    file = File(targetPath),
                    content = current.value.text,
                    encoding = current.encoding,
                    lineEnding = current.lineEnding
                )
            }
            result.fold(
                onSuccess = {
                    _editorState.update { state ->
                        state?.copy(
                            isSaving = false,
                            originalText = state.value.text,
                            originalEncoding = state.encoding,
                            originalLineEnding = state.lineEnding
                        )
                    }
                    loadCurrentDirectory()
                    onSaved()
                },
                onFailure = { err ->
                    _editorState.update { it?.copy(isSaving = false) }
                    emitMessage(err.message ?: "Ошибка сохранения перед запуском")
                }
            )
        }
    }

    private fun newTerminalLine(text: String, kind: TerminalLineKind): TerminalLine {
        val id = nextTerminalLineId++
        return TerminalLine(id = id, text = text, kind = kind)
    }

    private fun appendTerminalLine(
        existing: List<TerminalLine>,
        text: String,
        kind: TerminalLineKind
    ): List<TerminalLine> {
        val updated = existing + newTerminalLine(text, kind)
        return if (updated.size > MAX_TERMINAL_LINES) {
            updated.takeLast(MAX_TERMINAL_LINES)
        } else {
            updated
        }
    }

    override fun onCleared() {
        super.onCleared()
        shellRunner.stopActiveProcess()
    }

    // --- Folder Content Size ---

    fun ensureFolderStats(dirPath: String, forceRefresh: Boolean = false) {
        val state = _explorerState.value
        if (!forceRefresh && (dirPath in state.folderStatsCache || dirPath in state.loadingFolderStatsPaths)) {
            return
        }
        _explorerState.update {
            it.copy(loadingFolderStatsPaths = it.loadingFolderStatsPaths + dirPath)
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                FileRepository.computeFolderStats(File(dirPath))
            }
            _explorerState.update { cur ->
                val updatedCache = result.getOrNull()?.let { stats ->
                    cur.folderStatsCache + (dirPath to stats)
                } ?: cur.folderStatsCache
                cur.copy(
                    folderStatsCache = updatedCache,
                    loadingFolderStatsPaths = cur.loadingFolderStatsPaths - dirPath
                )
            }
        }
    }

    // --- Archives (View, Extract All / Selective, Create ZIP) ---

    fun openArchiveViewer(archivePath: String) {
        _explorerState.update { it.copy(pendingOpenConfirm = null) }
        val file = File(archivePath)
        val format = ArchiveManager.detectFormat(file.name)
        if (format == null) {
            emitMessage("Формат архива не поддерживается")
            return
        }
        _archiveState.value = ArchiveViewerUiState(
            archivePath = file.absolutePath,
            archiveName = file.name,
            formatLabel = format.label,
            isLoading = true
        )
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                ArchiveManager.listEntries(file)
            }
            result.fold(
                onSuccess = { entries ->
                    val filesOnly = entries.filter { !it.isDirectory }
                    val totalSize = filesOnly.sumOf { it.sizeBytes.coerceAtLeast(0L) }
                    val visible = ArchiveManager.listFolder(entries, "", "")
                    _archiveState.update { cur ->
                        cur?.copy(
                            allEntries = entries,
                            visibleItems = visible,
                            totalFileCount = filesOnly.size,
                            totalUncompressedBytes = totalSize,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                },
                onFailure = { err ->
                    _archiveState.update { cur ->
                        cur?.copy(
                            isLoading = false,
                            errorMessage = err.message ?: "Не удалось прочитать архив"
                        )
                    }
                }
            )
        }
    }

    fun closeArchiveViewer() {
        _archiveState.value = null
    }

    fun navigateArchiveFolder(folderPath: String) {
        _archiveState.update { cur ->
            if (cur == null) return@update null
            val clean = if (folderPath.isBlank()) "" else ArchiveManager.normalizeArchivePath(folderPath)
            val visible = ArchiveManager.listFolder(cur.allEntries, clean, cur.searchQuery)
            cur.copy(
                currentFolder = clean,
                visibleItems = visible,
                selectedPaths = emptySet()
            )
        }
    }

    fun navigateArchiveUp(): Boolean {
        val cur = _archiveState.value ?: return false
        if (cur.currentFolder.isEmpty()) return false
        val parent = cur.currentFolder.substringBeforeLast('/', "")
        navigateArchiveFolder(parent)
        return true
    }

    fun setArchiveSearchQuery(query: String) {
        _archiveState.update { cur ->
            if (cur == null) return@update null
            val visible = ArchiveManager.listFolder(cur.allEntries, cur.currentFolder, query)
            cur.copy(
                searchQuery = query,
                visibleItems = visible
            )
        }
    }

    fun toggleArchiveSelection(path: String) {
        _archiveState.update { cur ->
            if (cur == null) return@update null
            val next = if (path in cur.selectedPaths) cur.selectedPaths - path else cur.selectedPaths + path
            cur.copy(selectedPaths = next)
        }
    }

    fun selectAllArchiveVisible() {
        _archiveState.update { cur ->
            cur?.copy(selectedPaths = cur.visibleItems.map { it.path }.toSet())
        }
    }

    fun clearArchiveSelection() {
        _archiveState.update { cur ->
            cur?.copy(selectedPaths = emptySet())
        }
    }

    fun previewArchiveEntry(item: ArchiveFolderItem) {
        val cur = _archiveState.value ?: return
        if (item.isDirectory) return
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                ArchiveManager.readEntryBytes(File(cur.archivePath), item.path)
            }
            result.fold(
                onSuccess = { bytes ->
                    val isBinary = FileTypeDetector.isKnownBinaryName(item.name) ||
                        !FileTypeDetector.isLikelyTextBytes(bytes)
                    val decodedText = if (isBinary) "" else FileTypeDetector.decodeBytes(bytes).text
                    _archiveState.update { state ->
                        state?.copy(
                            preview = ArchivePreviewState(
                                entryPath = item.path,
                                fileName = item.name,
                                textContent = decodedText,
                                isBinary = isBinary,
                                byteSize = if (item.sizeBytes >= 0) item.sizeBytes else bytes.size.toLong()
                            )
                        )
                    }
                },
                onFailure = { err ->
                    emitMessage(err.message ?: "Не удалось прочитать файл из архива")
                }
            )
        }
    }

    fun dismissArchivePreview() {
        _archiveState.update { it?.copy(preview = null) }
    }

    fun extractEntireArchive(archivePath: String, destinationDirPath: String? = null) {
        _explorerState.update { it.copy(pendingOpenConfirm = null) }
        val archiveFile = File(archivePath)
        val destDir = if (!destinationDirPath.isNullOrBlank()) {
            File(destinationDirPath)
        } else {
            val parent = archiveFile.parentFile ?: File(_explorerState.value.currentDirectory)
            File(parent, ArchiveManager.stripArchiveExtension(archiveFile.name))
        }

        _archiveState.update { it?.copy(isExtracting = true, progressText = "Подготовка распаковки…") }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                ArchiveManager.extractAll(archiveFile, destDir) { count, name ->
                    _archiveState.update { it?.copy(progressText = "Извлечено $count: $name") }
                }
            }
            _archiveState.update { it?.copy(isExtracting = false, progressText = null) }
            result.fold(
                onSuccess = { res ->
                    _explorerState.update { it.copy(folderStatsCache = emptyMap()) }
                    loadCurrentDirectory()
                    emitMessage("Распаковано файлов: ${res.filesExtracted} -> ${File(res.destinationPath).name}")
                },
                onFailure = { err ->
                    emitMessage(err.message ?: "Ошибка распаковки архива")
                }
            )
        }
    }

    fun extractSelectedArchiveEntries(
        selectedPaths: Set<String>,
        destinationDirPath: String,
        stripPrefix: String
    ) {
        val cur = _archiveState.value ?: return
        val archiveFile = File(cur.archivePath)
        val destDir = File(destinationDirPath)

        _archiveState.update { it?.copy(isExtracting = true, progressText = "Распаковка выбранного…") }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                ArchiveManager.extractSelected(
                    archiveFile = archiveFile,
                    selectedPaths = selectedPaths,
                    destinationDir = destDir,
                    stripPrefix = stripPrefix
                ) { count, name ->
                    _archiveState.update { it?.copy(progressText = "Извлечено $count: $name") }
                }
            }
            _archiveState.update {
                it?.copy(isExtracting = false, progressText = null, selectedPaths = emptySet())
            }
            result.fold(
                onSuccess = { res ->
                    _explorerState.update { it.copy(folderStatsCache = emptyMap()) }
                    loadCurrentDirectory()
                    emitMessage("Извлечено файлов: ${res.filesExtracted} в ${File(res.destinationPath).name}")
                },
                onFailure = { err ->
                    emitMessage(err.message ?: "Ошибка выборочной распаковки")
                }
            )
        }
    }

    fun createZipFromPaths(paths: Collection<String>, zipFileName: String) {
        if (paths.isEmpty()) return
        val currentDir = File(_explorerState.value.currentDirectory)
        val targetZip = File(currentDir, zipFileName)
        if (targetZip.exists()) {
            emitMessage("Файл «${targetZip.name}» уже существует")
            return
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                ArchiveManager.createZipArchive(paths.map { File(it) }, targetZip)
            }
            result.fold(
                onSuccess = { fileCount ->
                    _explorerState.update { state ->
                        state.copy(
                            folderStatsCache = emptyMap(),
                            tabs = state.tabs.map { it.copy(selectedPaths = emptySet()) }
                        )
                    }
                    loadCurrentDirectory()
                    emitMessage("Создан архив «${targetZip.name}» ($fileCount файл.)")
                },
                onFailure = { err ->
                    emitMessage(err.message ?: "Ошибка создания ZIP")
                }
            )
        }
    }

    companion object {
        private const val MAX_TERMINAL_LINES = 2000
    }
}
