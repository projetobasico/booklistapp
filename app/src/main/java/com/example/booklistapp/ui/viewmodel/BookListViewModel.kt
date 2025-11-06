package com.example.booklistapp.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import com.example.booklistapp.data.model.Book
import com.example.booklistapp.data.repository.BookRepository
import com.example.booklistapp.ui.state.BookDetailsState
import com.example.booklistapp.ui.state.BookListState
import com.example.booklistapp.util.toFlow
import dagger.hilt.android.lifecycle.HiltViewModel
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers
import io.reactivex.rxjava3.disposables.CompositeDisposable
import io.reactivex.rxjava3.schedulers.Schedulers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import javax.inject.Inject

/**
 * ViewModel for managing book list state and business logic using RxJava reactive streams.
 * 
 * Demonstrates comprehensive RxJava usage:
 * - Uses RxJava Flowable for reactive database observation
 * - Uses RxJava Single for one-time API operations
 * - Uses RxJava operators (map, filter, switchMap, etc.) for business logic
 * - Proper subscription management with CompositeDisposable
 * - Converts RxJava streams to Flow for Compose UI integration
 * 
 * Implements stale-while-revalidate pattern:
 * - Shows cached data immediately from RxJava Flowable
 * - Fetches fresh data in background using RxJava Single
 * - Uses RxJava operators to merge and manage state
 * 
 * @property repository Repository providing RxJava reactive streams
 */
@HiltViewModel
class BookListViewModel @Inject constructor(
    private val repository: BookRepository
) : ViewModel() {

    companion object {
        private const val TAG = "BookListViewModel"
    }

    private val compositeDisposable = CompositeDisposable()
    private val viewModelScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _uiState = MutableStateFlow<BookListState>(BookListState.Loading)
    val uiState: StateFlow<BookListState> = _uiState.asStateFlow()

    private val _detailsState = MutableStateFlow(BookDetailsState())
    val detailsState: StateFlow<BookDetailsState> = _detailsState.asStateFlow()

    init {
        setupRxJavaObservers()
        loadBooks()
    }

    /**
     * Sets up RxJava observers for reactive data streams.
     * 
     * Uses RxJava Flowable to observe database changes reactively.
     * Converts RxJava stream to Flow for Compose integration.
     * Applies RxJava operators (map, filter) for business logic.
     */
    private fun setupRxJavaObservers() {
        // Observe cached books using RxJava Flowable
        // Convert to Flow for Compose, apply RxJava operators for filtering
        repository.getBooksRx()
            .subscribeOn(Schedulers.io())
            .observeOn(AndroidSchedulers.mainThread())
            .map { books -> books.filter { it.title.isNotBlank() } } // RxJava map operator
            .filter { books -> books.isNotEmpty() } // RxJava filter operator
            .toFlow()
            .catch { error ->
                Log.e(TAG, "Error observing books stream", error)
            }
            .onEach { books ->
                // Only update if not in error state and not explicitly loading
                // This allows stale-while-revalidate: show cached data while loading fresh data
                val currentState = _uiState.value
                if (currentState !is BookListState.Error && currentState !is BookListState.Loading) {
                    _uiState.update { BookListState.Success(books) }
                }
            }
            .launchIn(viewModelScope)
    }

    /**
     * Loads books from API using RxJava Single reactive stream.
     * 
     * Demonstrates RxJava usage:
     * - Uses RxJava Single for one-time API call
     * - Uses RxJava operators (doOnSubscribe, doOnError, doOnSuccess)
     * - Proper scheduler usage (IO for network, Main for UI updates)
     * - Error handling through RxJava error stream
     * 
     * @param forceRefresh If true, forces a fresh API call even if cache exists
     */
    fun loadBooks(forceRefresh: Boolean = false) {
        // Only show loading if we don't have cached data or forcing refresh
        if (_uiState.value !is BookListState.Success || forceRefresh) {
            _uiState.value = BookListState.Loading
        }

        // Use RxJava Single for reactive API call
        compositeDisposable.add(
            repository.refreshBooksRx()
            .subscribeOn(Schedulers.io())
            .observeOn(AndroidSchedulers.mainThread())
            .doOnSubscribe {
                // RxJava operator: side effect on subscription
                Log.d(TAG, "Starting to load books")
            }
            .doOnSuccess { books ->
                // RxJava operator: side effect on success
                Log.d(TAG, "Successfully loaded ${books.size} books")
                // Update state if we have books
                if (books.isNotEmpty()) {
                    _uiState.value = BookListState.Success(books)
                }
            }
            .doOnError { error ->
                // RxJava operator: side effect on error
                Log.e(TAG, "Error loading books", error)
                // Only show error if we're still in loading state
                if (_uiState.value is BookListState.Loading) {
                    _uiState.value = BookListState.Error(
                        error.message ?: "Failed to load books"
                    )
                }
            }
            .subscribe(
                { /* Success handled in doOnSuccess */ },
                { /* Error handled in doOnError */ }
            )
        )
    }

    /**
     * Shows book details in bottom sheet.
     * 
     * @param book The book to display details for
     */
    fun showBookDetails(book: Book) {
        _detailsState.update {
            it.copy(
                book = book,
                isVisible = true
            )
        }
    }

    /**
     * Hides book details bottom sheet.
     */
    fun hideBookDetails() {
        _detailsState.update {
            it.copy(isVisible = false)
        }
    }

    /**
     * Retries loading books after an error using RxJava.
     * 
     * Uses RxJava Single reactive stream for retry operation.
     */
    fun retry() {
        loadBooks(forceRefresh = true)
    }

    /**
     * Clears all cached books and reloads from API using RxJava.
     * 
     * Demonstrates RxJava operator chaining:
     * - Uses Completable for cache clearing
     * - Chains operations with andThen operator
     * - Converts to Single for final result
     */
    fun clearCache() {
        // Show loading state immediately when refresh is triggered
        _uiState.value = BookListState.Loading
        
        compositeDisposable.add(
            repository.clearAllBooksRx()
            .subscribeOn(Schedulers.io())
            .observeOn(AndroidSchedulers.mainThread())
            .doOnComplete {
                Log.d(TAG, "Cache cleared successfully")
            }
            .doOnError { error ->
                Log.e(TAG, "Error clearing cache", error)
            }
            .andThen(repository.refreshBooksRx()) // RxJava operator: chain operations
            .subscribe(
                { books ->
                    _uiState.value = BookListState.Success(books)
                },
                { error ->
                    _uiState.value = BookListState.Error(
                        error.message ?: "Failed to refresh after clearing cache"
                    )
                }
            )
        )
    }

    /**
     * Gets a single book by key using RxJava Maybe.
     * 
     * Demonstrates RxJava Maybe for optional single item retrieval.
     * 
     * @param key Unique identifier for the book
     * @return Flow that emits the book if found, or completes empty
     */
    fun getBookByKeyRx(key: String) = repository.getBookByKeyRx(key)
        .subscribeOn(Schedulers.io())
        .observeOn(AndroidSchedulers.mainThread())
        .toFlow()

    override fun onCleared() {
        super.onCleared()
        // Properly dispose all RxJava subscriptions
        compositeDisposable.clear()
        viewModelScope.cancel()
    }
}

