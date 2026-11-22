package app.recit.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Icône « −N s » / « +N s » : flèche circulaire avec le nombre de secondes au centre. */
@Composable
fun SkipIcon(seconds: Int, forward: Boolean, size: Dp = 36.dp) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Icon(
            Icons.Rounded.Replay,
            contentDescription = if (forward) "Avancer de $seconds secondes" else "Reculer de $seconds secondes",
            modifier = Modifier
                .size(size)
                .graphicsLayer { scaleX = if (forward) -1f else 1f },
        )
        Text(
            "$seconds",
            fontSize = (size.value * 0.26f).sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.graphicsLayer { translationY = size.toPx() * 0.04f },
        )
    }
}
