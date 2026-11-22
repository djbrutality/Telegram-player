package app.recit.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.recit.data.BookRepository
import app.recit.data.BookStatus
import app.recit.data.LibraryBook
import app.recit.data.LibrarySort
import app.recit.data.SettingsRepository
import app.recit.playback.PlayerConnection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class LibraryFilter(val label: String) {
    ALL("Tous"),
    IN_PROGRESS("En cours"),
    NOT_STARTED("Non commencés"),
    FINISHED("Terminés"),
}

data class LibraryUi(
    val books: List<LibraryBook> = emptyList(),
    val filter: LibraryFilter = LibraryFilter.ALL,
    val sort: LibrarySort = LibrarySort.LAST_PLAYED,
    val grid: Boolean = true,
    val isEmpty: Boolean = false,
    val loaded: Boolean = false,
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val repository: BookRepository,
    private val settings: SettingsRepository,
    private val connection: PlayerConnection,
) : ViewModel() {

    private val filter = MutableStateFlow(LibraryFilter.ALL)

    val ui: StateFlow<LibraryUi> =
        combine(repository.observeLibrary(), filter, settings.settings) { all, f, s ->
            val filtered = all.filter {
                when (f) {
                    LibraryFilter.ALL -> true
                    LibraryFilter.IN_PROGRESS -> it.status == BookStatus.IN_PROGRESS
                    LibraryFilter.NOT_STARTED -> it.status == BookStatus.NOT_STARTED
                    LibraryFilter.FINISHED -> it.status == BookStatus.FINISHED
                }
            }
            val sorted = when (s.librarySort) {
                LibrarySort.LAST_PLAYED -> filtered.sortedByDescending { it.book.lastPlayedAt ?: it.book.addedAt }
                LibrarySort.TITLE -> filtered.sortedBy { it.book.title.lowercase() }
                LibrarySort.AUTHOR -> filtered.sortedWith(compareBy({ it.book.author.lowercase() }, { it.book.title.lowercase() }))
            }
            LibraryUi(sorted, f, s.librarySort, s.libraryGrid, isEmpty = all.isEmpty(), loaded = true)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUi())

    fun setFilter(f: LibraryFilter) {
        filter.value = f
    }

    fun setSort(sort: LibrarySort) = viewModelScope.launch { settings.setLibrarySort(sort) }
    fun setGrid(grid: Boolean) = viewModelScope.launch { settings.setLibraryGrid(grid) }

    fun play(bookId: Long) = connection.playBook(bookId)

    fun setFinished(bookId: Long, finished: Boolean) = viewModelScope.launch {
        if (connection.state.value.bookId == bookId) connection.stop()
        repository.setFinished(bookId, finished)
    }

    fun delete(bookId: Long) = viewModelScope.launch {
        if (connection.state.value.bookId == bookId) connection.stop()
        repository.deleteBook(bookId)
    }
}
