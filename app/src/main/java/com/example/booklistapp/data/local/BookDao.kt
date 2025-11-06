package com.example.booklistapp.data.local

import androidx.room.*
import com.example.booklistapp.data.model.Book
import io.reactivex.rxjava3.core.Completable
import io.reactivex.rxjava3.core.Flowable
import io.reactivex.rxjava3.core.Maybe
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object (DAO) for book database operations.
 * 
 * Provides both Flow-based and RxJava reactive interfaces:
 * - Flow methods for Compose UI integration (recommended for UI layer)
 * - RxJava methods for advanced reactive programming and testing
 * - Suspend functions for Coroutines compatibility
 * 
 * All queries are ordered by cachedAt DESC to show most recently cached books first.
 */
@Dao
interface BookDao {

    // ============================================================================
    // Flow-based methods (for Compose UI integration)
    // ============================================================================

    /**
     * Gets all books from the database as Flow.
     * 
     * Emits whenever the database changes, automatically updating the UI.
     * 
     * @return Flow that emits list of books, ordered by cachedAt DESC
     */
    @Query("SELECT * FROM books ORDER BY cachedAt DESC")
    fun getAllBooksFlow(): Flow<List<Book>>

    /**
     * Gets a single book by its unique key.
     * 
     * @param key Unique identifier for the book (e.g., "/works/OL123W")
     * @return Flow that emits the book or null if not found
     */
    @Query("SELECT * FROM books WHERE `key` = :key LIMIT 1")
    fun getBookByKey(key: String): Flow<Book?>

    // ============================================================================
    // RxJava reactive stream methods
    // ============================================================================

    /**
     * Gets all books from the database as RxJava Flowable.
     * 
     * Emits whenever the database changes, suitable for RxJava reactive chains.
     * 
     * @return Flowable that emits list of books, ordered by cachedAt DESC
     */
    @Query("SELECT * FROM books ORDER BY cachedAt DESC")
    fun getAllBooksRx(): Flowable<List<Book>>

    /**
     * Gets a single book by its unique key using RxJava Maybe.
     * 
     * Maybe is the appropriate reactive type for 0 or 1 item:
     * - Emits the book if found
     * - Completes empty if not found (no error)
     * 
     * @param key Unique identifier for the book (e.g., "/works/OL123W")
     * @return Maybe that emits the book if found, or completes empty
     */
    @Query("SELECT * FROM books WHERE `key` = :key LIMIT 1")
    fun getBookByKeyRx(key: String): Maybe<Book>

    /**
     * Inserts or replaces books in the database using RxJava.
     * 
     * Uses REPLACE strategy to handle conflicts (update if exists, insert if not).
     * 
     * @param books List of books to insert/replace
     * @return Completable that completes when operation succeeds
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertBooksRx(books: List<Book>): Completable

    /**
     * Deletes all books from the database using RxJava.
     * 
     * @return Completable that completes when all books are deleted
     */
    @Query("DELETE FROM books")
    fun deleteAllBooksRx(): Completable

    // ============================================================================
    // Suspend function methods (for Coroutines compatibility)
    // ============================================================================

    /**
     * Inserts or replaces a single book in the database.
     * 
     * @param book Book to insert/replace
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBook(book: Book)

    /**
     * Inserts or replaces multiple books in the database.
     * 
     * @param books List of books to insert/replace
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooks(books: List<Book>)

    /**
     * Deletes all books from the database.
     */
    @Query("DELETE FROM books")
    suspend fun deleteAllBooks()
}

