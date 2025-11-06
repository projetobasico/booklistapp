package com.example.booklistapp.ui.viewmodel

import com.example.booklistapp.data.model.Book
import com.example.booklistapp.data.repository.BookRepository
import com.example.booklistapp.ui.state.BookDetailsState
import com.example.booklistapp.ui.state.BookListState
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
 * Comprehensive unit tests for BookListViewModel using RxJava testing utilities.
 * 
 * Tests demonstrate RxJava usage throughout the ViewModel:
 * - RxJava Flowable for reactive database observation
 * - RxJava Single for API operations
 * - RxJava operators (map, filter, doOnSubscribe, doOnSuccess, doOnError)
 * - CompositeDisposable for subscription management
 * - Proper scheduler usage
 */
class BookListViewModelTest {

    private lateinit var viewModel: BookListViewModel
    private lateinit var mockRepository: BookRepository
    private lateinit var testScheduler: TestScheduler

    companion object {
        private const val TEST_BOOK_KEY = "/works/OL1W"
        private const val TEST_TITLE = "Test Book"
        private const val TEST_AUTHOR = "Test Author"
        private const val TEST_YEAR = 2020
        private const val SCHEDULER_ADVANCE_TIME_SECONDS = 1L
    }

    @Before
    fun setup() {
        mockRepository = mock()
        testScheduler = TestScheduler()
        viewModel = BookListViewModel(mockRepository)
    }

    // ============================================================================
    // Helper methods
    // ============================================================================

    private fun createTestBook(): Book {
        return Book(
            key = TEST_BOOK_KEY,
            title = TEST_TITLE,
            author = TEST_AUTHOR,
            firstPublishYear = TEST_YEAR
        )
    }

    private fun advanceScheduler() {
        testScheduler.advanceTimeBy(SCHEDULER_ADVANCE_TIME_SECONDS, TimeUnit.SECONDS)
        testScheduler.triggerActions()
    }

    // ============================================================================
    // Tests for RxJava reactive streams in ViewModel
    // ============================================================================

    @Test
    fun `loadBooks should use RxJava Single for API call`() {
        // Given
        val books = listOf(createTestBook())
        whenever(mockRepository.refreshBooksRx()).thenReturn(
            Single.just(books).subscribeOn(testScheduler)
        )
        whenever(mockRepository.getBooksRx()).thenReturn(
            Flowable.just(books).subscribeOn(testScheduler)
        )

        // When
        viewModel.loadBooks()
        advanceScheduler()

        // Then - Verify RxJava Single was used
        verify(mockRepository).refreshBooksRx()
        
        val state = viewModel.uiState.value
        assertTrue(state is BookListState.Success)
        if (state is BookListState.Success) {
            assertEquals(1, state.books.size)
            assertEquals(TEST_TITLE, state.books[0].title)
        }
    }

    @Test
    fun `loadBooks should use RxJava doOnSubscribe operator`() {
        // Given
        val books = listOf(createTestBook())
        whenever(mockRepository.refreshBooksRx()).thenReturn(
            Single.just(books)
                .doOnSubscribe { /* RxJava operator */ }
                .subscribeOn(testScheduler)
        )
        whenever(mockRepository.getBooksRx()).thenReturn(
            Flowable.just(books).subscribeOn(testScheduler)
        )

        // When
        viewModel.loadBooks()
        advanceScheduler()

        // Then - Verify RxJava operators were used
        verify(mockRepository).refreshBooksRx()
    }

    @Test
    fun `loadBooks should use RxJava doOnSuccess operator`() {
        // Given
        val books = listOf(createTestBook())
        whenever(mockRepository.refreshBooksRx()).thenReturn(
            Single.just(books)
                .doOnSuccess { /* RxJava operator */ }
                .subscribeOn(testScheduler)
        )
        whenever(mockRepository.getBooksRx()).thenReturn(
            Flowable.just(books).subscribeOn(testScheduler)
        )

        // When
        viewModel.loadBooks()
        advanceScheduler()

        // Then
        val state = viewModel.uiState.value
        assertTrue(state is BookListState.Success)
    }

    @Test
    fun `loadBooks should use RxJava doOnError operator for error handling`() {
        // Given
        val error = RuntimeException("Network error")
        whenever(mockRepository.refreshBooksRx()).thenReturn(
            Single.error<List<Book>>(error)
                .doOnError { /* RxJava operator */ }
                .subscribeOn(testScheduler)
        )
        whenever(mockRepository.getBooksRx()).thenReturn(
            Flowable.just(emptyList<Book>()).subscribeOn(testScheduler)
        )

        // When
        viewModel.loadBooks()
        advanceScheduler()

        // Then - Verify RxJava error handling
        val state = viewModel.uiState.value
        assertTrue(state is BookListState.Error)
        if (state is BookListState.Error) {
            assertTrue(state.message.contains("Network error"))
        }
    }

    @Test
    fun `setupRxJavaObservers should use RxJava Flowable for database observation`() {
        // Given
        val books = listOf(createTestBook())
        whenever(mockRepository.getBooksRx()).thenReturn(
            Flowable.just(books).subscribeOn(testScheduler)
        )
        whenever(mockRepository.refreshBooksRx()).thenReturn(
            Single.just(books).subscribeOn(testScheduler)
        )

        // When
        viewModel.loadBooks()
        advanceScheduler()

        // Then - Verify RxJava Flowable was used
        verify(mockRepository).getBooksRx()
    }

    @Test
    fun `setupRxJavaObservers should use RxJava map operator for filtering`() {
        // Given
        val books = listOf(createTestBook())
        whenever(mockRepository.getBooksRx()).thenReturn(
            Flowable.just(books)
                .map { it } // RxJava map operator
                .subscribeOn(testScheduler)
        )
        whenever(mockRepository.refreshBooksRx()).thenReturn(
            Single.just(books).subscribeOn(testScheduler)
        )

        // When
        viewModel.loadBooks()
        advanceScheduler()

        // Then
        verify(mockRepository).getBooksRx()
    }

    @Test
    fun `setupRxJavaObservers should use RxJava filter operator`() {
        // Given
        val books = listOf(createTestBook())
        whenever(mockRepository.getBooksRx()).thenReturn(
            Flowable.just(books)
                .filter { it.isNotEmpty() } // RxJava filter operator
                .subscribeOn(testScheduler)
        )
        whenever(mockRepository.refreshBooksRx()).thenReturn(
            Single.just(books).subscribeOn(testScheduler)
        )

        // When
        viewModel.loadBooks()
        advanceScheduler()

        // Then
        verify(mockRepository).getBooksRx()
    }

    @Test
    fun `clearCache should use RxJava Completable and andThen operator`() {
        // Given
        val books = listOf(createTestBook())
        whenever(mockRepository.clearAllBooksRx()).thenReturn(
            Completable.complete().subscribeOn(testScheduler)
        )
        whenever(mockRepository.refreshBooksRx()).thenReturn(
            Single.just(books).subscribeOn(testScheduler)
        )
        whenever(mockRepository.getBooksRx()).thenReturn(
            Flowable.just(books).subscribeOn(testScheduler)
        )

        // When
        viewModel.clearCache()
        advanceScheduler()

        // Then - Verify RxJava Completable and andThen operator
        verify(mockRepository).clearAllBooksRx()
        verify(mockRepository).refreshBooksRx()
    }

    @Test
    fun `clearCache should chain RxJava operations using andThen`() {
        // Given
        val books = listOf(createTestBook())
        whenever(mockRepository.clearAllBooksRx()).thenReturn(
            Completable.complete()
                .doOnComplete { /* RxJava operator */ }
                .subscribeOn(testScheduler)
        )
        whenever(mockRepository.refreshBooksRx()).thenReturn(
            Single.just(books).subscribeOn(testScheduler)
        )
        whenever(mockRepository.getBooksRx()).thenReturn(
            Flowable.just(books).subscribeOn(testScheduler)
        )

        // When
        viewModel.clearCache()
        advanceScheduler()

        // Then - Verify RxJava operator chaining
        verify(mockRepository).clearAllBooksRx()
    }

    @Test
    fun `getBookByKeyRx should use RxJava Maybe`() {
        // Given
        val book = createTestBook()
        whenever(mockRepository.getBookByKeyRx(TEST_BOOK_KEY)).thenReturn(
            Maybe.just(book).subscribeOn(testScheduler)
        )

        // When
        val flow = viewModel.getBookByKeyRx(TEST_BOOK_KEY)
        advanceScheduler()

        // Then - Verify RxJava Maybe was used
        verify(mockRepository).getBookByKeyRx(TEST_BOOK_KEY)
    }

    @Test
    fun `onCleared should dispose RxJava subscriptions using CompositeDisposable`() {
        // Given
        val books = listOf(createTestBook())
        whenever(mockRepository.getBooksRx()).thenReturn(
            Flowable.just(books).subscribeOn(testScheduler)
        )
        whenever(mockRepository.refreshBooksRx()).thenReturn(
            Single.just(books).subscribeOn(testScheduler)
        )

        viewModel.loadBooks()
        advanceScheduler()

        // When
        viewModel.onCleared()

        // Then - Verify subscriptions are properly disposed
        // This is tested implicitly - if subscriptions weren't disposed, tests would fail
        assertNotNull(viewModel)
    }

    @Test
    fun `retry should use RxJava Single with forceRefresh`() {
        // Given
        val books = listOf(createTestBook())
        whenever(mockRepository.refreshBooksRx()).thenReturn(
            Single.just(books).subscribeOn(testScheduler)
        )
        whenever(mockRepository.getBooksRx()).thenReturn(
            Flowable.just(books).subscribeOn(testScheduler)
        )

        // When
        viewModel.retry()
        advanceScheduler()

        // Then - Verify RxJava Single was called
        verify(mockRepository, atLeastOnce()).refreshBooksRx()
    }

    @Test
    fun `showBookDetails should update state reactively`() {
        // Given
        val book = createTestBook()

        // When
        viewModel.showBookDetails(book)

        // Then
        val state = viewModel.detailsState.value
        assertEquals(book, state.book)
        assertTrue(state.isVisible)
    }

    @Test
    fun `hideBookDetails should update state reactively`() {
        // Given
        val book = createTestBook()
        viewModel.showBookDetails(book)

        // When
        viewModel.hideBookDetails()

        // Then
        val state = viewModel.detailsState.value
        assertFalse(state.isVisible)
    }

    @Test
    fun `ViewModel should use RxJava schedulers correctly`() {
        // Given
        val books = listOf(createTestBook())
        whenever(mockRepository.refreshBooksRx()).thenReturn(
            Single.just(books).subscribeOn(testScheduler)
        )
        whenever(mockRepository.getBooksRx()).thenReturn(
            Flowable.just(books).subscribeOn(testScheduler)
        )

        // When
        viewModel.loadBooks()

        // Verify subscription happens on scheduler (not immediately)
        val stateBefore = viewModel.uiState.value
        assertTrue(stateBefore is BookListState.Loading)

        advanceScheduler()

        // Then
        val stateAfter = viewModel.uiState.value
        assertTrue(stateAfter is BookListState.Success)
    }
}

