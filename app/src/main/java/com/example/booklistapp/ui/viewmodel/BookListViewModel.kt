package com.example.booklistapp.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.booklistapp.data.repository.BookRepository
import com.example.booklistapp.ui.state.BookDetailsState
import com.example.booklistapp.ui.state.BookListState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for managing book list state and business logic.
 * Implements stale-while-revalidate pattern for optimal UX.
 * 
 * @property repository Repository for fetching books data
 */
@HiltViewModel
class BookListViewModel @Inject constructor(
    private val repository: BookRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<BookListState>(BookListState.Loading)
    val uiState: StateFlow<BookListState> = _uiState.asStateFlow()

    private val _detailsState = MutableStateFlow(BookDetailsState())
    val detailsState: StateFlow<BookDetailsState> = _detailsState.asStateFlow()

    private var loadBooksJob: Job? = null

    init {
        setupBookFlowObserver()
        loadBooks()
    }

    /**
     * Sets up observer for cached books Flow.
     * Automatically updates UI when database changes.
     * Only updates if not already in error state to prevent overwriting error messages.
     */
    private fun setupBookFlowObserver() {
        viewModelScope.launch {
            repository.getBooksFlow()
                .catch { e ->
                    Log.e("BookListViewModel", "Error observing books flow", e)
                }
                .collect { books ->
                    // Only update if we have books and not in error state
                    if (books.isNotEmpty() && _uiState.value !is BookListState.Error) {
                        _uiState.value = BookListState.Success(books)
                    }
                }
        }
    }

    /**
     * Loads books from API using stale-while-revalidate pattern.
     * Shows cached data immediately while fetching fresh data in background.
     * 
     * @param forceRefresh If true, forces a fresh API call even if cache exists
     */
    fun loadBooks(forceRefresh: Boolean = false) {
        // Cancel any existing load job
        loadBooksJob?.cancel()
        
        // Only show loading if we don't have cached data or forcing refresh
        if (_uiState.value !is BookListState.Success || forceRefresh) {
            _uiState.value = BookListState.Loading
        }

        loadBooksJob = viewModelScope.launch {
            try {
                repository.refreshBooks()
            } catch (e: Exception) {
                Log.e("BookListViewModel", "Error loading books", e)
                // Only show error if we're still in loading state
                if (_uiState.value is BookListState.Loading) {
                    _uiState.value = BookListState.Error(
                        e.message ?: "Failed to load books"
                    )
                }
            }
        }
    }

    /**
     * Shows book details in bottom sheet.
     * 
     * @param book The book to display details for
     */
    fun showBookDetails(book: com.example.booklistapp.data.model.Book) {
        _detailsState.value = BookDetailsState(
            book = book,
            isVisible = true
        )
    }

    /**
     * Hides book details bottom sheet.
     */
    fun hideBookDetails() {
        _detailsState.value = BookDetailsState(isVisible = false)
    }

    /**
     * Retries loading books after an error.
     */
    fun retry() {
        loadBooks(forceRefresh = true)
    }

    /**
     * Clears all cached books and reloads from API.
     * Useful for forcing a complete data refresh.
     */
    fun clearCache() {
        viewModelScope.launch {
            try {
                repository.clearAllBooks()
                loadBooks(forceRefresh = true)
            } catch (e: Exception) {
                Log.e("BookListViewModel", "Error clearing cache", e)
            }
        }
    }
    
    override fun onCleared() {
        super.onCleared()
        loadBooksJob?.cancel()
    }
}

