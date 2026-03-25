package io.github.booxkomga.core.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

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
    val number: String?,
    val isRead: Boolean = false,
    val hasReadProgress: Boolean = false,
    val readProgressPercent: Int? = null
)

data class LibraryBookItem(
    val id: String,
    val title: String,
    val number: String?,
    val seriesId: String,
    val seriesTitle: String,
    val progressPage: Int? = null,
    val progressPagesCount: Int? = null,
    val progressPercent: Int? = null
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
    val libraryId: String? = null,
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
    val condition: KomgaSearchCondition? = null,
    val fullTextSearch: String? = null
)

@Serializable
data class KomgaBookSearchRequest(
    val condition: KomgaSearchCondition? = null,
    val fullTextSearch: String? = null
)

@Serializable
data class KomgaSearchCondition(
    @SerialName("allOf")
    val allOf: List<JsonObject>
)

@Serializable
data class KomgaSearchOperator(
    val operator: String,
    val value: String? = null
)

@Serializable
data class KomgaBookDto(
    val id: String,
    val libraryId: String? = null,
    val seriesId: String? = null,
    val seriesTitle: String? = null,
    val media: KomgaMediaDto? = null,
    val readProgress: KomgaReadProgressDto? = null,
    val metadata: KomgaBookMetadataDto? = null,
    val name: String? = null
)

@Serializable
data class KomgaBookMetadataDto(
    val title: String? = null,
    val number: String? = null
)

@Serializable
data class KomgaMediaDto(
    val status: String? = null,
    val pagesCount: Int? = null
)

@Serializable
data class KomgaReadProgressDto(
    val page: Int? = null,
    val completed: Boolean? = null
)

@Serializable
data class ReadProgressUpdateDto(
    val completed: Boolean? = null,
    val page: Int? = null
)
