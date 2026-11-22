package app.recit.ui.importer

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.recit.data.BookDraft
import app.recit.data.BookRepository
import app.recit.data.local.LocalFolderScanner
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface ImportState {
    data object PickFolder : ImportState
    data class Scanning(val done: Int, val total: Int) : ImportState
    data class Editing(val draft: BookDraft) : ImportState
    data object Saving : ImportState
    data object Done : ImportState
    data class Error(val message: String) : ImportState
}

@HiltViewModel
class ImportViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val scanner: LocalFolderScanner,
    private val repository: BookRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<ImportState>(ImportState.PickFolder)
    val state: StateFlow<ImportState> = _state.asStateFlow()

    fun onFolderPicked(uri: Uri) {
        // Accès conservé après redémarrage : les fichiers sont lus directement dans ce dossier.
        runCatching {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        _state.value = ImportState.Scanning(0, 0)
        viewModelScope.launch {
            _state.value = try {
                val draft = scanner.scan(uri) { done, total -> _state.value = ImportState.Scanning(done, total) }
                ImportState.Editing(draft)
            } catch (e: LocalFolderScanner.EmptyFolderException) {
                ImportState.Error(e.message ?: "Dossier vide.")
            } catch (e: Exception) {
                ImportState.Error("Lecture du dossier impossible : ${e.message}")
            }
        }
    }

    fun update(draft: BookDraft) {
        if (_state.value is ImportState.Editing) _state.value = ImportState.Editing(draft)
    }

    fun reset() {
        _state.value = ImportState.PickFolder
    }

    fun save() {
        val draft = (_state.value as? ImportState.Editing)?.draft ?: return
        if (draft.title.isBlank()) return
        _state.value = ImportState.Saving
        viewModelScope.launch {
            repository.addBook(draft)
            _state.value = ImportState.Done
        }
    }
}
