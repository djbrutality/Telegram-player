package app.recit.di

import android.content.Context
import androidx.room.Room
import app.recit.data.db.BookDao
import app.recit.data.db.RecitDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): RecitDatabase =
        Room.databaseBuilder(context, RecitDatabase::class.java, "recit.db").build()

    @Provides
    fun bookDao(db: RecitDatabase): BookDao = db.bookDao()
}
