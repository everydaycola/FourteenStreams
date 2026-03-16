package kdg.be.teamxiv.fourteenstreams.ui.components.input

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.dp

@Composable
fun ActionButton(
    painter: Painter,
    onClick: () -> Unit,
    enabled: Boolean = true,
    contentDescription: String? = null
) {
    Surface(
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.8f),
        shadowElevation = 4.dp,
        modifier = Modifier.size(56.dp)
    ) {
        IconButton(
            onClick = onClick,
            enabled = enabled
        ) {
            Icon(
                painter = painter,
                contentDescription = contentDescription,
                modifier = Modifier.size(30.dp),
                tint = if (enabled) Color.Black else Color.Gray
            )
        }
    }
}