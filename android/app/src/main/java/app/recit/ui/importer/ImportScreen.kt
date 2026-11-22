package app.recit.ui.importer

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.recit.ui.edit.BookEditor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportScreen(viewModel: ImportViewModel, onDone: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) viewModel.onFolderPicked(uri)
    }
    LaunchedEffect(state) { if (state is ImportState.Done) onDone() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Importer un livre") },
                navigationIcon = {
                    IconButton(onClick = onDone) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour") }
                },
                actions = {
                    val editing = state as? ImportState.Editing
                    if (editing != null) {
                        TextButton(onClick = viewModel::save, enabled = editing.draft.title.isNotBlank()) { Text("Valider") }
                    }
                },
            )
        },
    ) { padding ->
        when (val s = state) {
            ImportState.PickFolder -> Centered(Modifier.padding(padding)) {
                Text("Depuis un dossier du téléphone", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Choisissez le dossier qui contient les fichiers audio du livre (un MP3 par chapitre, ou un M4B). " +
                        "Les chapitres sont triés automatiquement ; vous pourrez tout vérifier avant de valider.",
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(20.dp))
                Button(onClick = { picker.launch(null) }) { Text("Choisir un dossier") }
                Spacer(Modifier.height(12.dp))
                Text(
                    "L'import depuis Telegram arrive à l'étape suivante.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            is ImportState.Scanning -> Centered(Modifier.padding(padding)) {
                Text("Lecture des fichiers…", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(16.dp))
                if (s.total > 0) {
                    LinearProgressIndicator(progress = { s.done.toFloat() / s.total }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Text("${s.done} / ${s.total}")
                } else {
                    CircularProgressIndicator()
                }
            }
            is ImportState.Editing -> BookEditor(s.draft, viewModel::update, Modifier.padding(padding))
            ImportState.Saving, ImportState.Done -> Centered(Modifier.padding(padding)) { CircularProgressIndicator() }
            is ImportState.Error -> Centered(Modifier.padding(padding)) {
                Text(s.message, textAlign = TextAlign.Center)
                Spacer(Modifier.height(16.dp))
                OutlinedButton(onClick = { viewModel.reset() }) { Text("Choisir un autre dossier") }
            }
        }
    }
}

@Composable
private fun Centered(modifier: Modifier, content: @Composable () -> Unit) {
    Column(
        modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) { content() }
}
