package com.textexplorer.app.ui

import android.Manifest
import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.textexplorer.app.data.files.StorageHelper
import com.textexplorer.app.data.shell.TermuxHelper
import com.textexplorer.app.ui.archive.ArchiveViewerScreen
import com.textexplorer.app.ui.editor.EditorScreen
import com.textexplorer.app.ui.explorer.ExplorerScreen
import com.textexplorer.app.ui.terminal.TerminalScreen
import com.textexplorer.app.ui.theme.TextExplorerTheme
import com.textexplorer.app.ui.trash.TrashScreen
import com.textexplorer.app.ui.viewer.ImageViewerScreen
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            val explorerState by viewModel.explorerState.collectAsStateWithLifecycle()
            val editorState by viewModel.editorState.collectAsStateWithLifecycle()
            val terminalState by viewModel.terminalState.collectAsStateWithLifecycle()
            val archiveState by viewModel.archiveState.collectAsStateWithLifecycle()
            val imageViewerState by viewModel.imageViewerState.collectAsStateWithLifecycle()
            val trashState by viewModel.trashState.collectAsStateWithLifecycle()
            val snackbarHostState = remember { SnackbarHostState() }
            val scope = rememberCoroutineScope()
            val context = LocalContext.current

            val legacyPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) {
                viewModel.refreshPermissionAndReload()
            }

            val termuxPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                viewModel.onTermuxPermissionResult(granted)
            }

            val openDocumentLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri: Uri? ->
                uri?.let { viewModel.openExternalUri(it) }
            }

            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissionAndReload()
            }

            LaunchedEffect(Unit) {
                viewModel.events.collect { message ->
                    snackbarHostState.showSnackbar(message)
                }
            }

            LaunchedEffect(Unit) {
                viewModel.actionEvents.collect { event ->
                    when (event) {
                        UiActionEvent.RequestUnknownAppSourcesPermission -> {
                            context.startActivity(StorageHelper.createUnknownAppSourcesIntent(context))
                        }
                        UiActionEvent.RequestTermuxPermission -> {
                            termuxPermissionLauncher.launch(TermuxHelper.TERMUX_RUN_COMMAND_PERMISSION)
                        }
                        is UiActionEvent.ReturnPickedFiles -> {
                            deliverPickedResult(event.paths)
                        }
                    }
                }
            }

            TextExplorerTheme(
                themeMode = explorerState.themeMode,
                uiFontScale = explorerState.uiFontScale
            ) {
                val activeTerminal = terminalState
                val activeEditor = editorState
                val activeArchive = archiveState
                val activeImage = imageViewerState
                val activeTrash = trashState
                when {
                    activeTerminal != null -> {
                        TerminalScreen(
                            state = activeTerminal,
                            isTermuxInstalled = explorerState.isTermuxInstalled,
                            snackbarHostState = snackbarHostState,
                            onClose = viewModel::closeTerminal,
                            onRunCommand = viewModel::runTerminalCommand,
                            onSendStdin = viewModel::sendTerminalInput,
                            onStopProcess = viewModel::stopTerminalProcess,
                            onClear = viewModel::clearTerminal,
                            onSaveLog = viewModel::saveTerminalLogToFile,
                            onOpenInTermux = viewModel::openDirectoryInTermux,
                            onShowToast = { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        )
                    }
                    activeEditor != null -> {
                        EditorScreen(
                            state = activeEditor,
                            isTermuxInstalled = explorerState.isTermuxInstalled,
                            snackbarHostState = snackbarHostState,
                            onBackRequest = viewModel::requestCloseEditor,
                            onValueChange = viewModel::onEditorValueChange,
                            onSave = viewModel::saveEditorFile,
                            onSaveAs = viewModel::saveEditorFileAs,
                            onUndo = viewModel::undo,
                            onRedo = viewModel::redo,
                            onInsertSnippet = viewModel::insertSnippet,
                            onToggleFindBar = viewModel::toggleFindBar,
                            onFindQueryChange = viewModel::onFindQueryChange,
                            onReplaceQueryChange = viewModel::onReplaceQueryChange,
                            onToggleMatchCase = viewModel::toggleMatchCase,
                            onNextMatch = viewModel::nextMatch,
                            onPrevMatch = viewModel::prevMatch,
                            onReplaceCurrent = viewModel::replaceCurrentMatch,
                            onReplaceAll = viewModel::replaceAllMatches,
                            onGoToLine = viewModel::goToLine,
                            onAdjustFontSize = viewModel::adjustFontSize,
                            onToggleMonospace = viewModel::toggleMonospace,
                            onToggleWordWrap = viewModel::toggleWordWrap,
                            onToggleLineNumbers = viewModel::toggleLineNumbers,
                            onToggleSymbolBar = viewModel::toggleSymbolBar,
                            onSetTargetEncoding = viewModel::setTargetEncoding,
                            onReloadWithEncoding = viewModel::reloadEditorWithEncoding,
                            onSetLineEnding = viewModel::setTargetLineEnding,
                            onDismissDiscardDialog = viewModel::dismissDiscardDialog,
                            onDiscardAndClose = viewModel::discardAndCloseEditor,
                            onSaveAndClose = viewModel::saveAndCloseEditor,
                            onRunScript = { path -> viewModel.runScriptInBuiltinTerminal(path, saveIfEditorDirty = true) },
                            onRunScriptInTermux = { path -> viewModel.runScriptInTermux(path, saveIfEditorDirty = true) },
                            onOpenTerminalInDir = viewModel::openTerminalInDirectory,
                            onOpenDirInTermux = viewModel::openDirectoryInTermux,
                            onShowToast = { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        )
                    }
                    activeArchive != null -> {
                        ArchiveViewerScreen(
                            state = activeArchive,
                            currentExplorerDir = explorerState.currentDirectory,
                            snackbarHostState = snackbarHostState,
                            onClose = viewModel::closeArchiveViewer,
                            onNavigateFolder = viewModel::navigateArchiveFolder,
                            onNavigateUp = viewModel::navigateArchiveUp,
                            onSearchQueryChange = viewModel::setArchiveSearchQuery,
                            onToggleSelection = viewModel::toggleArchiveSelection,
                            onSelectAll = viewModel::selectAllArchiveVisible,
                            onClearSelection = viewModel::clearArchiveSelection,
                            onPreviewEntry = viewModel::previewArchiveEntry,
                            onDismissPreview = viewModel::dismissArchivePreview,
                            onExtractAll = { dest -> viewModel.extractEntireArchive(activeArchive.archivePath, dest) },
                            onExtractSelection = viewModel::extractSelectedArchiveEntries
                        )
                    }
                    activeImage != null -> {
                        ImageViewerScreen(
                            state = activeImage,
                            isBookmarked = explorerState.bookmarks.any { it.path == activeImage.currentPath },
                            snackbarHostState = snackbarHostState,
                            onClose = viewModel::closeImageViewer,
                            onSelectIndex = viewModel::selectImageViewerIndex,
                            onShare = { path ->
                                StorageHelper.shareFile(context, File(path))
                                    .onFailure {
                                        scope.launch { snackbarHostState.showSnackbar("Не удалось поделиться") }
                                    }
                            },
                            onOpenWithSystem = { path -> viewModel.openFileWithSystem(path, forceChooser = true) },
                            onToggleBookmark = { path -> viewModel.toggleBookmark(path, isDirectory = false) },
                            onOpenAsText = { path -> viewModel.openFileInEditor(path) },
                            onDelete = viewModel::deleteImageInViewer
                        )
                    }
                    activeTrash != null -> {
                        TrashScreen(
                            items = activeTrash,
                            snackbarHostState = snackbarHostState,
                            onClose = viewModel::closeTrash,
                            onRestoreItems = viewModel::restoreTrashItems,
                            onDeletePermanently = viewModel::deleteTrashPermanently,
                            onEmptyTrash = viewModel::emptyTrash
                        )
                    }
                    else -> {
                        ExplorerScreen(
                            state = explorerState,
                            snackbarHostState = snackbarHostState,
                            onRequestStorageAccess = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                    context.startActivity(StorageHelper.createAllFilesAccessIntent(context))
                                } else {
                                    legacyPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.READ_EXTERNAL_STORAGE,
                                            Manifest.permission.WRITE_EXTERNAL_STORAGE
                                        )
                                    )
                                }
                            },
                            onOpenDirectory = viewModel::openDirectory,
                            onNavigateUp = viewModel::navigateUp,
                            onRefresh = viewModel::refreshCurrentDirectory,
                            onToggleShowHidden = viewModel::toggleShowHidden,
                            onSetSortOption = viewModel::setSortOption,
                            onSetFilter = viewModel::setFilter,
                            onToggleViewMode = viewModel::toggleViewMode,
                            onSetSearchVisible = viewModel::setSearchVisible,
                            onSearchQueryChange = viewModel::setSearchQuery,
                            onToggleRecursiveSearch = viewModel::toggleRecursiveSearch,
                            onOpenNewTab = viewModel::openNewTab,
                            onSelectTab = viewModel::selectTab,
                            onFocusPaneTab = viewModel::focusPaneTab,
                            onCloseTab = viewModel::closeTab,
                            onToggleSplitView = viewModel::toggleSplitView,
                            onEntryClick = viewModel::onEntryClick,
                            onOpenAsTextForce = { entry -> viewModel.openFileInEditor(entry.path) },
                            onOpenImageViewer = viewModel::openImageViewer,
                            onToggleSelection = viewModel::toggleSelection,
                            onSelectAll = viewModel::selectAllVisible,
                            onClearSelection = viewModel::clearSelection,
                            onConfirmPickedSelection = viewModel::confirmPickedSelection,
                            onCancelPicker = {
                                setResult(RESULT_CANCELED)
                                finish()
                            },
                            onSaveIncomingShareTo = viewModel::saveIncomingShareToDirectory,
                            onDismissIncomingShare = viewModel::dismissIncomingShare,
                            onCreateFile = { name -> viewModel.createNewFile(name, openAfterCreate = true) },
                            onCreateFolder = viewModel::createNewFolder,
                            onCreateFolderInDirectory = viewModel::createFolderInDirectory,
                            onRenameEntry = viewModel::renameEntry,
                            onDuplicateEntry = viewModel::duplicateEntry,
                            onMoveToTrash = viewModel::movePathsToTrash,
                            onDeletePermanently = viewModel::deletePaths,
                            onOpenTrash = viewModel::openTrash,
                            onCopyToClipboard = viewModel::copyToClipboard,
                            onPasteClipboard = { viewModel.pasteClipboard(null) },
                            onPasteToDirectory = { destPath -> viewModel.pasteClipboard(destPath) },
                            onOpenPasteDestination = viewModel::openPasteDestinationDialog,
                            onDismissPasteDestination = viewModel::dismissPasteDestinationDialog,
                            onResolvePasteConflict = viewModel::resolvePasteConflict,
                            onCancelPasteConflict = viewModel::cancelPasteConflict,
                            onClearClipboard = viewModel::clearClipboard,
                            onToggleCurrentBookmark = viewModel::toggleCurrentDirectoryBookmark,
                            onToggleBookmark = { path, isDir ->
                                viewModel.toggleBookmark(path = path, isDirectory = isDir)
                            },
                            onRenameBookmark = viewModel::renameBookmark,
                            onRemoveBookmark = viewModel::removeBookmark,
                            onClearRecents = viewModel::clearRecentFiles,
                            onOpenBookmarkOrPath = viewModel::openBookmarkOrPath,
                            onSetThemeMode = viewModel::setThemeMode,
                            onSetUiFontScale = viewModel::setUiFontScale,
                            onSetEditorFontSizeSp = viewModel::setEditorFontSizeSp,
                            onSetEditorMonospace = viewModel::setEditorMonospaceSetting,
                            onSetEditorWordWrap = viewModel::setEditorWordWrapSetting,
                            onSetEditorLineNumbers = viewModel::setEditorLineNumbersSetting,
                            onSetEditorShowSymbolBar = viewModel::setEditorShowSymbolBarSetting,
                            onOpenSystemDocumentPicker = {
                                openDocumentLauncher.launch(arrayOf("text/*", "*/*"))
                            },
                            onOpenTerminalHere = viewModel::openTerminalInDirectory,
                            onOpenInTermux = viewModel::openDirectoryInTermux,
                            onRunScript = { path -> viewModel.runScriptInBuiltinTerminal(path, saveIfEditorDirty = false) },
                            onRunScriptInTermux = { path -> viewModel.runScriptInTermux(path, saveIfEditorDirty = false) },
                            onOpenWithSystem = viewModel::openFileWithSystem,
                            onInstallApk = viewModel::installApkFile,
                            onOpenArchive = viewModel::openArchiveViewer,
                            onExtractArchiveHere = { path -> viewModel.extractEntireArchive(path, null) },
                            onCreateZip = viewModel::createZipFromPaths,
                            onRequestFolderStats = viewModel::ensureFolderStats,
                            onCalculateFolderSizes = viewModel::calculateAllVisibleFolderSizes,
                            onDismissOpenConfirm = viewModel::dismissOpenConfirm,
                            onConfirmPendingOpen = viewModel::confirmPendingOpen,
                            onShowToast = { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val action = intent?.action ?: return
        when (action) {
            Intent.ACTION_GET_CONTENT,
            Intent.ACTION_OPEN_DOCUMENT,
            Intent.ACTION_PICK -> {
                val allowMultiple = intent.getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE, false)
                val mime = intent.type ?: "*/*"
                viewModel.setPickerConfig(PickerConfig(allowMultiple = allowMultiple, mimeFilter = mime))
            }
            Intent.ACTION_SEND -> {
                viewModel.setPickerConfig(null)
                val streamUri = parcelableExtra<Uri>(intent, Intent.EXTRA_STREAM)
                val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                val uris = listOfNotNull(streamUri)
                viewModel.startIncomingShare(uris, sharedText)
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                viewModel.setPickerConfig(null)
                val uris = parcelableArrayListExtra<Uri>(intent, Intent.EXTRA_STREAM).orEmpty()
                val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                viewModel.startIncomingShare(uris, sharedText)
            }
            Intent.ACTION_VIEW, Intent.ACTION_EDIT -> {
                viewModel.setPickerConfig(null)
                val uri = intent.data ?: return
                val mime = intent.type.orEmpty().lowercase()
                val resolvedFolder = StorageHelper.resolveFolderUriToPath(this, uri)
                if (resolvedFolder != null ||
                    mime in setOf("resource/folder", "vnd.android.document/directory", "inode/directory")
                ) {
                    if (resolvedFolder != null) {
                        viewModel.openDirectory(resolvedFolder)
                    }
                } else {
                    viewModel.openExternalUri(uri)
                }
            }
            else -> {
                viewModel.setPickerConfig(null)
            }
        }
    }

    private fun deliverPickedResult(paths: List<String>) {
        val files = paths.map { File(it) }.filter { it.exists() && it.isFile }
        if (files.isEmpty()) {
            setResult(RESULT_CANCELED)
            finish()
            return
        }
        val uris = files.map { StorageHelper.getFileProviderUri(this, it) }
        val resultIntent = Intent().apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (uris.size == 1) {
                data = uris.first()
                clipData = ClipData.newRawUri(files.first().name, uris.first())
            } else {
                var clip: ClipData? = null
                uris.forEachIndexed { idx, uri ->
                    if (clip == null) {
                        clip = ClipData.newRawUri(files[idx].name, uri)
                    } else {
                        clip?.addItem(ClipData.Item(uri))
                    }
                }
                clipData = clip
            }
        }
        setResult(RESULT_OK, resultIntent)
        finish()
    }

    @Suppress("DEPRECATION")
    private inline fun <reified T : android.os.Parcelable> parcelableExtra(intent: Intent, key: String): T? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(key, T::class.java)
        } else {
            intent.getParcelableExtra(key)
        }
    }

    @Suppress("DEPRECATION")
    private inline fun <reified T : android.os.Parcelable> parcelableArrayListExtra(
        intent: Intent,
        key: String
    ): ArrayList<T>? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayListExtra(key, T::class.java)
        } else {
            intent.getParcelableArrayListExtra(key)
        }
    }
}
