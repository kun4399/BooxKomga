package com.gaoyukun.booxkomga.data

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.Json
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import java.io.IOException

class KomgaRepository {
    private val json = Json {
        ignoreUnknownKeys = true
    }

    fun buildSession(baseUrl: String, username: String, password: String): KomgaSession {
        return KomgaSession(
            baseUrl = normalizeBaseUrl(baseUrl),
            username = username,
            password = password
        )
    }

    suspend fun validateSession(session: KomgaSession): Result<Unit> = runCatching {
        val service = createService(session)
        service.getLibraries()
        Unit
    }.mapError()

    suspend fun fetchLibraries(session: KomgaSession): Result<List<LibraryItem>> = runCatching {
        val service = createService(session)
        service.getLibraries().map { dto ->
            LibraryItem(
                id = dto.id,
                name = dto.name
            )
        }
    }.mapError()

    suspend fun fetchSeries(
        session: KomgaSession,
        libraryId: String
    ): Result<List<SeriesItem>> = runCatching {
        val service = createService(session)
        service.getSeries(libraryId = libraryId).content.map { dto ->
            SeriesItem(
                id = dto.id,
                title = dto.metadata?.title.orEmpty().ifBlank { dto.name.orEmpty().ifBlank { "Untitled" } },
                booksCount = dto.booksCount ?: 0
            )
        }
    }.mapError()

    suspend fun fetchBooks(
        session: KomgaSession,
        seriesId: String
    ): Result<List<BookItem>> = runCatching {
        val service = createService(session)
        val rawBooks = fetchSeriesBooksFromSeriesEndpoint(
            service = service,
            seriesId = seriesId
        ).ifEmpty {
            // Fallback for older/edge installations where series-books endpoint might be unavailable.
            service.getBooks(
                seriesIdSnake = seriesId,
                seriesIdCamel = seriesId
            ).content
        }

        val scopedBooks = if (rawBooks.any { !it.seriesId.isNullOrBlank() }) {
            rawBooks.filter { it.seriesId == seriesId }
        } else {
            rawBooks
        }

        scopedBooks.map { dto ->
            BookItem(
                id = dto.id,
                title = dto.metadata?.title.orEmpty().ifBlank { dto.name.orEmpty().ifBlank { "Untitled" } },
                number = dto.metadata?.number?.trim()?.ifBlank { null }
            )
        }
    }.mapError()

    suspend fun fetchBookPages(
        session: KomgaSession,
        bookId: String
    ): Result<List<Int>> = runCatching {
        val service = createService(session)
        parsePageNumbers(service.getBookPagesRaw(bookId))
    }.mapError()

    suspend fun fetchBookPageImage(
        session: KomgaSession,
        bookId: String,
        pageNumber: Int
    ): Result<ByteArray> = runCatching {
        val service = createService(session)
        service.getBookPageImage(bookId = bookId, pageNumber = pageNumber).bytes()
    }.mapError()

    private suspend fun fetchSeriesBooksFromSeriesEndpoint(
        service: KomgaService,
        seriesId: String
    ): List<KomgaBookDto> {
        val books = mutableListOf<KomgaBookDto>()
        var page = 0

        while (true) {
            val response = service.getSeriesBooks(
                seriesId = seriesId,
                page = page,
                size = 200
            )
            if (response.content.isEmpty()) break

            books += response.content

            val isLast = response.last ?: response.totalPages?.let { page >= it - 1 } ?: true
            if (isLast) break

            page += 1
            if (page > 500) break
        }

        return books
    }

    private fun parsePageNumbers(raw: JsonElement): List<Int> {
        val pagesArray = when (raw) {
            is JsonArray -> raw
            is JsonObject -> {
                val content = raw["content"]
                if (content is JsonArray) content else emptyList<JsonElement>().let { JsonArray(it) }
            }

            else -> JsonArray(emptyList())
        }

        val parsed = pagesArray.mapIndexedNotNull { index, element ->
            when (element) {
                is JsonObject -> {
                    element["number"]?.jsonPrimitive?.intOrNull
                        ?: element["pageNumber"]?.jsonPrimitive?.intOrNull
                        ?: index + 1
                }

                else -> element.jsonPrimitive.intOrNull ?: (index + 1)
            }
        }.distinct().sorted()

        return parsed
    }

    private fun createService(session: KomgaSession): KomgaService {
        val authHeader = Credentials.basic(session.username, session.password)
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request()
                    .newBuilder()
                    .header("Authorization", authHeader)
                    .build()
                chain.proceed(request)
            }
            .build()

        return Retrofit.Builder()
            .baseUrl(session.baseUrl)
            .client(client)
            .addConverterFactory(
                json.asConverterFactory("application/json".toMediaType())
            )
            .build()
            .create(KomgaService::class.java)
    }

    private fun normalizeBaseUrl(baseUrl: String): String {
        val trimmed = baseUrl.trim()
        val withProtocol = when {
            trimmed.startsWith("http://") -> trimmed
            trimmed.startsWith("https://") -> trimmed
            else -> "http://$trimmed"
        }
        return if (withProtocol.endsWith("/")) withProtocol else "$withProtocol/"
    }

    private fun <T> Result<T>.mapError(): Result<T> {
        return fold(
            onSuccess = { Result.success(it) },
            onFailure = { error ->
                val mapped = when (error) {
                    is HttpException -> {
                        if (error.code() == 401) {
                            IllegalStateException("Authentication failed. Check username/password.")
                        } else {
                            IllegalStateException("Server error: HTTP ${error.code()}")
                        }
                    }

                    is IOException -> IllegalStateException("Cannot connect to server.")
                    else -> IllegalStateException(error.message ?: "Unknown network error.")
                }
                Result.failure(mapped)
            }
        )
    }
}
