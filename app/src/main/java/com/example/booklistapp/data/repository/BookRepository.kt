package com.example.booklistapp.data.repository

import com.example.booklistapp.data.local.BookDao
import com.example.booklistapp.data.model.Book
import com.example.booklistapp.data.network.OpenLibraryApi
import com.example.booklistapp.data.network.model.ApiBook
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import android.util.Log
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Repository pattern implementation for books data management.
 * Acts as a single source of truth for book data.
 * 
 * @property api Network API interface for fetching books
 * @property bookDao Local database access object
 */
@Singleton
class BookRepository @Inject constructor(
    private val api: OpenLibraryApi,
    private val bookDao: BookDao
) {

    /**
     * Fetches books as Flow for Compose integration.
     * This Flow emits cached books from Room with automatic thread management.
     * 
     * @return Flow that emits list of books, automatically handles thread boundaries
     */
    fun getBooksFlow(): Flow<List<Book>> {
        return bookDao.getAllBooksFlow()
            .catch { e ->
                Log.e("BookRepository", "Error fetching books from database", e)
                emit(emptyList())
            }
            .flowOn(Dispatchers.IO)
    }

    /**
     * Gets a single book by key.
     * 
     * @param key Unique identifier for the book
     * @return Flow that emits the book or null if not found
     */
    fun getBookByKey(key: String): Flow<Book?> {
        return bookDao.getBookByKey(key)
            .catch { e ->
                Log.e("BookRepository", "Error fetching book by key: $key", e)
                emit(null)
            }
            .flowOn(Dispatchers.IO)
    }

    /**
     * Forces a refresh of the book list from API.
     * Uses stale-while-revalidate pattern: shows cached data immediately while fetching fresh data.
     * 
     * @return List of fetched books
     * @throws Exception if network request fails
     */
    suspend fun refreshBooks(): List<Book> = withContext(Dispatchers.IO) {
        try {
            val response = api.getWantToReadBooksRx().blockingGet()
            
            val books = response.readingLogEntries.mapNotNull { entry ->
                try {
                    val apiBook = ApiBook.fromReadingLogEntry(entry)
                    Book(
                        key = apiBook.key,
                        title = apiBook.title,
                        author = apiBook.authors.joinToString(", "),
                        firstPublishYear = apiBook.firstPublishYear,
                        coverUrl = apiBook.coverUrl
                    )
                } catch (e: Exception) {
                    Log.w("BookRepository", "Failed to parse book entry: ${entry.work.key}", e)
                    null // Skip invalid entries
                }
            }
            
            bookDao.insertBooks(books)
            Log.d("BookRepository", "Successfully refreshed ${books.size} books")
            books
        } catch (e: Exception) {
            Log.e("BookRepository", "Failed to refresh books from API", e)
            throw e
        }
    }

    /**
     * Clears all cached books from the local database.
     * Useful for testing, debugging, or forcing a complete refresh.
     */
    suspend fun clearAllBooks() = withContext(Dispatchers.IO) {
        try {
            bookDao.deleteAllBooks()
            Log.d("BookRepository", "All books cleared from cache")
        } catch (e: Exception) {
            Log.e("BookRepository", "Failed to clear books from database", e)
            throw e
        }
    }
}

