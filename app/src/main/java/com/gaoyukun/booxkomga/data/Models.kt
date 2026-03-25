package com.gaoyukun.booxkomga.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

data class KomgaSession(
    val primaryBaseUrl: String,
    val backupBaseUrl: String? = null,
    val username: String,
    val password: String
)

data class LibraryItem(
    val id: String,
    val name: String
)

data class SeriesItem(
    val id: String,
    val title: String,
    val booksCount: Int
)

data class BookItem(
    val id: String,
    val title: String,
    val number: String?
)

@Serializable
data class KomgaPageResponse<T>(
    val content: List<T> = emptyList(),
    val number: Int? = null,
    val totalPages: Int? = null,
    val last: Boolean? = null
)

@Serializable
data class KomgaLibraryDto(
    val id: String,
    val name: String
)

@Serializable
data class KomgaSeriesDto(
    val id: String,
    @SerialName("booksCount")
    val booksCount: Int? = null,
    val metadata: KomgaSeriesMetadataDto? = null,
    val name: String? = null
)

@Serializable
data class KomgaSeriesMetadataDto(
    val title: String? = null
)

@Serializable
data class KomgaSeriesSearchRequest(
    val fullTextSearch: String
)

@Serializable
data class KomgaBookDto(
    val id: String,
    val seriesId: String? = null,
    val metadata: KomgaBookMetadataDto? = null,
    val name: String? = null
)

@Serializable
data class KomgaBookMetadataDto(
    val title: String? = null,
    val number: String? = null
)
