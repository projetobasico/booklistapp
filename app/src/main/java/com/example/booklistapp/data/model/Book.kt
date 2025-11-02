package com.example.booklistapp.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "books")
data class Book(
    @PrimaryKey val key: String,
    val title: String,
    val author: String,
    val firstPublishYear: Int? = null,
    val coverUrl: String? = null,
    val cachedAt: Long = System.currentTimeMillis()
)

