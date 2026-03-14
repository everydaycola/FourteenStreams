package kdg.be.teamxiv.fourteenstreams.ui.components

import androidx.compose.runtime.Composable

@Composable
expect fun ImagePicker(onImageSelected: (ByteArray, String) -> Unit)
