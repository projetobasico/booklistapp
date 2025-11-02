package com.example.booklistapp.data.network

import com.example.booklistapp.data.network.model.BooksResponse
import io.reactivex.rxjava3.core.Single
import retrofit2.http.GET
import retrofit2.http.Query

interface OpenLibraryApi {
    
    /**
     * Fetches books from a public user's want-to-read list
     * This endpoint works for users with public reading logs
     */
    @GET("people/mekBot/books/want-to-read.json")
    fun getWantToReadBooksRx(
        @Query("offset") offset: Int = 0,
        @Query("limit") limit: Int = 500    
    ): Single<BooksResponse>
}

