package kdg.be.teamxiv.fourteenstreams.ui.screens

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import kdg.be.teamxiv.fourteenstreams.ui.components.ImagePicker
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kdg.be.teamxiv.fourteenstreams.domain.OverlayLayer
import kdg.be.teamxiv.fourteenstreams.domain.OverlayPosition
import kdg.be.teamxiv.fourteenstreams.domain.OverlayType
import kdg.be.teamxiv.fourteenstreams.ui.viewmodels.OverlayViewModel
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalResourceApi::class)
@Composable
fun OverlayConfigScreen(
    onNavigateBack: () -> Unit,
    viewModel: OverlayViewModel = koinViewModel()
) {
    val layers by viewModel.layers.collectAsState()

    // Default state is empty as requested, no sample data loading needed

    OverlayConfigScreenContent(
        layers = layers,
        hasChanges = { viewModel.hasChanges() },
        onApplyChanges = { viewModel.applyChanges() },
        onDiscardChanges = { viewModel.discardChanges() },
        onNavigateBack = onNavigateBack,
        onReorder = { from, to -> viewModel.reorderLayers(from, to) },
        onPositionChange = { id, pos -> viewModel.updateLayerPosition(id, pos) },
        onAddLayer = { name, bytes -> viewModel.addLayer(name, bytes) },
        onRemoveLayer = { id -> viewModel.removeLayer(id) }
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
    onPositionChange: (Int, OverlayPosition) -> Unit,
    onAddLayer: (String, ByteArray) -> Unit,
    onRemoveLayer: (Int) -> Unit
) {
    var showExitDialog by remember { mutableStateOf(false) }
    var showImagePicker by remember { mutableStateOf(false) }

    if (showImagePicker) {
        ImagePicker { bytes, name ->
            onAddLayer(name, bytes)
            showImagePicker = false
        }
    }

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
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showImagePicker = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Add Layer")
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
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                enabled = layers.isNotEmpty() || hasChanges()
            ) {
                Text("Apply")
            }
        },
        floatingActionButton = {
            if (layers.isEmpty()) {
                FloatingActionButton(onClick = { showImagePicker = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add First Layer")
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (layers.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("No layers added yet.", style = MaterialTheme.typography.bodyLarge)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Add a layer to start customizing your overlay.", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { showImagePicker = true }) {
                        Text("Add Layer")
                    }
                }
            } else {
                ReorderableLayerList(
                    layers = layers,
                    onReorder = onReorder,
                    onPositionChange = onPositionChange,
                    onRemoveLayer = onRemoveLayer
                )
            }
        }
    }
}

@Composable
fun ReorderableLayerList(
    layers: List<OverlayLayer>,
    onReorder: (Int, Int) -> Unit,
    onPositionChange: (Int, OverlayPosition) -> Unit,
    onRemoveLayer: (Int) -> Unit
) {
    var draggedIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableStateOf(0f) }

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        itemsIndexed(layers, key = { _, item -> item.id }) { index, layer ->
            val isDragging = draggedIndex == index
            
            // Reordering logic improved
            val onDrag = { delta: Float ->
                dragOffset += delta
                val currentIndex = draggedIndex
                if (currentIndex != null) {
                    val threshold = 100f // Adjusted threshold for better feel
                    if (dragOffset > threshold && currentIndex < layers.size - 1) {
                        onReorder(currentIndex, currentIndex + 1)
                        draggedIndex = currentIndex + 1
                        dragOffset -= 150f // Approximate height of item
                    } else if (dragOffset < -threshold && currentIndex > 0) {
                        onReorder(currentIndex, currentIndex - 1)
                        draggedIndex = currentIndex - 1
                        dragOffset += 150f
                    }
                }
            }

            LayerItem(
                layer = layer,
                isDragging = isDragging,
                offset = if (isDragging) dragOffset else 0f,
                onDragStart = {
                    draggedIndex = index
                    dragOffset = 0f
                },
                onDrag = onDrag,
                onDragEnd = {
                    draggedIndex = null
                    dragOffset = 0f
                },
                onPositionChange = { onPositionChange(layer.id, it) },
                onRemove = { onRemoveLayer(layer.id) }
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
    onPositionChange: (OverlayPosition) -> Unit,
    onRemove: () -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Layer") },
            text = { Text("Are you sure you want to delete '${layer.name}'?") },
            confirmButton = {
                TextButton(onClick = {
                    onRemove()
                    showDeleteConfirm = false
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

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

            IconButton(onClick = { showDeleteConfirm = true }) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
            }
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
                onPositionChange = { _, _ -> },
                onAddLayer = { _, _ -> },
                onRemoveLayer = { _ -> }
            )
        }
    }
}
