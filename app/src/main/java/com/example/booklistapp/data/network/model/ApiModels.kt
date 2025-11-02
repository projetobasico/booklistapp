package com.example.booklistapp.data.network.model

import com.google.gson.annotations.SerializedName

data class BooksResponse(
    @SerializedName("reading_log_entries") val readingLogEntries: List<ReadingLogEntry>
)

data class ReadingLogEntry(
    val work: Work,
    val logged_date: String? = null,
    val action: String? = null
)

data class Work(
    val key: String,
    val title: String,
    val author_keys: List<String> = emptyList(),
    val author_names: List<String> = emptyList(),
    val first_publish_year: Int? = null,
    val lending_edition_s: String? = null,
    val edition_key: List<String> = emptyList(),
    val cover_id: Int? = null,
    val cover_edition_key: String? = null
)

data class ApiBook(
    val key: String,
    val title: String,
    val authors: List<String>,
    val firstPublishYear: Int? = null,
    val coverId: Int? = null,
    val coverUrl: String? = null
) {
    companion object {
        fun fromReadingLogEntry(entry: ReadingLogEntry): ApiBook {
            val coverId = entry.work.cover_id
            val coverUrl = if (coverId != null) {
                "https://covers.openlibrary.org/b/id/$coverId-M.jpg"
            } else {
                entry.work.cover_edition_key?.let { key ->
                    "https://covers.openlibrary.org/b/olid/$key-M.jpg"
                } ?: ""
            }

            return ApiBook(
                key = entry.work.key,
                title = entry.work.title,
                authors = entry.work.author_names,
                firstPublishYear = entry.work.first_publish_year,
                coverId = coverId,
                coverUrl = coverUrl
            )
        }
    }
}

