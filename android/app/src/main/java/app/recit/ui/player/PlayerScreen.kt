package app.recit.ui.player

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.recit.core.TimeFormat
import app.recit.ui.components.Cover
import app.recit.ui.components.SkipIcon

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    viewModel: PlayerViewModel,
    onClose: () -> Unit,
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    var showChapters by rememberSaveable { mutableStateOf(false) }
    var endDismissed by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        ui?.bookTitle.orEmpty(),
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Fermer le lecteur")
                    }
                },
            )
        },
    ) { padding ->
        val state = ui
        if (state == null) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) { Text("Aucune lecture en cours", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            return@Scaffold
        }

        LaunchedEffect(state.ended) { if (!state.ended) endDismissed = false }

        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(8.dp))
            // Glisser vers le haut sur la couverture ouvre la liste des chapitres.
            Cover(
                state.coverPath,
                state.bookTitle,
                Modifier
                    .widthIn(max = 340.dp)
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        var total = 0f
                        detectVerticalDragGestures(
                            onDragStart = { total = 0f },
                            onDragEnd = { if (total < -120f) showChapters = true },
                        ) { _, dy -> total += dy }
                    },
                corner = 12.dp,
            )
            Spacer(Modifier.height(20.dp))
            Text(
                state.bookTitle,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (state.author.isNotBlank()) {
                Text(state.author, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(12.dp))
            Text(
                state.chapterTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "Chapitre ${state.chapterIndex + 1} sur ${state.chapterCount}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))

            ChapterProgress(state, onSeek = viewModel::seekInChapter)

            Text(
                TimeFormat.bookRemaining(state.bookRemainingMs),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = viewModel::previousChapter, modifier = Modifier.size(52.dp)) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Chapitre précédent", modifier = Modifier.size(34.dp))
                }
                IconButton(onClick = viewModel::skipBack, modifier = Modifier.size(56.dp)) {
                    SkipIcon(state.skipBackSec, forward = false, size = 38.dp)
                }
                FilledIconButton(onClick = viewModel::togglePlayPause, modifier = Modifier.size(76.dp)) {
                    Icon(
                        if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (state.isPlaying) "Pause" else "Lecture",
                        modifier = Modifier.size(44.dp),
                    )
                }
                IconButton(onClick = viewModel::skipForward, modifier = Modifier.size(56.dp)) {
                    SkipIcon(state.skipForwardSec, forward = true, size = 38.dp)
                }
                IconButton(onClick = viewModel::nextChapter, modifier = Modifier.size(52.dp)) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Chapitre suivant", modifier = Modifier.size(34.dp))
                }
            }
            Spacer(Modifier.height(16.dp))

            // Rangée d'outils (vitesse, minuterie et signets arrivent à l'étape 4).
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                TextButton(onClick = { showChapters = true }) {
                    Icon(Icons.AutoMirrored.Rounded.List, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text("Chapitres")
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        if (showChapters) {
            ChapterListSheet(
                chapters = state.chapters,
                currentIndex = state.chapterIndex,
                currentPositionMs = state.chapterPositionMs,
                onSelect = { index ->
                    viewModel.playChapter(index)
                    showChapters = false
                },
                onDismiss = { showChapters = false },
            )
        }

        if (state.ended && state.bookFinished && !endDismissed) {
            AlertDialog(
                onDismissRequest = { endDismissed = true },
                title = { Text("Livre terminé") },
                text = { Text("Vous avez fini « ${state.bookTitle} ».") },
                confirmButton = {
                    TextButton(onClick = viewModel::restartBook) { Text("Recommencer") }
                },
                dismissButton = {
                    TextButton(onClick = {
                        endDismissed = true
                        viewModel.stop()
                        onClose()
                    }) { Text("Bibliothèque") }
                },
            )
        }
    }
}

/** Barre du chapitre (pas du livre), déplaçable, avec temps écoulé et restant du chapitre. */
@Composable
private fun ChapterProgress(state: NowPlayingUi, onSeek: (Long) -> Unit) {
    var dragging by remember { mutableStateOf<Float?>(null) }
    val duration = state.chapterDurationMs.coerceAtLeast(1)
    val value = dragging ?: (state.chapterPositionMs.toFloat() / duration).coerceIn(0f, 1f)
    val shownPosition = (value * duration).toLong()

    Slider(
        value = value,
        onValueChange = { dragging = it },
        onValueChangeFinished = {
            dragging?.let { onSeek((it * duration).toLong()) }
            dragging = null
        },
        modifier = Modifier.fillMaxWidth(),
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(TimeFormat.clock(shownPosition), style = MaterialTheme.typography.labelMedium)
        Text("-" + TimeFormat.clock(duration - shownPosition), style = MaterialTheme.typography.labelMedium)
    }
}
