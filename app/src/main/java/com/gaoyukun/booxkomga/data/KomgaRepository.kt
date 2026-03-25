package com.gaoyukun.booxkomga.data

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import java.io.IOException

interface ReaderRemoteDataSource {
    suspend fun fetchBookPages(
        session: KomgaSession,
        bookId: String
    ): Result<List<Int>>

    suspend fun fetchBookPageImage(
        session: KomgaSession,
        bookId: String,
        pageNumber: Int
    ): Result<ByteArray>

    suspend fun fetchBookReadProgressPage(
        session: KomgaSession,
        bookId: String
    ): Result<Int?>

    suspend fun updateBookReadProgress(
        session: KomgaSession,
        bookId: String,
        pageNumber: Int
    ): Result<Unit>
}

class KomgaRepository : ReaderRemoteDataSource {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    fun buildSession(
        primaryBaseUrl: String,
        backupBaseUrl: String?,
        username: String,
        password: String
    ): KomgaSession {
        val normalizedPrimary = normalizeBaseUrl(primaryBaseUrl)
        val normalizedBackup = backupBaseUrl
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?.let(::normalizeBaseUrl)
            ?.takeIf { it != normalizedPrimary }

        return KomgaSession(
            primaryBaseUrl = normalizedPrimary,
            backupBaseUrl = normalizedBackup,
            username = username,
            password = password
        )
    }

    fun buildSession(baseUrl: String, username: String, password: String): KomgaSession {
        return buildSession(
            primaryBaseUrl = baseUrl,
            backupBaseUrl = null,
            username = username,
            password = password
        )
    }

    suspend fun validateSession(session: KomgaSession): Result<Unit> = runCatching {
        withFailover(session) { service ->
            service.getLibraries()
            Unit
        }
    }.mapError()

    suspend fun fetchLibraries(session: KomgaSession): Result<List<LibraryItem>> = runCatching {
        withFailover(session) { service ->
            service.getLibraries().map { dto ->
                LibraryItem(
                    id = dto.id,
                    name = dto.name
                )
            }
        }
    }.mapError()

    suspend fun fetchSeries(
        session: KomgaSession,
        libraryId: String
    ): Result<List<SeriesItem>> = runCatching {
        withFailover(session) { service ->
            fetchAllSeriesFromService(
                service = service,
                libraryId = libraryId
            ).map(::mapSeriesDto)
        }
    }.mapError()

    suspend fun fetchAllSeries(
        session: KomgaSession,
        libraryId: String
    ): Result<List<SeriesItem>> = runCatching {
        withFailover(session) { service ->
            fetchAllSeriesFromService(
                service = service,
                libraryId = libraryId
            ).map(::mapSeriesDto)
        }
    }.mapError()

    suspend fun fetchRecentlyAddedSeries(
        session: KomgaSession,
        libraryId: String
    ): Result<List<SeriesItem>> = runCatching {
        withFailover(session) { service ->
            fetchRecentlyAddedSeriesFromService(
                service = service,
                libraryId = libraryId
            ).map(::mapSeriesDto)
        }
    }.mapError()

    suspend fun fetchKeepReadingBooks(
        session: KomgaSession,
        libraryId: String
    ): Result<List<LibraryBookItem>> = runCatching {
        withFailover(session) { service ->
            fetchBooksBySearchFromService(
                service = service,
                request = buildKeepReadingBooksSearchRequest(libraryId),
                sort = listOf("readProgress.readDate,desc")
            ).map(::mapLibraryBookDto)
        }
    }.mapError()

    suspend fun fetchRecentlyAddedBooks(
        session: KomgaSession,
        libraryId: String
    ): Result<List<LibraryBookItem>> = runCatching {
        withFailover(session) { service ->
            fetchBooksBySearchFromService(
                service = service,
                request = buildRecentlyAddedBooksSearchRequest(libraryId),
                sort = listOf("createdDate,desc")
            ).map(::mapLibraryBookDto)
        }
    }.mapError()

    suspend fun searchSeries(
        session: KomgaSession,
        query: String
    ): Result<List<SeriesItem>> = runCatching {
        withFailover(session) { service ->
            searchSeriesFromService(
                service = service,
                query = query
            )
        }
    }.mapError()

    suspend fun fetchBooks(
        session: KomgaSession,
        seriesId: String
    ): Result<List<BookItem>> = runCatching {
        withFailover(session) { service ->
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

            scopedBooks.map(::mapBookDto)
        }
    }.mapError()

    override suspend fun fetchBookPages(
        session: KomgaSession,
        bookId: String
    ): Result<List<Int>> = runCatching {
        withFailover(session) { service ->
            parsePageNumbers(service.getBookPagesRaw(bookId))
        }
    }.mapError()

    override suspend fun fetchBookPageImage(
        session: KomgaSession,
        bookId: String,
        pageNumber: Int
    ): Result<ByteArray> = runCatching {
        withFailover(session) { service ->
            service.getBookPageImage(bookId = bookId, pageNumber = pageNumber).bytes()
        }
    }.mapError()

    override suspend fun fetchBookReadProgressPage(
        session: KomgaSession,
        bookId: String
    ): Result<Int?> = runCatching {
        withFailover(session) { service ->
            service.getBookById(bookId).readProgress?.page
        }
    }.mapError()

    override suspend fun updateBookReadProgress(
        session: KomgaSession,
        bookId: String,
        pageNumber: Int
    ): Result<Unit> = runCatching {
        withFailover(session) { service ->
            service.markBookReadProgress(
                bookId = bookId,
                update = ReadProgressUpdateDto(page = pageNumber)
            )
            Unit
        }
    }.mapError()

    private suspend fun searchSeriesFromService(
        service: KomgaService,
        query: String
    ): List<SeriesItem> {
        val normalizedQuery = query.trim()
        if (normalizedQuery.isBlank()) return emptyList()

        val content = try {
            service.getSeriesList(
                request = KomgaSeriesSearchRequest(fullTextSearch = normalizedQuery)
            ).content
        } catch (error: HttpException) {
            if (error.code() == 404 || error.code() == 405) {
                service.getSeriesDeprecated(
                    search = normalizedQuery
                ).content
            } else {
                throw error
            }
        }

        return content.map(::mapSeriesDto)
    }

    private suspend fun fetchAllSeriesFromService(
        service: KomgaService,
        libraryId: String
    ): List<KomgaSeriesDto> {
        return fetchSeriesBySearchFromService(
            service = service,
            request = buildAllSeriesSearchRequest(libraryId),
            sort = listOf("metadata.titleSort,asc")
        )
    }

    private suspend fun fetchRecentlyAddedSeriesFromService(
        service: KomgaService,
        libraryId: String
    ): List<KomgaSeriesDto> {
        val series = mutableListOf<KomgaSeriesDto>()
        var page = 0

        while (true) {
            val response = service.getSeriesNew(
                libraryId = libraryId,
                deleted = false,
                page = page,
                size = 200
            )
            if (response.content.isEmpty()) break
            series += response.content

            val isLast = response.last ?: response.totalPages?.let { page >= it - 1 } ?: true
            if (isLast) break

            page += 1
            if (page > 500) break
        }

        return series
    }

    private suspend fun fetchSeriesBySearchFromService(
        service: KomgaService,
        request: KomgaSeriesSearchRequest,
        sort: List<String>? = null
    ): List<KomgaSeriesDto> {
        val series = mutableListOf<KomgaSeriesDto>()
        var page = 0

        while (true) {
            val response = service.getSeriesList(
                request = request,
                page = page,
                size = 200,
                sort = sort
            )
            if (response.content.isEmpty()) break
            series += response.content

            val isLast = response.last ?: response.totalPages?.let { page >= it - 1 } ?: true
            if (isLast) break

            page += 1
            if (page > 500) break
        }

        return series
    }

    private suspend fun fetchBooksBySearchFromService(
        service: KomgaService,
        request: KomgaBookSearchRequest,
        sort: List<String>? = null
    ): List<KomgaBookDto> {
        val books = mutableListOf<KomgaBookDto>()
        var page = 0

        while (true) {
            val response = service.getBooksList(
                request = request,
                page = page,
                size = 200,
                sort = sort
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
                if (content is JsonArray) content else JsonArray(emptyList())
            }

            else -> JsonArray(emptyList())
        }

        return pagesArray
            .mapIndexedNotNull { index, element ->
                when (element) {
                    is JsonObject -> {
                        element["number"]?.jsonPrimitive?.intOrNull
                            ?: element["pageNumber"]?.jsonPrimitive?.intOrNull
                            ?: index + 1
                    }

                    else -> element.jsonPrimitive.intOrNull ?: (index + 1)
                }
            }
            .distinct()
            .sorted()
    }

    private suspend fun <T> withFailover(
        session: KomgaSession,
        request: suspend (KomgaService) -> T
    ): T {
        return try {
            request(createService(baseUrl = session.primaryBaseUrl, session = session))
        } catch (primaryError: Throwable) {
            val backupBaseUrl = session.backupBaseUrl
            if (backupBaseUrl.isNullOrBlank() || !shouldTryBackup(primaryError)) {
                throw primaryError
            }
            request(createService(baseUrl = backupBaseUrl, session = session))
        }
    }

    private fun shouldTryBackup(error: Throwable): Boolean {
        return when (error) {
            is IOException -> true
            is HttpException -> error.code() in 500..599
            else -> false
        }
    }

    private fun mapSeriesDto(dto: KomgaSeriesDto): SeriesItem {
        return SeriesItem(
            id = dto.id,
            title = dto.metadata?.title.orEmpty().ifBlank { dto.name.orEmpty().ifBlank { "Untitled" } },
            booksCount = dto.booksCount ?: 0
        )
    }

    private fun mapBookDto(dto: KomgaBookDto): BookItem {
        val pagesCount = dto.media?.pagesCount
        val progressPage = dto.readProgress?.page
        val hasReadProgress = dto.readProgress != null
        val isRead = dto.readProgress?.completed == true
        val progressPercent = when {
            isRead -> 100
            progressPage != null && pagesCount != null && pagesCount > 0 ->
                ((progressPage.toFloat() / pagesCount.toFloat()) * 100f).toInt().coerceIn(0, 100)

            hasReadProgress -> 0
            else -> null
        }

        return BookItem(
            id = dto.id,
            title = dto.metadata?.title.orEmpty().ifBlank { dto.name.orEmpty().ifBlank { "Untitled" } },
            number = dto.metadata?.number?.trim()?.ifBlank { null },
            isRead = isRead,
            hasReadProgress = hasReadProgress,
            readProgressPercent = progressPercent
        )
    }

    private fun mapLibraryBookDto(dto: KomgaBookDto): LibraryBookItem {
        val pagesCount = dto.media?.pagesCount
        val progressPage = dto.readProgress?.page
        val progressPercent = when {
            dto.readProgress?.completed == true -> 100
            progressPage != null && pagesCount != null && pagesCount > 0 ->
                ((progressPage.toFloat() / pagesCount.toFloat()) * 100f).toInt().coerceIn(0, 100)

            else -> null
        }

        return LibraryBookItem(
            id = dto.id,
            title = dto.metadata?.title.orEmpty().ifBlank { dto.name.orEmpty().ifBlank { "Untitled" } },
            number = dto.metadata?.number?.trim()?.ifBlank { null },
            seriesId = dto.seriesId.orEmpty(),
            seriesTitle = dto.seriesTitle.orEmpty().ifBlank { "Untitled" },
            progressPage = progressPage,
            progressPagesCount = pagesCount,
            progressPercent = progressPercent
        )
    }

    private fun createService(baseUrl: String, session: KomgaSession): KomgaService {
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
            .baseUrl(baseUrl)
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
                        if (error.code() == 401 || error.code() == 403) {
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

internal fun buildAllSeriesSearchRequest(libraryId: String): KomgaSeriesSearchRequest {
    return KomgaSeriesSearchRequest(
        condition = KomgaSearchCondition(
            allOf = listOf(
                buildConditionClause("libraryId", buildOperator("is", libraryId)),
                buildConditionClause("deleted", buildOperator("isFalse"))
            )
        )
    )
}

internal fun buildKeepReadingBooksSearchRequest(libraryId: String): KomgaBookSearchRequest {
    return KomgaBookSearchRequest(
        condition = KomgaSearchCondition(
            allOf = listOf(
                buildConditionClause("libraryId", buildOperator("is", libraryId)),
                buildConditionClause("readStatus", buildOperator("is", "IN_PROGRESS")),
                buildConditionClause("mediaStatus", buildOperator("is", "READY")),
                buildConditionClause("deleted", buildOperator("isFalse"))
            )
        )
    )
}

internal fun buildRecentlyAddedBooksSearchRequest(libraryId: String): KomgaBookSearchRequest {
    return KomgaBookSearchRequest(
        condition = KomgaSearchCondition(
            allOf = listOf(
                buildConditionClause("libraryId", buildOperator("is", libraryId)),
                buildConditionClause("mediaStatus", buildOperator("is", "READY")),
                buildConditionClause("deleted", buildOperator("isFalse"))
            )
        )
    )
}

internal fun buildConditionClause(
    field: String,
    operator: JsonObject
): JsonObject {
    return buildJsonObject {
        put(field, operator)
    }
}

internal fun buildOperator(
    operator: String,
    value: String? = null
): JsonObject {
    return buildJsonObject {
        put("operator", JsonPrimitive(operator))
        if (value != null) {
            put("value", JsonPrimitive(value))
        }
    }
}
