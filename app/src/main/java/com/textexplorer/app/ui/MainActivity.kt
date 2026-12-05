package com.textexplorer.app.ui

import android.Manifest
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
import kotlinx.coroutines.launch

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
                            onSearchQueryChange = viewModel::setSearchQuery,
                            onToggleRecursiveSearch = viewModel::toggleRecursiveSearch,
                            onEntryClick = viewModel::onEntryClick,
                            onOpenAsTextForce = { entry -> viewModel.openFileInEditor(entry.path) },
                            onToggleSelection = viewModel::toggleSelection,
                            onSelectAll = viewModel::selectAllVisible,
                            onClearSelection = viewModel::clearSelection,
                            onCreateFile = { name -> viewModel.createNewFile(name, openAfterCreate = true) },
                            onCreateFolder = viewModel::createNewFolder,
                            onCreateFolderInDirectory = viewModel::createFolderInDirectory,
                            onRenameEntry = viewModel::renameEntry,
                            onDuplicateEntry = viewModel::duplicateEntry,
                            onDeletePaths = viewModel::deletePaths,
                            onCopyToClipboard = viewModel::copyToClipboard,
                            onPasteClipboard = { viewModel.pasteClipboard(null) },
                            onPasteToDirectory = { destPath -> viewModel.pasteClipboard(destPath) },
                            onOpenPasteDestination = viewModel::openPasteDestinationDialog,
                            onDismissPasteDestination = viewModel::dismissPasteDestinationDialog,
                            onClearClipboard = viewModel::clearClipboard,
                            onToggleCurrentBookmark = viewModel::toggleCurrentDirectoryBookmark,
                            onRemoveBookmark = viewModel::removeBookmark,
                            onClearRecents = viewModel::clearRecentFiles,
                            onOpenRecentFile = { path -> viewModel.openFileInEditor(path) },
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
        if (action == Intent.ACTION_VIEW || action == Intent.ACTION_EDIT) {
            val uri = intent.data ?: return
            viewModel.openExternalUri(uri)
        }
    }
}
