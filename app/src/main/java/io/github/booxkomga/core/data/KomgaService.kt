package io.github.booxkomga.core.data

import kotlinx.serialization.json.JsonElement
import okhttp3.ResponseBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface KomgaService {
    @GET("api/v1/libraries")
    suspend fun getLibraries(): List<KomgaLibraryDto>

    @POST("api/v1/series/list")
    suspend fun getSeriesList(
        @Body request: KomgaSeriesSearchRequest,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 200,
        @Query("sort") sort: List<String>? = null
    ): KomgaPageResponse<KomgaSeriesDto>

    @GET("api/v1/series/new")
    suspend fun getSeriesNew(
        @Query("library_id") libraryId: String,
        @Query("deleted") deleted: Boolean = false,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 200
    ): KomgaPageResponse<KomgaSeriesDto>

    @GET("api/v1/series")
    suspend fun getSeriesDeprecated(
        @Query("search") search: String,
        @Query("size") size: Int = 300
    ): KomgaPageResponse<KomgaSeriesDto>

    @POST("api/v1/books/list")
    suspend fun getBooksList(
        @Body request: KomgaBookSearchRequest,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 200,
        @Query("sort") sort: List<String>? = null
    ): KomgaPageResponse<KomgaBookDto>

    @GET("api/v1/books")
    suspend fun getBooks(
        @Query("series_id") seriesIdSnake: String? = null,
        @Query("seriesId") seriesIdCamel: String? = null,
        @Query("size") size: Int = 500
    ): KomgaPageResponse<KomgaBookDto>

    @GET("api/v1/series/{seriesId}/books")
    suspend fun getSeriesBooks(
        @Path("seriesId") seriesId: String,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 200
    ): KomgaPageResponse<KomgaBookDto>

    @GET("api/v1/books/{bookId}")
    suspend fun getBookById(
        @Path("bookId") bookId: String
    ): KomgaBookDto

    @GET("api/v1/books/{bookId}/pages")
    suspend fun getBookPagesRaw(
        @Path("bookId") bookId: String
    ): JsonElement

    @PATCH("api/v1/books/{bookId}/read-progress")
    suspend fun markBookReadProgress(
        @Path("bookId") bookId: String,
        @Body update: ReadProgressUpdateDto
    )

    @GET("api/v1/books/{bookId}/pages/{pageNumber}")
    suspend fun getBookPageImage(
        @Path("bookId") bookId: String,
        @Path("pageNumber") pageNumber: Int
    ): ResponseBody
}
