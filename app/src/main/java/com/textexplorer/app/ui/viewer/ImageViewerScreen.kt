package com.textexplorer.app.ui.viewer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.textexplorer.app.data.files.StorageHelper
import com.textexplorer.app.data.files.ThumbnailCache
import com.textexplorer.app.ui.ImageViewerUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageViewerScreen(
    state: ImageViewerUiState,
    isBookmarked: Boolean,
    snackbarHostState: SnackbarHostState,
    onClose: () -> Unit,
    onSelectIndex: (Int) -> Unit,
    onShare: (String) -> Unit,
    onOpenWithSystem: (String) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onOpenAsText: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    val currentPath = state.currentPath
    val file = remember(currentPath) { File(currentPath) }
    var imageBitmap by remember(currentPath) { mutableStateOf<ImageBitmap?>(null) }
    var dimensions by remember(currentPath) { mutableStateOf<Pair<Int, Int>?>(null) }
    var isLoading by remember(currentPath) { mutableStateOf(true) }
    var loadFailed by remember(currentPath) { mutableStateOf(false) }

    var scale by remember(currentPath) { mutableFloatStateOf(1f) }
    var offset by remember(currentPath) { mutableStateOf(Offset.Zero) }
    var rotationDeg by remember(currentPath) { mutableFloatStateOf(0f) }

    var showMenu by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    BackHandler(onBack = onClose)

    LaunchedEffect(currentPath) {
        isLoading = true
        loadFailed = false
        val loaded = withContext(Dispatchers.IO) {
            val dims = ThumbnailCache.readImageDimensions(currentPath)
            val bmp = ThumbnailCache.decodeFullImageForViewer(currentPath, maxDimensionPx = 2400)
                ?.asImageBitmap()
            dims to bmp
        }
        dimensions = loaded.first
        imageBitmap = loaded.second
        loadFailed = loaded.second == null
        isLoading = false
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Color.Black,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xCC121212),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = file.name,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val meta = buildString {
                            if (state.imagePaths.size > 1) {
                                append("${state.currentIndex + 1}/${state.imagePaths.size} • ")
                            }
                            dimensions?.let { (w, h) -> append("${w}×${h} • ") }
                            append(StorageHelper.formatSize(file.length()))
                        }
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.LightGray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { onToggleBookmark(currentPath) }) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = if (isBookmarked) "Убрать из закладок" else "В закладки",
                            tint = if (isBookmarked) Color(0xFFFFD54F) else Color.White
                        )
                    }
                    IconButton(onClick = { onShare(currentPath) }) {
                        Icon(Icons.Default.Share, contentDescription = "Поделиться")
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Меню")
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Повернуть 90°") },
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    rotationDeg = (rotationDeg + 90f) % 360f
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Открыть в другом приложении") },
                                leadingIcon = { Icon(Icons.Default.OpenInNew, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onOpenWithSystem(currentPath)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Свойства изображения") },
                                leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    showInfoDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Открыть как текст") },
                                leadingIcon = { Icon(Icons.Default.Description, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onClose()
                                    onOpenAsText(currentPath)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Удалить", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    showDeleteConfirm = true
                                }
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            BottomAppBar(
                containerColor = Color(0xCC121212),
                contentColor = Color.White
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onSelectIndex(state.currentIndex - 1) },
                        enabled = state.currentIndex > 0
                    ) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Предыдущее")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { rotationDeg = (rotationDeg + 90f) % 360f }) {
                            Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = "Повернуть")
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (scale > 1.01f) "${(scale * 100).toInt()}%" else "100%",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                        if (scale != 1f || offset != Offset.Zero) {
                            TextButton(onClick = {
                                scale = 1f
                                offset = Offset.Zero
                            }) {
                                Text("Сброс", color = Color(0xFF90CAF9))
                            }
                        }
                    }
                    IconButton(
                        onClick = { onSelectIndex(state.currentIndex + 1) },
                        enabled = state.currentIndex < state.imagePaths.lastIndex
                    ) {
                        Icon(Icons.Default.ChevronRight, contentDescription = "Следующее")
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .padding(innerPadding)
                .pointerInput(currentPath) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (scale > 1.2f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                scale = 2.5f
                            }
                        }
                    )
                }
                .pointerInput(currentPath) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(1f, 6f)
                        scale = nextScale
                        offset = if (nextScale <= 1.02f) {
                            Offset.Zero
                        } else {
                            offset + pan
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            when {
                isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.size(36.dp), color = Color.White)
                }
                loadFailed || imageBitmap == null -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text(
                            text = "Не удалось декодировать изображение",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        TextButton(onClick = { onOpenWithSystem(currentPath) }) {
                            Text("Открыть внешним приложением")
                        }
                    }
                }
                else -> {
                    Image(
                        bitmap = imageBitmap!!,
                        contentDescription = file.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offset.x,
                                translationY = offset.y,
                                rotationZ = rotationDeg
                            )
                    )
                }
            }
        }
    }

    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            title = { Text(file.name, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    dimensions?.let { (w, h) ->
                        Text("Разрешение: ${w} × ${h} px")
                    }
                    Text("Размер: ${StorageHelper.formatSize(file.length())} (${file.length()} Б)")
                    Text("Изменён: ${StorageHelper.formatDateTime(file.lastModified())}")
                    Text("Путь: ${file.absolutePath}", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { showInfoDialog = false }) { Text("Закрыть") }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Удалить изображение?") },
            text = { Text("Файл «${file.name}» будет удалён без возможности восстановления.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete(currentPath)
                }) {
                    Text("Удалить", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Отмена") }
            }
        )
    }
}
