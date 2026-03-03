package kdg.be.teamxiv.fourteenstreams.ui.screens

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import fourteenstreams.composeapp.generated.resources.Res
import kdg.be.teamxiv.fourteenstreams.domain.OverlayLayer
import kdg.be.teamxiv.fourteenstreams.domain.OverlayPosition
import kdg.be.teamxiv.fourteenstreams.domain.OverlayType
import kdg.be.teamxiv.fourteenstreams.ui.viewmodels.OverlayViewModel
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalResourceApi::class)
@Composable
fun OverlayConfigScreen(
    onNavigateBack: () -> Unit,
    viewModel: OverlayViewModel = koinViewModel()
) {
    val layers by viewModel.layers.collectAsState()

    // Sample data loading if empty
    LaunchedEffect(Unit) {
        if (layers.isEmpty()) {
            val catGifBytes = Res.readBytes("drawable/catgiftrans.gif")
            val katImageBytes = Res.readBytes("drawable/testkat.jpg")
            
            val initialLayersList = listOf(
                OverlayLayer(
                    id = 0,
                    imageBytes = catGifBytes,
                    type = OverlayType.GIF,
                    position = OverlayPosition.BOTTOM_RIGHT,
                    name = "Cat GIF"
                ),
                OverlayLayer(
                    id = 2,
                    imageBytes = katImageBytes,
                    type = OverlayType.STATIC,
                    position = OverlayPosition.BOTTOM_LEFT,
                    name = "Kat Image"
                )
            )
            viewModel.setInitialLayers(initialLayersList)
        }
    }

    OverlayConfigScreenContent(
        layers = layers,
        hasChanges = { viewModel.hasChanges() },
        onApplyChanges = { viewModel.applyChanges() },
        onDiscardChanges = { viewModel.discardChanges() },
        onNavigateBack = onNavigateBack,
        onReorder = { from, to -> viewModel.reorderLayers(from, to) },
        onPositionChange = { id, pos -> viewModel.updateLayerPosition(id, pos) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OverlayConfigScreenContent(
    layers: List<OverlayLayer>,
    hasChanges: () -> Boolean,
    onApplyChanges: () -> Unit,
    onDiscardChanges: () -> Unit,
    onNavigateBack: () -> Unit,
    onReorder: (Int, Int) -> Unit,
    onPositionChange: (Int, OverlayPosition) -> Unit
) {
    var showExitDialog by remember { mutableStateOf(false) }

    val onExitAttempt = {
        if (hasChanges()) {
            showExitDialog = true
        } else {
            onApplyChanges() // Refresh overlays even if no UI changes
            onNavigateBack()
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("Unsaved Changes") },
            text = { Text("You have unsaved changes. What would you like to do?") },
            confirmButton = {
                TextButton(onClick = {
                    onApplyChanges()
                    showExitDialog = false
                    onNavigateBack()
                }) {
                    Text("Apply and Leave")
                }
            },
            dismissButton = {
                Column {
                    TextButton(onClick = {
                        onDiscardChanges()
                        onApplyChanges() // Re-apply initial overlays
                        showExitDialog = false
                        onNavigateBack()
                    }) {
                        Text("Abandon and Leave")
                    }
                    TextButton(onClick = {
                        showExitDialog = false
                    }) {
                        Text("Stay")
                    }
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Overlay Configuration") },
                navigationIcon = {
                    IconButton(onClick = onExitAttempt) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        bottomBar = {
            Button(
                onClick = {
                    onApplyChanges()
                    onNavigateBack()
                },
                modifier = Modifier.fillMaxWidth().padding(16.dp)
            ) {
                Text("Apply")
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            ReorderableLayerList(
                layers = layers,
                onReorder = onReorder,
                onPositionChange = onPositionChange
            )
        }
    }
}

@Composable
fun ReorderableLayerList(
    layers: List<OverlayLayer>,
    onReorder: (Int, Int) -> Unit,
    onPositionChange: (Int, OverlayPosition) -> Unit
) {
    var draggedIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableStateOf(0f) }

    // Simple dragging logic
    val itemHeightPx = 250f 

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        itemsIndexed(layers, key = { _, item -> item.id }) { index, layer ->
            val isDragging = draggedIndex == index
            val currentOffset = if (isDragging) dragOffset else 0f
            
            LayerItem(
                layer = layer,
                isDragging = isDragging,
                offset = currentOffset,
                onDragStart = {
                    draggedIndex = index
                    dragOffset = 0f
                },
                onDrag = { delta ->
                    dragOffset += delta
                    val currentIndex = draggedIndex
                    if (currentIndex != null) {
                        if (dragOffset > itemHeightPx / 2 && currentIndex < layers.size - 1) {
                            onReorder(currentIndex, currentIndex + 1)
                            draggedIndex = currentIndex + 1
                            dragOffset -= itemHeightPx
                        } else if (dragOffset < -itemHeightPx / 2 && currentIndex > 0) {
                            onReorder(currentIndex, currentIndex - 1)
                            draggedIndex = currentIndex - 1
                            dragOffset += itemHeightPx
                        }
                    }
                },
                onDragEnd = {
                    draggedIndex = null
                    dragOffset = 0f
                },
                onPositionChange = { onPositionChange(layer.id, it) }
            )
        }
    }
}

@Composable
fun LayerItem(
    layer: OverlayLayer,
    isDragging: Boolean,
    offset: Float,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onPositionChange: (OverlayPosition) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp)
            .graphicsLayer {
                translationY = offset
            }
            .zIndex(if (isDragging) 1f else 0f)
            .shadow(if (isDragging) 8.dp else 0.dp, RoundedCornerShape(8.dp)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.DragHandle,
                contentDescription = "Drag Handle",
                modifier = Modifier
                    .pointerInput(Unit) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { onDragStart() },
                            onDragEnd = { onDragEnd() },
                            onDragCancel = { onDragEnd() },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                onDrag(dragAmount.y)
                            }
                        )
                    }
                    .padding(end = 16.dp)
                    .size(32.dp)
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(layer.name, style = MaterialTheme.typography.titleMedium)
                Text("Type: ${layer.type.name}", style = MaterialTheme.typography.bodySmall)
            }

            PositionDropdown(
                selectedPosition = layer.position,
                onPositionChange = onPositionChange
            )
        }
    }
}

@Composable
fun PositionDropdown(
    selectedPosition: OverlayPosition,
    onPositionChange: (OverlayPosition) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        OutlinedButton(onClick = { expanded = true }) {
            Text(selectedPosition.name)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            OverlayPosition.entries.forEach { position ->
                DropdownMenuItem(
                    text = { Text(position.name) },
                    onClick = {
                        onPositionChange(position)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Preview
@Composable
fun OverlayConfigScreenPreview() {
    val sampleLayers = listOf(
        OverlayLayer(
            id = 0,
            imageBytes = ByteArray(0),
            type = OverlayType.GIF,
            position = OverlayPosition.BOTTOM_RIGHT,
            name = "Cat GIF"
        ),
        OverlayLayer(
            id = 1,
            imageBytes = ByteArray(0),
            type = OverlayType.STATIC,
            position = OverlayPosition.BOTTOM_LEFT,
            name = "Kat Image"
        )
    )
    MaterialTheme {
        Surface {
            OverlayConfigScreenContent(
                layers = sampleLayers,
                hasChanges = { false },
                onApplyChanges = {},
                onDiscardChanges = {},
                onNavigateBack = {},
                onReorder = { _, _ -> },
                onPositionChange = { _, _ -> }
            )
        }
    }
}
