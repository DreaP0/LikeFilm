package com.likefilm.data.remote

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

data class GenreDto(val id: Int, val name: String)
data class GenreListResponse(val genres: List<GenreDto>)

data class CrewDto(val id: Long, val name: String, val job: String?)
data class CreditsDto(val crew: List<CrewDto>?)

data class VideoDto(
    val key: String,
    val site: String,
    val type: String,
    val name: String?,
    val official: Boolean?
)
data class VideosDto(val results: List<VideoDto>?)

data class PersonDto(val id: Long, val name: String, val profile_path: String?)

data class PersonCreditDto(
    val id: Long,
    val title: String,
    val poster_path: String?,
    val release_date: String?,
    val vote_average: Double?,
    val job: String?,
    val character: String?
)
data class PersonCreditsDto(
    val cast: List<PersonCreditDto>?,
    val crew: List<PersonCreditDto>?
)

data class MovieDto(
    val id: Long,
    val title: String,
    val poster_path: String?,
    val overview: String?,
    val release_date: String?,
    val vote_average: Double?,
    val genre_ids: List<Int>?
)

data class MovieDetailsDto(
    val id: Long,
    val title: String,
    val poster_path: String?,
    val overview: String?,
    val release_date: String?,
    val vote_average: Double?,
    val runtime: Int?,
    val genres: List<GenreDto>?,
    val credits: CreditsDto?,
    val videos: VideosDto?
)

data class SearchResponse(val results: List<MovieDto>)

interface TmdbApi {
    @GET("search/movie")
    suspend fun search(
        @Query("query") query: String,
        @Query("language") language: String = "ru-RU",
        @Query("include_adult") includeAdult: Boolean = false,
        @Query("page") page: Int = 1
    ): SearchResponse

    @GET("movie/popular")
    suspend fun popular(
        @Query("language") language: String = "ru-RU",
        @Query("page") page: Int = 1
    ): SearchResponse

    @GET("movie/top_rated")
    suspend fun topRated(
        @Query("language") language: String = "ru-RU",
        @Query("page") page: Int = 1
    ): SearchResponse

    @GET("movie/upcoming")
    suspend fun upcoming(
        @Query("language") language: String = "ru-RU",
        @Query("page") page: Int = 1
    ): SearchResponse

    @GET("discover/movie")
    suspend fun discover(
        @Query("language") language: String = "ru-RU",
        @Query("sort_by") sortBy: String = "popularity.desc",
        @Query("with_genres") withGenres: String? = null,
        @Query("with_crew") withCrew: String? = null,
        @Query("vote_count.gte") minVotes: Int? = null,
        @Query("page") page: Int = 1
    ): SearchResponse

    @GET("movie/{id}")
    suspend fun details(
        @Path("id") id: Long,
        @Query("language") language: String = "ru-RU",
        @Query("append_to_response") append: String = "credits,videos"
    ): MovieDetailsDto

    @GET("person/{id}")
    suspend fun person(
        @Path("id") id: Long,
        @Query("language") language: String = "ru-RU"
    ): PersonDto

    @GET("person/{id}/movie_credits")
    suspend fun personCredits(
        @Path("id") id: Long,
        @Query("language") language: String = "ru-RU"
    ): PersonCreditsDto

    @GET("genre/movie/list")
    suspend fun genres(
        @Query("language") language: String = "ru-RU"
    ): GenreListResponse
}