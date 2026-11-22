package app.recit.ui.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.recit.core.ChapterNaming
import app.recit.core.TimeFormat
import app.recit.data.BookDraft
import app.recit.ui.components.Cover

/** Formulaire commun à l'import et à la modification : infos du livre et noms des chapitres. */
@Composable
fun BookEditor(
    draft: BookDraft,
    onChange: (BookDraft) -> Unit,
    modifier: Modifier = Modifier,
    showFileNames: Boolean = true,
) {
    LazyColumn(modifier, contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 120.dp)) {
        item {
            Row(verticalAlignment = Alignment.Top) {
                Cover(draft.coverPath, draft.title, Modifier.size(112.dp))
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text("${draft.chapters.size} chapitres", style = MaterialTheme.typography.titleSmall)
                    Text(
                        TimeFormat.duration(draft.totalDurationMs),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = draft.title,
                onValueChange = { onChange(draft.copy(title = it)) },
                label = { Text("Titre") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = draft.author,
                onValueChange = { onChange(draft.copy(author = it)) },
                label = { Text("Auteur") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = draft.narrator,
                onValueChange = { onChange(draft.copy(narrator = it)) },
                label = { Text("Narrateur") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Chapitres", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = {
                    onChange(draft.copy(chapters = draft.chapters.mapIndexed { i, c -> c.copy(title = ChapterNaming.defaultTitle(i)) }))
                }) { Text("Renuméroter") }
            }
        }
        itemsIndexed(draft.chapters) { index, chapter ->
            Column(Modifier.padding(vertical = 4.dp)) {
                OutlinedTextField(
                    value = chapter.title,
                    onValueChange = { value ->
                        onChange(draft.copy(chapters = draft.chapters.toMutableList().also { it[index] = chapter.copy(title = value) }))
                    },
                    label = { Text("${index + 1} · ${TimeFormat.clock(chapter.durationMs)}") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (showFileNames && chapter.fileName.isNotBlank()) {
                    Text(
                        chapter.fileName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 4.dp, top = 2.dp),
                    )
                }
            }
        }
    }
}
