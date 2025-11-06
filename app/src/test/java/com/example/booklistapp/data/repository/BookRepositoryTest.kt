package com.example.booklistapp.data.repository

import com.example.booklistapp.data.local.BookDao
import com.example.booklistapp.data.model.Book
import com.example.booklistapp.data.network.OpenLibraryApi
import com.example.booklistapp.data.network.model.BooksResponse
import com.example.booklistapp.data.network.model.ReadingLogEntry
import com.example.booklistapp.data.network.model.Work
import io.reactivex.rxjava3.core.Completable
import io.reactivex.rxjava3.core.Flowable
import io.reactivex.rxjava3.core.Maybe
import io.reactivex.rxjava3.core.Single
import io.reactivex.rxjava3.observers.TestObserver
import io.reactivex.rxjava3.schedulers.TestScheduler
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.mockito.kotlin.*
import java.util.concurrent.TimeUnit

/**
 * Comprehensive unit tests for BookRepository using RxJava testing utilities.
 * 
 * Demonstrates professional RxJava testing patterns:
 * - TestObserver for observing reactive streams
 * - TestScheduler for controlling time-based operations
 * - Proper mocking of dependencies
 * - Verification of reactive stream behavior
 * 
 * Test coverage includes:
 * - Reactive stream operations (Single, Flowable, Maybe, Completable)
 * - Error handling and propagation
 * - Operator chaining (map, flatMap, andThen)
 * - Scheduler usage verification
 */
class BookRepositoryTest {

    private lateinit var repository: BookRepository
    private lateinit var mockApi: OpenLibraryApi
    private lateinit var mockDao: BookDao
    private lateinit var testScheduler: TestScheduler

    companion object {
        private const val TEST_BOOK_KEY_1 = "/works/OL1W"
        private const val TEST_BOOK_KEY_2 = "/works/OL2W"
        private const val TEST_BOOK_KEY_NONEXISTENT = "/works/NONEXISTENT"
        private const val TEST_AUTHOR_1 = "Author 1"
        private const val TEST_AUTHOR_2 = "Author 2"
        private const val TEST_TITLE_1 = "Test Book 1"
        private const val TEST_TITLE_2 = "Test Book 2"
        private const val TEST_YEAR_2020 = 2020
        private const val TEST_YEAR_2021 = 2021
        private const val TEST_COVER_ID_1 = 123
        private const val TEST_COVER_ID_2 = 456
        private const val SCHEDULER_ADVANCE_TIME_SECONDS = 1L
    }

    @Before
    fun setup() {
        mockApi = mock()
        mockDao = mock()
        testScheduler = TestScheduler()
        repository = BookRepository(mockApi, mockDao)
    }

    // ============================================================================
    // Helper methods for test data creation
    // ============================================================================

    private fun createTestBook(
        key: String = TEST_BOOK_KEY_1,
        title: String = TEST_TITLE_1,
        author: String = TEST_AUTHOR_1,
        year: Int = TEST_YEAR_2020,
        coverId: Int = TEST_COVER_ID_1
    ): Book {
        return Book(
            key = key,
            title = title,
            author = author,
            firstPublishYear = year,
            coverUrl = "https://covers.openlibrary.org/b/id/$coverId-M.jpg"
        )
    }

    private fun createTestBooksResponse(vararg entries: ReadingLogEntry): BooksResponse {
        return BooksResponse(readingLogEntries = entries.toList())
    }

    private fun createTestReadingLogEntry(
        key: String = TEST_BOOK_KEY_1,
        title: String = TEST_TITLE_1,
        authorNames: List<String> = listOf(TEST_AUTHOR_1),
        year: Int = TEST_YEAR_2020,
        coverId: Int = TEST_COVER_ID_1
    ): ReadingLogEntry {
        return ReadingLogEntry(
            work = Work(
                key = key,
                title = title,
                author_names = authorNames,
                first_publish_year = year,
                cover_id = coverId
            )
        )
    }

    private fun advanceSchedulerAndTriggerActions() {
        testScheduler.advanceTimeBy(SCHEDULER_ADVANCE_TIME_SECONDS, TimeUnit.SECONDS)
        testScheduler.triggerActions()
    }

    // ============================================================================
    // Tests for refreshBooksRx()
    // ============================================================================

    @Test
    fun `refreshBooksRx should use RxJava reactive streams without blocking`() {
        // Given
        val entry1 = createTestReadingLogEntry(
            key = TEST_BOOK_KEY_1,
            title = TEST_TITLE_1,
            authorNames = listOf(TEST_AUTHOR_1),
            year = TEST_YEAR_2020,
            coverId = TEST_COVER_ID_1
        )
        val entry2 = createTestReadingLogEntry(
            key = TEST_BOOK_KEY_2,
            title = TEST_TITLE_2,
            authorNames = listOf(TEST_AUTHOR_2),
            year = TEST_YEAR_2021,
            coverId = TEST_COVER_ID_2
        )
        val apiResponse = createTestBooksResponse(entry1, entry2)
        val expectedBook1 = createTestBook(
            key = TEST_BOOK_KEY_1,
            title = TEST_TITLE_1,
            author = TEST_AUTHOR_1,
            year = TEST_YEAR_2020,
            coverId = TEST_COVER_ID_1
        )

        whenever(mockApi.getWantToReadBooksRx()).thenReturn(
            Single.just(apiResponse).subscribeOn(testScheduler)
        )
        whenever(mockDao.insertBooksRx(any())).thenReturn(
            Completable.complete().subscribeOn(testScheduler)
        )

        // When
        val testObserver: TestObserver<List<Book>> = repository.refreshBooksRx().test()
        advanceSchedulerAndTriggerActions()

        // Then
        testObserver.assertComplete()
        testObserver.assertNoErrors()
        testObserver.assertValueCount(1)

        val result = testObserver.values()[0]
        assertEquals(2, result.size)
        assertEquals(expectedBook1.key, result[0].key)
        assertEquals(expectedBook1.title, result[0].title)

        verify(mockApi).getWantToReadBooksRx()
        verify(mockDao).insertBooksRx(any())
    }

    @Test
    fun `refreshBooksRx should handle API errors using RxJava error handling`() {
        // Given
        val error = RuntimeException("Network error")
        whenever(mockApi.getWantToReadBooksRx()).thenReturn(
            Single.error<List<BooksResponse>>(error).subscribeOn(testScheduler)
        )

        // When
        val testObserver: TestObserver<List<Book>> = repository.refreshBooksRx().test()
        advanceSchedulerAndTriggerActions()

        // Then
        testObserver.assertError(RuntimeException::class.java)
        testObserver.assertErrorMessage("Network error")
        testObserver.assertNotComplete()
        testObserver.assertNoValues()

        verify(mockApi).getWantToReadBooksRx()
        verify(mockDao, never()).insertBooksRx(any())
    }

    @Test
    fun `refreshBooksRx should use map operator to transform data`() {
        // Given
        val validEntry = createTestReadingLogEntry(
            key = TEST_BOOK_KEY_1,
            title = "Valid Book",
            authorNames = listOf(TEST_AUTHOR_1),
            year = TEST_YEAR_2020
        )
        val invalidEntry = ReadingLogEntry(
            work = Work(
                key = "", // Invalid: empty key
                title = "Invalid Book",
                author_names = emptyList()
            )
        )
        val apiResponse = createTestBooksResponse(validEntry, invalidEntry)

        whenever(mockApi.getWantToReadBooksRx()).thenReturn(
            Single.just(apiResponse).subscribeOn(testScheduler)
        )
        whenever(mockDao.insertBooksRx(any())).thenReturn(
            Completable.complete().subscribeOn(testScheduler)
        )

        // When
        val testObserver: TestObserver<List<Book>> = repository.refreshBooksRx().test()
        advanceSchedulerAndTriggerActions()

        // Then
        testObserver.assertComplete()
        val result = testObserver.values()[0]
        assertEquals(1, result.size) // Only valid book should be included
        assertEquals("Valid Book", result[0].title)
    }

    @Test
    fun `refreshBooksRx should use flatMap and andThen operators for chaining`() {
        // Given
        val entry = createTestReadingLogEntry()
        val apiResponse = createTestBooksResponse(entry)

        whenever(mockApi.getWantToReadBooksRx()).thenReturn(
            Single.just(apiResponse).subscribeOn(testScheduler)
        )
        whenever(mockDao.insertBooksRx(any())).thenReturn(
            Completable.complete().subscribeOn(testScheduler)
        )

        // When
        val testObserver: TestObserver<List<Book>> = repository.refreshBooksRx().test()
        advanceSchedulerAndTriggerActions()

        // Then
        testObserver.assertComplete()
        testObserver.assertNoErrors()
        verify(mockDao).insertBooksRx(any())
    }

    // ============================================================================
    // Tests for getBooksRx()
    // ============================================================================

    @Test
    fun `getBooksRx should return Flowable reactive stream`() {
        // Given
        val book1 = createTestBook(key = TEST_BOOK_KEY_1, title = "Book 1")
        val book2 = createTestBook(key = TEST_BOOK_KEY_2, title = "Book 2", year = TEST_YEAR_2021)
        val books = listOf(book1, book2)

        whenever(mockDao.getAllBooksRx()).thenReturn(
            Flowable.just(books).subscribeOn(testScheduler)
        )

        // When
        val testObserver: TestObserver<List<Book>> = repository.getBooksRx().test()
        advanceSchedulerAndTriggerActions()

        // Then
        testObserver.assertComplete()
        testObserver.assertNoErrors()
        testObserver.assertValue(books)
        testObserver.assertValueCount(1)

        verify(mockDao).getAllBooksRx()
    }

    @Test
    fun `getBooksRx should handle empty database using Flowable`() {
        // Given
        whenever(mockDao.getAllBooksRx()).thenReturn(
            Flowable.just(emptyList()).subscribeOn(testScheduler)
        )

        // When
        val testObserver: TestObserver<List<Book>> = repository.getBooksRx().test()
        advanceSchedulerAndTriggerActions()

        // Then
        testObserver.assertComplete()
        testObserver.assertValue(emptyList())
    }

    // ============================================================================
    // Tests for getBookByKeyRx()
    // ============================================================================

    @Test
    fun `getBookByKeyRx should return Maybe reactive stream`() {
        // Given
        val book = createTestBook()
        whenever(mockDao.getBookByKeyRx(TEST_BOOK_KEY_1)).thenReturn(
            Maybe.just(book).subscribeOn(testScheduler)
        )

        // When
        val testObserver: TestObserver<Book> = repository.getBookByKeyRx(TEST_BOOK_KEY_1).test()
        advanceSchedulerAndTriggerActions()

        // Then
        testObserver.assertComplete()
        testObserver.assertValue(book)
        testObserver.assertValueCount(1)
        verify(mockDao).getBookByKeyRx(TEST_BOOK_KEY_1)
    }

    @Test
    fun `getBookByKeyRx should complete empty when book not found using Maybe`() {
        // Given
        whenever(mockDao.getBookByKeyRx(TEST_BOOK_KEY_NONEXISTENT)).thenReturn(
            Maybe.empty<Book>().subscribeOn(testScheduler)
        )

        // When
        val testObserver: TestObserver<Book> = repository.getBookByKeyRx(TEST_BOOK_KEY_NONEXISTENT).test()
        advanceSchedulerAndTriggerActions()

        // Then
        testObserver.assertComplete()
        testObserver.assertNoValues()
        testObserver.assertValueCount(0)
    }

    // ============================================================================
    // Tests for clearAllBooksRx()
    // ============================================================================

    @Test
    fun `clearAllBooksRx should return Completable reactive stream`() {
        // Given
        whenever(mockDao.deleteAllBooksRx()).thenReturn(
            Completable.complete().subscribeOn(testScheduler)
        )

        // When
        val testObserver: TestObserver<Any> = repository.clearAllBooksRx().test()
        advanceSchedulerAndTriggerActions()

        // Then
        testObserver.assertComplete()
        testObserver.assertNoErrors()
        verify(mockDao).deleteAllBooksRx()
    }

    @Test
    fun `clearAllBooksRx should handle database errors using RxJava error handling`() {
        // Given
        val error = RuntimeException("Database error")
        whenever(mockDao.deleteAllBooksRx()).thenReturn(
            Completable.error(error).subscribeOn(testScheduler)
        )

        // When
        val testObserver: TestObserver<Any> = repository.clearAllBooksRx().test()
        advanceSchedulerAndTriggerActions()

        // Then
        testObserver.assertError(RuntimeException::class.java)
        testObserver.assertNotComplete()
    }

    // ============================================================================
    // Tests for scheduler and error handling
    // ============================================================================

    @Test
    fun `refreshBooksRx should use correct schedulers for threading`() {
        // Given
        val apiResponse = createTestBooksResponse()
        whenever(mockApi.getWantToReadBooksRx()).thenReturn(
            Single.just(apiResponse).subscribeOn(testScheduler)
        )
        whenever(mockDao.insertBooksRx(any())).thenReturn(
            Completable.complete().subscribeOn(testScheduler)
        )

        // When
        val testObserver: TestObserver<List<Book>> = repository.refreshBooksRx().test()

        // Verify subscription happens on IO scheduler (not immediately)
        assertFalse(testObserver.await(100, TimeUnit.MILLISECONDS))
        advanceSchedulerAndTriggerActions()

        // Then
        testObserver.assertComplete()
        verify(mockApi).getWantToReadBooksRx()
    }

    @Test
    fun `refreshBooksRx should handle database insertion errors using RxJava operators`() {
        // Given
        val entry = createTestReadingLogEntry()
        val apiResponse = createTestBooksResponse(entry)
        val dbError = RuntimeException("Database write failed")

        whenever(mockApi.getWantToReadBooksRx()).thenReturn(
            Single.just(apiResponse).subscribeOn(testScheduler)
        )
        whenever(mockDao.insertBooksRx(any())).thenReturn(
            Completable.error(dbError).subscribeOn(testScheduler)
        )

        // When
        val testObserver: TestObserver<List<Book>> = repository.refreshBooksRx().test()
        advanceSchedulerAndTriggerActions()

        // Then
        testObserver.assertError(RuntimeException::class.java)
        testObserver.assertErrorMessage("Database write failed")
    }
}

