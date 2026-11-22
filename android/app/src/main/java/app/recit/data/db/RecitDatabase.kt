package app.recit.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [BookEntity::class, ChapterEntity::class, ProgressEntity::class, BookmarkEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class RecitDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao
}
