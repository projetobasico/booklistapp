package com.example.booklistapp.ui.state

import com.example.booklistapp.data.model.Book

/**
 * Sealed class representing different states of the book list screen
 */
sealed class BookListState {
    data object Loading : BookListState()
    data class Success(val books: List<Book>) : BookListState()
    data class Error(val message: String) : BookListState()
}

/**
 * UI state for book details bottom sheet
 */
data class BookDetailsState(
    val book: Book? = null,
    val isVisible: Boolean = false
)

