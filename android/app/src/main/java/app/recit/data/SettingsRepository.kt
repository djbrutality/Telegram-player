package app.recit.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "settings")

enum class LibrarySort { LAST_PLAYED, TITLE, AUTHOR }

data class Settings(
    val skipBackSec: Int = 10,
    val skipForwardSec: Int = 10,
    val librarySort: LibrarySort = LibrarySort.LAST_PLAYED,
    val libraryGrid: Boolean = true,
)

@Singleton
class SettingsRepository @Inject constructor(@ApplicationContext private val context: Context) {

    private object Keys {
        val skipBack = intPreferencesKey("skip_back_sec")
        val skipForward = intPreferencesKey("skip_forward_sec")
        val sort = stringPreferencesKey("library_sort")
        val grid = intPreferencesKey("library_grid")
    }

    val settings: Flow<Settings> = context.dataStore.data.map { p ->
        Settings(
            skipBackSec = p[Keys.skipBack] ?: 10,
            skipForwardSec = p[Keys.skipForward] ?: 10,
            librarySort = p[Keys.sort]?.let { runCatching { LibrarySort.valueOf(it) }.getOrNull() } ?: LibrarySort.LAST_PLAYED,
            libraryGrid = (p[Keys.grid] ?: 1) == 1,
        )
    }

    suspend fun setSkipBack(sec: Int) = context.dataStore.edit { it[Keys.skipBack] = sec }
    suspend fun setSkipForward(sec: Int) = context.dataStore.edit { it[Keys.skipForward] = sec }
    suspend fun setLibrarySort(sort: LibrarySort) = context.dataStore.edit { it[Keys.sort] = sort.name }
    suspend fun setLibraryGrid(grid: Boolean) = context.dataStore.edit { it[Keys.grid] = if (grid) 1 else 0 }

    companion object {
        val SKIP_CHOICES = listOf(10, 15, 30)
    }
}
