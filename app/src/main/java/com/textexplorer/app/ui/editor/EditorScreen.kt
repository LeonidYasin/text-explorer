package com.textexplorer.app.ui.editor

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SaveAs
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.textexplorer.app.data.files.FileRepository
import com.textexplorer.app.data.files.LineEnding
import com.textexplorer.app.data.files.StorageHelper
import com.textexplorer.app.data.files.TextEncoding
import com.textexplorer.app.ui.EditorUiState
import java.io.File

private val quickSymbols = listOf(
    "Tab" to "    ",
    "{" to "{",
    "}" to "}",
    "(" to "(",
    ")" to ")",
    "[" to "[",
    "]" to "]",
    "=" to "=",
    "\"" to "\"",
    "'" to "'",
    "/" to "/",
    "\\" to "\\",
    "." to ".",
    ":" to ":",
    ";" to ";",
    "#" to "#",
    "-" to "-",
    "_" to "_",
    "<" to "<",
    ">" to ">",
    "$" to "$",
    "&" to "&",
    "|" to "|"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    state: EditorUiState,
    isTermuxInstalled: Boolean,
    snackbarHostState: SnackbarHostState,
    onBackRequest: () -> Unit,
    onValueChange: (TextFieldValue) -> Unit,
    onSave: () -> Unit,
    onSaveAs: (String) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onInsertSnippet: (String) -> Unit,
    onToggleFindBar: () -> Unit,
    onFindQueryChange: (String) -> Unit,
    onReplaceQueryChange: (String) -> Unit,
    onToggleMatchCase: () -> Unit,
    onNextMatch: () -> Unit,
    onPrevMatch: () -> Unit,
    onReplaceCurrent: () -> Unit,
    onReplaceAll: () -> Unit,
    onGoToLine: (Int) -> Unit,
    onAdjustFontSize: (Float) -> Unit,
    onToggleMonospace: () -> Unit,
    onToggleWordWrap: () -> Unit,
    onToggleLineNumbers: () -> Unit,
    onToggleSymbolBar: () -> Unit,
    onSetTargetEncoding: (TextEncoding) -> Unit,
    onReloadWithEncoding: (TextEncoding) -> Unit,
    onSetLineEnding: (LineEnding) -> Unit,
    onDismissDiscardDialog: () -> Unit,
    onDiscardAndClose: () -> Unit,
    onSaveAndClose: () -> Unit,
    onRunScript: (String) -> Unit,
    onRunScriptInTermux: (String) -> Unit,
    onOpenTerminalInDir: (String) -> Unit,
    onOpenDirInTermux: (String) -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    var showMenu by remember { mutableStateOf(false) }
    var showRunMenu by remember { mutableStateOf(false) }
    var showSaveAsDialog by remember { mutableStateOf(false) }
    var showGoToLineDialog by remember { mutableStateOf(false) }
    var showEncodingDialog by remember { mutableStateOf(false) }
    var showLineEndingDialog by remember { mutableStateOf(false) }

    BackHandler {
        onBackRequest()
    }

    Scaffold(
        modifier = Modifier.imePadding(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBackRequest) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                title = {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (state.isDirty) "* ${state.fileName}" else state.fileName,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (state.isHidden) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = "скрытый",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            if (!state.canWrite) {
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
                        Text(
                            text = "Стр ${state.cursorPosition.line}, Кол ${state.cursorPosition.column} • ${state.encoding.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onUndo, enabled = state.canUndo) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Отменить")
                    }
                    IconButton(onClick = onRedo, enabled = state.canRedo) {
                        Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Повторить")
                    }
                    if (state.isScript && state.filePath != null) {
                        Box {
                            IconButton(onClick = {
                                if (isTermuxInstalled) {
                                    showRunMenu = true
                                } else {
                                    onRunScript(state.filePath)
                                }
                            }) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Запустить скрипт",
                                    tint = MaterialTheme.colorScheme.tertiary
                                )
                            }
                            DropdownMenu(
                                expanded = showRunMenu,
                                onDismissRequest = { showRunMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Во встроенном терминале") },
                                    leadingIcon = { Icon(Icons.Default.Terminal, contentDescription = null) },
                                    onClick = {
                                        showRunMenu = false
                                        onRunScript(state.filePath)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("В Termux") },
                                    leadingIcon = { Icon(Icons.Default.OpenInNew, contentDescription = null) },
                                    onClick = {
                                        showRunMenu = false
                                        onRunScriptInTermux(state.filePath)
                                    }
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = {
                            if (state.canWrite) onSave() else showSaveAsDialog = true
                        },
                        enabled = !state.isSaving
                    ) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = "Сохранить",
                            tint = if (state.isDirty) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    IconButton(onClick = onToggleFindBar) {
                        Icon(
                            imageVector = Icons.Default.FindInPage,
                            contentDescription = "Поиск и замена",
                            tint = if (state.showFindBar) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Меню редактора")
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Сохранить как…") },
                                leadingIcon = { Icon(Icons.Default.SaveAs, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    showSaveAsDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Перейти к строке…") },
                                onClick = {
                                    showMenu = false
                                    showGoToLineDialog = true
                                }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("Шрифт: ${state.fontSizeSp.toInt()} sp")
                                        IconButton(
                                            onClick = { onAdjustFontSize(-1f) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Default.Remove, contentDescription = "Уменьшить")
                                        }
                                        IconButton(
                                            onClick = { onAdjustFontSize(1f) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = "Увеличить")
                                        }
                                    }
                                },
                                onClick = {}
                            )
                            DropdownMenuItem(
                                text = { Text("Моноширинный шрифт") },
                                trailingIcon = {
                                    if (state.monospace) Icon(Icons.Default.Check, contentDescription = null)
                                },
                                onClick = {
                                    onToggleMonospace()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Перенос строк") },
                                trailingIcon = {
                                    if (state.wordWrap) Icon(Icons.Default.Check, contentDescription = null)
                                },
                                onClick = {
                                    onToggleWordWrap()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Номера строк") },
                                trailingIcon = {
                                    if (state.showLineNumbers) Icon(Icons.Default.Check, contentDescription = null)
                                },
                                onClick = {
                                    onToggleLineNumbers()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Панель символов") },
                                trailingIcon = {
                                    if (state.showSymbolBar) Icon(Icons.Default.Check, contentDescription = null)
                                },
                                onClick = {
                                    onToggleSymbolBar()
                                }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Кодировка (${state.encoding.label})") },
                                onClick = {
                                    showMenu = false
                                    showEncodingDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Перевод строки (${state.lineEnding.label})") },
                                onClick = {
                                    showMenu = false
                                    showLineEndingDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Копировать весь текст") },
                                leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    StorageHelper.copyToClipboard(context, state.fileName, state.value.text)
                                    onShowToast("Текст скопирован")
                                }
                            )
                            if (state.filePath != null) {
                                val parentDir = File(state.filePath).parent
                                if (parentDir != null) {
                                    DropdownMenuItem(
                                        text = { Text("Терминал в папке файла") },
                                        leadingIcon = { Icon(Icons.Default.Terminal, contentDescription = null) },
                                        onClick = {
                                            showMenu = false
                                            onOpenTerminalInDir(parentDir)
                                        }
                                    )
                                    if (isTermuxInstalled) {
                                        DropdownMenuItem(
                                            text = { Text("Открыть папку в Termux") },
                                            leadingIcon = { Icon(Icons.Default.OpenInNew, contentDescription = null) },
                                            onClick = {
                                                showMenu = false
                                                onOpenDirInTermux(parentDir)
                                            }
                                        )
                                    }
                                }
                                DropdownMenuItem(
                                    text = { Text("Поделиться") },
                                    leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        StorageHelper.shareFile(context, File(state.filePath))
                                            .onFailure { onShowToast("Не удалось поделиться") }
                                    }
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedVisibility(visible = state.showFindBar) {
                FindAndReplaceBar(
                    findQuery = state.findQuery,
                    replaceQuery = state.replaceQuery,
                    matchCase = state.matchCase,
                    activeIndex = state.activeMatchIndex,
                    totalMatches = state.matches.size,
                    onFindChange = onFindQueryChange,
                    onReplaceChange = onReplaceQueryChange,
                    onToggleMatchCase = onToggleMatchCase,
                    onPrev = onPrevMatch,
                    onNext = onNextMatch,
                    onReplaceOne = onReplaceCurrent,
                    onReplaceAll = onReplaceAll,
                    onClose = onToggleFindBar
                )
            }

            HorizontalDivider()

            EditorBody(
                state = state,
                onValueChange = onValueChange,
                modifier = Modifier.weight(1f)
            )

            AnimatedVisibility(visible = state.showSymbolBar) {
                QuickSymbolBar(onInsert = onInsertSnippet)
            }

            EditorStatusBar(
                state = state,
                onEncodingClick = { showEncodingDialog = true },
                onLineEndingClick = { showLineEndingDialog = true }
            )
        }
    }

    if (state.showDiscardDialog) {
        AlertDialog(
            onDismissRequest = onDismissDiscardDialog,
            title = { Text("Несохранённые изменения") },
            text = { Text("Сохранить изменения в «${state.fileName}» перед выходом?") },
            confirmButton = {
                TextButton(onClick = {
                    if (state.canWrite) onSaveAndClose() else {
                        onDismissDiscardDialog()
                        showSaveAsDialog = true
                    }
                }) {
                    Text("Сохранить")
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = onDismissDiscardDialog) {
                        Text("Отмена")
                    }
                    TextButton(onClick = onDiscardAndClose) {
                        Text("Не сохранять", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        )
    }

    if (showSaveAsDialog) {
        SaveAsDialog(
            initialName = state.fileName,
            onDismiss = { showSaveAsDialog = false },
            onConfirm = { name ->
                showSaveAsDialog = false
                onSaveAs(name)
            }
        )
    }

    if (showGoToLineDialog) {
        GoToLineDialog(
            maxLine = state.stats.lineCount,
            currentLine = state.cursorPosition.line,
            onDismiss = { showGoToLineDialog = false },
            onConfirm = { line ->
                showGoToLineDialog = false
                onGoToLine(line)
            }
        )
    }

    if (showEncodingDialog) {
        EncodingDialog(
            current = state.encoding,
            canReloadFromDisk = state.filePath != null || state.externalUri != null,
            onDismiss = { showEncodingDialog = false },
            onApplyForSave = { enc ->
                showEncodingDialog = false
                onSetTargetEncoding(enc)
            },
            onReloadFromDisk = { enc ->
                showEncodingDialog = false
                onReloadWithEncoding(enc)
            }
        )
    }

    if (showLineEndingDialog) {
        LineEndingDialog(
            current = state.lineEnding,
            onDismiss = { showLineEndingDialog = false },
            onSelect = { ending ->
                showLineEndingDialog = false
                onSetLineEnding(ending)
            }
        )
    }
}

@Composable
private fun EditorBody(
    state: EditorUiState,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier
) {
    val verticalScroll = rememberScrollState()
    val horizontalScroll = rememberScrollState()
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    var viewportHeightPx by remember { mutableIntStateOf(0) }

    val lineStartOffsets = remember(state.value.text) {
        buildList {
            add(0)
            val txt = state.value.text
            for (i in txt.indices) {
                if (txt[i] == '\n') add(i + 1)
            }
        }
    }

    val fontFamily = if (state.monospace) FontFamily.Monospace else FontFamily.Default
    val textStyle = TextStyle(
        fontFamily = fontFamily,
        fontSize = state.fontSizeSp.sp,
        lineHeight = (state.fontSizeSp * 1.45f).sp,
        color = MaterialTheme.colorScheme.onBackground
    )
    val gutterStyle = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontSize = (state.fontSizeSp * 0.85f).coerceAtLeast(10f).sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
    )
    val activeGutterColor = MaterialTheme.colorScheme.primary
    val gutterBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    val gutterDividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)

    val digits = lineStartOffsets.size.toString().length.coerceAtLeast(2)
    val gutterWidthDp = (digits * 9 + 16).dp

    Row(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { viewportHeightPx = it.height }
            .verticalScroll(verticalScroll)
    ) {
        if (state.showLineNumbers) {
            val contentHeightDp = with(density) {
                (textLayoutResult?.size?.height ?: 0).toDp()
            }.coerceAtLeast(320.dp)

            Box(
                modifier = Modifier
                    .width(gutterWidthDp)
                    .height(contentHeightDp)
                    .background(gutterBg)
                    .drawBehind {
                        drawLine(
                            color = gutterDividerColor,
                            start = Offset(size.width, 0f),
                            end = Offset(size.width, size.height),
                            strokeWidth = 1f
                        )
                        val layout = textLayoutResult
                        val scrollY = verticalScroll.value.toFloat()
                        val maxVisibleY = scrollY + viewportHeightPx + 120f
                        val minVisibleY = (scrollY - 120f).coerceAtLeast(0f)

                        if (layout != null && layout.layoutInput.text.text == state.value.text) {
                            val rightPad = 6.dp.toPx()
                            for (i in lineStartOffsets.indices) {
                                val offset = lineStartOffsets[i].coerceIn(0, layout.layoutInput.text.length)
                                val visualLine = layout.getLineForOffset(offset)
                                val topY = layout.getLineTop(visualLine)
                                if (topY > maxVisibleY) break
                                if (topY + layout.getLineBottom(visualLine) - topY < minVisibleY) continue

                                val lineNum = i + 1
                                val style = if (lineNum == state.cursorPosition.line) {
                                    gutterStyle.copy(color = activeGutterColor, fontWeight = FontWeight.Bold)
                                } else {
                                    gutterStyle
                                }
                                val measured = textMeasurer.measure(lineNum.toString(), style)
                                val x = (size.width - measured.size.width - rightPad).coerceAtLeast(2f)
                                val baselineDelta = ((layout.getLineBottom(visualLine) - topY) - measured.size.height) / 2f
                                drawText(
                                    textLayoutResult = measured,
                                    topLeft = Offset(x, topY + baselineDelta.coerceAtLeast(0f))
                                )
                            }
                        }
                    }
            )
        }

        val fieldModifier = Modifier
            .weight(1f)
            .defaultMinSize(minHeight = 420.dp)
            .let { base ->
                if (state.wordWrap) base else base.horizontalScroll(horizontalScroll)
            }
            .padding(horizontal = 10.dp, vertical = 10.dp)

        BasicTextField(
            value = state.value,
            onValueChange = onValueChange,
            textStyle = textStyle,
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            onTextLayout = { textLayoutResult = it },
            modifier = fieldModifier
        )
    }
}

@Composable
private fun FindAndReplaceBar(
    findQuery: String,
    replaceQuery: String,
    matchCase: Boolean,
    activeIndex: Int,
    totalMatches: Int,
    onFindChange: (String) -> Unit,
    onReplaceChange: (String) -> Unit,
    onToggleMatchCase: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onReplaceOne: () -> Unit,
    onReplaceAll: () -> Unit,
    onClose: () -> Unit
) {
    Surface(
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OutlinedTextField(
                    value = findQuery,
                    onValueChange = onFindChange,
                    placeholder = { Text("Найти…") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onToggleMatchCase,
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) {
                    Text(
                        text = "Aa",
                        fontWeight = if (matchCase) FontWeight.Bold else FontWeight.Normal,
                        color = if (matchCase) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = if (totalMatches == 0) "0/0" else "${activeIndex + 1}/$totalMatches",
                    style = MaterialTheme.typography.labelMedium
                )
                IconButton(onClick = onPrev, enabled = totalMatches > 0, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Предыдущее")
                }
                IconButton(onClick = onNext, enabled = totalMatches > 0, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Следующее")
                }
                IconButton(onClick = onClose, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Закрыть поиск")
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = replaceQuery,
                    onValueChange = onReplaceChange,
                    placeholder = { Text("Заменить на…") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onReplaceOne, enabled = totalMatches > 0) {
                    Text("Заменить")
                }
                TextButton(onClick = onReplaceAll, enabled = totalMatches > 0) {
                    Text("Все")
                }
            }
        }
    }
}

@Composable
private fun QuickSymbolBar(onInsert: (String) -> Unit) {
    Surface(
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            quickSymbols.forEach { (label, value) ->
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.clickable { onInsert(value) }
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorStatusBar(
    state: EditorUiState,
    onEncodingClick: () -> Unit,
    onLineEndingClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Строк: ${state.stats.lineCount} • Слов: ${state.stats.wordCount} • Симв: ${state.stats.charCount}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = state.encoding.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable(onClick = onEncodingClick)
                )
                Text(
                    text = if (state.lineEnding == LineEnding.CRLF) "CRLF" else "LF",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable(onClick = onLineEndingClick)
                )
            }
        }
    }
}

@Composable
private fun SaveAsDialog(
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    val error = remember(name) { FileRepository.validateEntryName(name) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Сохранить как") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Имя файла (в текущей папке)") },
                singleLine = true,
                isError = error != null,
                supportingText = error?.let { msg -> { Text(msg) } },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name.trim()) },
                enabled = name.trim().isNotEmpty() && error == null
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
private fun GoToLineDialog(
    maxLine: Int,
    currentLine: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var input by remember { mutableStateOf(currentLine.toString()) }
    val parsed = input.trim().toIntOrNull()
    val valid = parsed != null && parsed in 1..maxLine

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Перейти к строке (1–$maxLine)") },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it.filter { ch -> ch.isDigit() } },
                label = { Text("Номер строки") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = { parsed?.let(onConfirm) },
                enabled = valid
            ) {
                Text("Перейти")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@Composable
private fun EncodingDialog(
    current: TextEncoding,
    canReloadFromDisk: Boolean,
    onDismiss: () -> Unit,
    onApplyForSave: (TextEncoding) -> Unit,
    onReloadFromDisk: (TextEncoding) -> Unit
) {
    var selected by remember(current) { mutableStateOf(current) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Кодировка файла") },
        text = {
            Column {
                TextEncoding.entries.forEach { enc ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selected = enc }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selected == enc, onClick = { selected = enc })
                        Spacer(Modifier.width(8.dp))
                        Text(enc.label)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onApplyForSave(selected) }) {
                Text("Сохранить в ней")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDismiss) { Text("Отмена") }
                if (canReloadFromDisk) {
                    TextButton(onClick = { onReloadFromDisk(selected) }) {
                        Text("Переоткрыть")
                    }
                }
            }
        }
    )
}

@Composable
private fun LineEndingDialog(
    current: LineEnding,
    onDismiss: () -> Unit,
    onSelect: (LineEnding) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Перенос строк") },
        text = {
            Column {
                LineEnding.entries.forEach { ending ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(ending) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = current == ending, onClick = { onSelect(ending) })
                        Spacer(Modifier.width(8.dp))
                        Text(ending.label)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Закрыть") }
        }
    )
}
