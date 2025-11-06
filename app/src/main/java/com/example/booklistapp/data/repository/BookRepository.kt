package com.example.booklistapp.data.repository

import android.util.Log
import com.example.booklistapp.data.local.BookDao
import com.example.booklistapp.data.model.Book
import com.example.booklistapp.data.network.OpenLibraryApi
import com.example.booklistapp.data.network.model.ApiBook
import com.example.booklistapp.data.network.model.BooksResponse
import io.reactivex.rxjava3.core.Completable
import io.reactivex.rxjava3.core.Flowable
import io.reactivex.rxjava3.core.Maybe
import io.reactivex.rxjava3.core.Single
import io.reactivex.rxjava3.schedulers.Schedulers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Repository pattern implementation for books data management.
 * 
 * Acts as a single source of truth for book data, providing both:
 * - Flow-based methods for Compose UI integration
 * - RxJava reactive streams for advanced reactive programming
 * 
 * Implements the following patterns:
 * - Single source of truth
 * - Stale-while-revalidate caching strategy
 * - Reactive stream composition with RxJava operators
 * 
 * @property api Network API interface for fetching books from remote source
 * @property bookDao Local database access object for caching
 */
@Singleton
class BookRepository @Inject constructor(
    private val api: OpenLibraryApi,
    private val bookDao: BookDao
) {

    companion object {
        private const val TAG = "BookRepository"
        private val IO_SCHEDULER = Schedulers.io()
    }

    // ============================================================================
    // Flow-based methods (for Compose UI integration)
    // ============================================================================

    /**
     * Fetches books as Flow for Compose integration.
     * 
     * This Flow emits cached books from Room with automatic thread management.
     * Emits empty list on error to maintain reactive stream.
     * 
     * @return Flow that emits list of books, automatically handles thread boundaries
     */
    fun getBooksFlow(): Flow<List<Book>> {
        return bookDao.getAllBooksFlow()
            .catch { e ->
                Log.e(TAG, "Error fetching books from database", e)
                emit(emptyList())
            }
            .flowOn(Dispatchers.IO)
    }

    /**
     * Gets a single book by key using Flow.
     * 
     * @param key Unique identifier for the book (e.g., "/works/OL123W")
     * @return Flow that emits the book or null if not found
     */
    fun getBookByKey(key: String): Flow<Book?> {
        return bookDao.getBookByKey(key)
            .catch { e ->
                Log.e(TAG, "Error fetching book by key: $key", e)
                emit(null)
            }
            .flowOn(Dispatchers.IO)
    }

    // ============================================================================
    // RxJava reactive stream methods
    // ============================================================================

    /**
     * Forces a refresh of the book list from API using RxJava reactive streams.
     * 
     * This method demonstrates proper reactive programming patterns:
     * - Uses RxJava operators (map, flatMap, andThen) for data transformation
     * - Proper scheduler usage for I/O operations
     * - Error handling through reactive streams
     * - No blocking calls in reactive chain
     * 
     * Flow:
     * 1. Fetch books from API (Single<BooksResponse>)
     * 2. Transform API response to domain models (map operator)
     * 3. Save to local database (flatMap + andThen)
     * 4. Return the list of books
     * 
     * @return Single that emits list of fetched books, or error if fetch/parsing fails
     */
    fun refreshBooksRx(): Single<List<Book>> {
        return api.getWantToReadBooksRx()
            .subscribeOn(IO_SCHEDULER)
            .observeOn(IO_SCHEDULER)
            .map(::transformApiResponseToBooks)
            .flatMap { books ->
                saveBooksToDatabase(books)
                    .andThen(Single.just(books))
            }
            .doOnSuccess { books ->
                Log.d(TAG, "Successfully refreshed ${books.size} books")
            }
            .doOnError { error ->
                Log.e(TAG, "Failed to refresh books from API", error)
            }
    }

    /**
     * Transforms API response to domain models.
     * Filters out invalid entries gracefully.
     */
    private fun transformApiResponseToBooks(response: BooksResponse): List<Book> {
        return response.readingLogEntries.mapNotNull { entry ->
            try {
                val apiBook = ApiBook.fromReadingLogEntry(entry)
                apiBook.toBook()
            } catch (e: Exception) {
                Log.w(TAG, "Failed to parse book entry: ${entry.work.key}", e)
                null
            }
        }
    }

    /**
     * Saves books to local database.
     */
    private fun saveBooksToDatabase(books: List<Book>): Completable {
        return bookDao.insertBooksRx(books)
    }

    /**
     * Gets books as RxJava Flowable for reactive streams.
     * 
     * Emits the current list of cached books and updates when database changes.
     * 
     * @return Flowable that emits list of books from database, updates on changes
     */
    fun getBooksRx(): Flowable<List<Book>> {
        return bookDao.getAllBooksRx()
            .subscribeOn(IO_SCHEDULER)
            .observeOn(IO_SCHEDULER)
    }

    /**
     * Gets a single book by key using RxJava Maybe.
     * 
     * Maybe is the appropriate reactive type for 0 or 1 item emissions:
     * - Emits the book if found
     * - Completes empty if not found (no error)
     * 
     * @param key Unique identifier for the book (e.g., "/works/OL123W")
     * @return Maybe that emits the book if found, or completes empty if not found
     */
    fun getBookByKeyRx(key: String): Maybe<Book> {
        return bookDao.getBookByKeyRx(key)
            .subscribeOn(IO_SCHEDULER)
            .observeOn(IO_SCHEDULER)
    }

    /**
     * Clears all cached books from the local database using RxJava.
     * 
     * @return Completable that completes when books are cleared successfully
     */
    fun clearAllBooksRx(): Completable {
        return bookDao.deleteAllBooksRx()
            .subscribeOn(IO_SCHEDULER)
            .observeOn(IO_SCHEDULER)
            .doOnComplete {
                Log.d(TAG, "All books cleared from cache")
            }
            .doOnError { error ->
                Log.e(TAG, "Failed to clear books from database", error)
            }
    }

    // ============================================================================
    // Suspend function methods (for Coroutines/Flow compatibility)
    // ============================================================================

    /**
     * Forces a refresh of the book list from API (suspend function for Coroutines compatibility).
     * 
     * Internally uses RxJava reactive streams and converts to suspend function.
     * This method bridges RxJava and Coroutines for backward compatibility.
     * 
     * @return List of fetched books
     * @throws Exception if network request or database operation fails
     */
    suspend fun refreshBooks(): List<Book> = withContext(Dispatchers.IO) {
        try {
            refreshBooksRx().blockingGet()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to refresh books from API", e)
            throw e
        }
    }

    /**
     * Clears all cached books from the local database.
     * 
     * Useful for:
     * - Testing scenarios
     * - Debugging cache issues
     * - Forcing a complete data refresh
     * 
     * @throws Exception if database operation fails
     */
    suspend fun clearAllBooks() = withContext(Dispatchers.IO) {
        try {
            bookDao.deleteAllBooks()
            Log.d(TAG, "All books cleared from cache")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to clear books from database", e)
            throw e
        }
    }
}

/**
 * Extension function to convert ApiBook to domain Book model.
 */
private fun ApiBook.toBook(): Book {
    return Book(
        key = key,
        title = title,
        author = authors.joinToString(separator = ", "),
        firstPublishYear = firstPublishYear,
        coverUrl = coverUrl
    )
}

