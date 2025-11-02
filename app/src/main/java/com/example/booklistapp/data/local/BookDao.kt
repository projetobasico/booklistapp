package com.example.booklistapp.data.local

import com.example.booklistapp.data.model.Book
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {
    
    @Query("SELECT * FROM books ORDER BY cachedAt DESC")
    fun getAllBooksFlow(): Flow<List<Book>>
    
    @Query("SELECT * FROM books WHERE `key` = :key LIMIT 1")
    fun getBookByKey(key: String): Flow<Book?>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBook(book: Book)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooks(books: List<Book>)
    
    @Query("DELETE FROM books")
    suspend fun deleteAllBooks()
}

