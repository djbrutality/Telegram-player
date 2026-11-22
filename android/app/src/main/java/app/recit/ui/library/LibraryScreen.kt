package app.recit.ui.library

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.recit.core.TimeFormat
import app.recit.data.BookStatus
import app.recit.data.LibraryBook
import app.recit.data.LibrarySort
import app.recit.ui.components.Cover

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    onOpenPlayer: () -> Unit,
    onImport: () -> Unit,
    onEdit: (Long) -> Unit,
    onSettings: () -> Unit,
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    var sortMenu by remember { mutableStateOf(false) }
    var menuFor by remember { mutableStateOf<LibraryBook?>(null) }
    var confirmDelete by remember { mutableStateOf<LibraryBook?>(null) }

    val onPlay: (LibraryBook) -> Unit = { item ->
        viewModel.play(item.book.id)
        onOpenPlayer()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bibliothèque") },
                actions = {
                    IconButton(onClick = { viewModel.setGrid(!ui.grid) }) {
                        Icon(
                            if (ui.grid) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                            contentDescription = if (ui.grid) "Afficher en liste" else "Afficher en grille",
                        )
                    }
                    Box {
                        IconButton(onClick = { sortMenu = true }) { Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Trier") }
                        DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                            listOf(
                                LibrarySort.LAST_PLAYED to "Dernière écoute",
                                LibrarySort.TITLE to "Titre",
                                LibrarySort.AUTHOR to "Auteur",
                            ).forEach { (sort, label) ->
                                DropdownMenuItem(
                                    text = { Text(if (ui.sort == sort) "✓  $label" else "     $label") },
                                    onClick = {
                                        viewModel.setSort(sort)
                                        sortMenu = false
                                    },
                                )
                            }
                        }
                    }
                    IconButton(onClick = onSettings) { Icon(Icons.Rounded.Settings, contentDescription = "Réglages") }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onImport) { Icon(Icons.Rounded.Add, contentDescription = "Importer un livre") }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (ui.loaded && ui.isEmpty) {
                EmptyLibrary(onImport)
                return@Column
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LibraryFilter.entries.forEach { f ->
                    FilterChip(selected = ui.filter == f, onClick = { viewModel.setFilter(f) }, label = { Text(f.label) })
                }
            }
            if (ui.grid) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(150.dp),
                    contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    items(ui.books, key = { it.book.id }) { item ->
                        BookMenuAnchor(item, menuFor, onDismiss = { menuFor = null }, viewModel, onEdit, onAskDelete = { confirmDelete = it }) {
                            GridBook(item, onClick = { onPlay(item) }, onLongClick = { menuFor = item })
                        }
                    }
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = 96.dp)) {
                    items(ui.books, key = { it.book.id }) { item ->
                        BookMenuAnchor(item, menuFor, onDismiss = { menuFor = null }, viewModel, onEdit, onAskDelete = { confirmDelete = it }) {
                            ListBook(item, onClick = { onPlay(item) }, onLongClick = { menuFor = item })
                        }
                    }
                }
            }
        }
    }

    confirmDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Supprimer le livre ?") },
            text = { Text("« ${item.book.title} » sera retiré de la bibliothèque. Les fichiers audio d'origine ne sont pas effacés.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(item.book.id)
                    confirmDelete = null
                }) { Text("Supprimer") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("Annuler") } },
        )
    }
}

@Composable
private fun BookMenuAnchor(
    item: LibraryBook,
    menuFor: LibraryBook?,
    onDismiss: () -> Unit,
    viewModel: LibraryViewModel,
    onEdit: (Long) -> Unit,
    onAskDelete: (LibraryBook) -> Unit,
    content: @Composable () -> Unit,
) {
    Box {
        content()
        DropdownMenu(expanded = menuFor?.book?.id == item.book.id, onDismissRequest = onDismiss) {
            DropdownMenuItem(text = { Text("Modifier les infos et les chapitres") }, onClick = {
                onDismiss()
                onEdit(item.book.id)
            })
            if (item.status != BookStatus.FINISHED) {
                DropdownMenuItem(text = { Text("Marquer comme terminé") }, onClick = {
                    onDismiss()
                    viewModel.setFinished(item.book.id, true)
                })
            }
            if (item.status != BookStatus.NOT_STARTED) {
                DropdownMenuItem(text = { Text("Marquer comme non commencé") }, onClick = {
                    onDismiss()
                    viewModel.setFinished(item.book.id, false)
                })
            }
            DropdownMenuItem(text = { Text("Supprimer") }, onClick = {
                onDismiss()
                onAskDelete(item)
            })
        }
    }
}

private fun statusLine(item: LibraryBook): String = when (item.status) {
    BookStatus.FINISHED -> "Terminé"
    BookStatus.NOT_STARTED -> "Non commencé · ${TimeFormat.duration(item.book.totalDurationMs)}"
    BookStatus.IN_PROGRESS -> TimeFormat.bookRemaining(item.remainingMs(item.book.speed ?: 1f))
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GridBook(item: LibraryBook, onClick: () -> Unit, onLongClick: () -> Unit) {
    Column(Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)) {
        Cover(item.book.coverPath, item.book.title, Modifier.fillMaxWidth())
        if (item.status == BookStatus.IN_PROGRESS) {
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(progress = { item.fraction }, modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(6.dp))
        Text(item.book.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(
            statusLine(item),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ListBook(item: LibraryBook, onClick: () -> Unit, onLongClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Cover(item.book.coverPath, item.book.title, Modifier.size(72.dp), corner = 6.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(item.book.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (item.book.author.isNotBlank()) {
                Text(item.book.author, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            Spacer(Modifier.height(4.dp))
            if (item.status == BookStatus.IN_PROGRESS) {
                LinearProgressIndicator(progress = { item.fraction }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
            }
            Text(statusLine(item), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun EmptyLibrary(onImport: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Aucun livre pour l'instant", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Text(
            "Importez un dossier contenant les fichiers audio d'un livre (un fichier par chapitre).",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        Button(onClick = onImport) { Text("Importer un livre") }
    }
}
