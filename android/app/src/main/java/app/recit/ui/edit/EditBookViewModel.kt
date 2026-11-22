package app.recit.ui.edit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.recit.data.BookDraft
import app.recit.data.BookRepository
import app.recit.data.DraftChapter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class EditBookViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val repository: BookRepository,
) : ViewModel() {

    private val bookId: Long = checkNotNull(savedState["bookId"])

    private val _draft = MutableStateFlow<BookDraft?>(null)
    val draft: StateFlow<BookDraft?> = _draft.asStateFlow()

    private val _saved = MutableStateFlow(false)
    val saved: StateFlow<Boolean> = _saved.asStateFlow()

    init {
        viewModelScope.launch {
            val detail = repository.getDetail(bookId) ?: return@launch
            _draft.value = BookDraft(
                title = detail.book.title,
                author = detail.book.author,
                narrator = detail.book.narrator,
                coverPath = detail.book.coverPath,
                chapters = detail.chapters.map { DraftChapter(title = it.title, durationMs = it.durationMs, fileName = "") },
            )
        }
    }

    fun update(draft: BookDraft) {
        _draft.value = draft
    }

    fun save() {
        val d = _draft.value ?: return
        viewModelScope.launch {
            repository.updateInfo(bookId, d.title, d.author, d.narrator, d.chapters.map { it.title })
            _saved.value = true
        }
    }
}
