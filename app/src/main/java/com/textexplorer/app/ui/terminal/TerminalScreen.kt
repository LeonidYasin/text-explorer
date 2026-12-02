package com.textexplorer.app.ui.terminal

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.textexplorer.app.data.files.StorageHelper
import com.textexplorer.app.data.shell.TerminalLineKind
import com.textexplorer.app.ui.TerminalUiState

private val quickCommands = listOf(
    "ls -la",
    "pwd",
    "id",
    "df -h",
    "find . -maxdepth 2",
    "ps",
    "env"
)

private val ConsoleBg = Color(0xFF0F1418)
private val ConsoleCmdColor = Color(0xFF7CC6FE)
private val ConsoleStdoutColor = Color(0xFFE6EDF3)
private val ConsoleStderrColor = Color(0xFFFF7B72)
private val ConsoleSystemColor = Color(0xFF9FB3C8)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TerminalScreen(
    state: TerminalUiState,
    isTermuxInstalled: Boolean,
    snackbarHostState: SnackbarHostState,
    onClose: () -> Unit,
    onRunCommand: (String) -> Unit,
    onSendStdin: (String) -> Unit,
    onStopProcess: () -> Unit,
    onClear: () -> Unit,
    onSaveLog: () -> Unit,
    onOpenInTermux: (String) -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var historyCursor by remember { mutableIntStateOf(-1) }
    var showMenu by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    BackHandler {
        onClose()
    }

    LaunchedEffect(state.lines.size) {
        if (state.lines.isNotEmpty()) {
            listState.animateScrollToItem(state.lines.lastIndex)
        }
    }

    fun submitInput() {
        val text = input
        if (state.isRunning) {
            onSendStdin(text)
            input = ""
        } else if (text.isNotBlank()) {
            onRunCommand(text)
            input = ""
            historyCursor = -1
        }
    }

    Scaffold(
        modifier = Modifier.imePadding(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Закрыть терминал")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = if (state.isRunning) "Терминал (выполняется…)" else "Терминал",
                            maxLines = 1
                        )
                        Text(
                            text = state.workingDirectory,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    if (state.isRunning) {
                        IconButton(onClick = onStopProcess) {
                            Icon(
                                Icons.Default.Stop,
                                contentDescription = "Остановить",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    IconButton(onClick = onClear) {
                        Icon(Icons.Default.ClearAll, contentDescription = "Очистить")
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Меню терминала")
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Копировать вывод") },
                                leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    val fullText = state.lines.joinToString("\n") { it.text }
                                    StorageHelper.copyToClipboard(context, "Terminal output", fullText)
                                    onShowToast("Вывод скопирован")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Сохранить лог в файл") },
                                leadingIcon = { Icon(Icons.Default.Save, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onSaveLog()
                                }
                            )
                            if (isTermuxInstalled) {
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Открыть папку в Termux") },
                                    leadingIcon = { Icon(Icons.Default.OpenInNew, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        onOpenInTermux(state.workingDirectory)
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
            if (state.isRunning) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickCommands.forEach { cmd ->
                    AssistChip(
                        onClick = {
                            if (!state.isRunning) onRunCommand(cmd)
                        },
                        enabled = !state.isRunning,
                        label = {
                            Text(
                                text = cmd,
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace)
                            )
                        }
                    )
                }
            }

            SelectionContainer(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(ConsoleBg)
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    items(state.lines, key = { it.id }) { line ->
                        val color = when (line.kind) {
                            TerminalLineKind.COMMAND -> ConsoleCmdColor
                            TerminalLineKind.STDOUT -> ConsoleStdoutColor
                            TerminalLineKind.STDERR -> ConsoleStderrColor
                            TerminalLineKind.SYSTEM -> ConsoleSystemColor
                        }
                        Text(
                            text = line.text,
                            color = color,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            Surface(tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!state.isRunning && state.commandHistory.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                val nextIdx = (historyCursor + 1).coerceAtMost(state.commandHistory.lastIndex)
                                historyCursor = nextIdx
                                input = state.commandHistory[nextIdx]
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Предыдущая команда")
                        }
                        IconButton(
                            onClick = {
                                if (historyCursor <= 0) {
                                    historyCursor = -1
                                    input = ""
                                } else {
                                    historyCursor--
                                    input = state.commandHistory[historyCursor]
                                }
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Следующая команда")
                        }
                        Spacer(Modifier.width(4.dp))
                    }

                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = {
                            Text(
                                text = if (state.isRunning) "Ввод (stdin)…" else "$ введите команду…",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
                            )
                        },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { submitInput() }),
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(Modifier.width(4.dp))

                    IconButton(
                        onClick = { submitInput() },
                        enabled = if (state.isRunning) true else input.isNotBlank()
                    ) {
                        Icon(
                            imageVector = if (state.isRunning) Icons.AutoMirrored.Filled.Send else Icons.Default.PlayArrow,
                            contentDescription = if (state.isRunning) "Отправить ввод" else "Выполнить",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
