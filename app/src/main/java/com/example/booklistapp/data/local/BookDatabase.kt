package com.example.booklistapp.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.booklistapp.data.model.Book

@Database(
    entities = [Book::class],
    version = 1,
    exportSchema = false
)
abstract class BookDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao
}

