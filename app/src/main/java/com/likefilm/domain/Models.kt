package com.likefilm.domain

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class Person(val id: Long, val name: String)
data class Genre(val id: Int, val name: String)

data class Movie(
    val id: Long,
    val title: String,
    val posterPath: String?,
    val overview: String,
    val releaseDate: String?,
    val rating: Double,
    val genreIds: List<Int> = emptyList(),
    val genreNames: List<String> = emptyList(),
    val directors: List<Person> = emptyList(),
    val writers: List<Person> = emptyList(),
    val producers: List<Person> = emptyList(),
    val trailerKey: String? = null,
    val runtime: Int? = null
)

data class PersonWork(val movie: Movie, val roles: List<String>)

data class SavedMovie(
    val movie: Movie,
    val genres: List<Genre>,
    val directors: List<Person>,
    val status: WatchStatus? = null,
    val addedAt: Long = 0L
)

enum class WatchStatus {
    PLANNED, WATCHING, WATCHED;
    fun label(): String = when (this) {
        PLANNED -> "Планирую"
        WATCHING -> "Смотрю"
        WATCHED -> "Просмотрено"
    }
}

enum class SortOption(val label: String) {
    ADDED_DESC("Сначала новые"),
    RATING_DESC("По рейтингу"),
    TITLE_ASC("По названию"),
    DIRECTOR_ASC("По режиссёру"),
    GENRE_ASC("По жанру")
}

fun savedComparator(sort: SortOption): Comparator<SavedMovie> = when (sort) {
    SortOption.ADDED_DESC -> compareByDescending { it.addedAt }
    SortOption.RATING_DESC -> compareByDescending { it.movie.rating }
    SortOption.TITLE_ASC -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.movie.title }
    SortOption.DIRECTOR_ASC -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.directors.firstOrNull()?.name ?: "\uFFFF" }
    SortOption.GENRE_ASC -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.genres.firstOrNull()?.name ?: "\uFFFF" }
}

fun crewRoleLabel(job: String?): String = when (job) {
    "Director" -> "Режиссёр"
    "Screenplay", "Writer", "Story" -> "Сценарист"
    "Producer" -> "Продюсер"
    "Executive Producer" -> "Исполнительный продюсер"
    null -> "Актёр"
    else -> job
}

fun posterUrl(path: String?, size: String = "w342"): String? =
    path?.let { "https://image.tmdb.org/t/p/$size$it" }

fun ratingLabel(rating: Double): String =
    if (rating > 0.0) "★ ${"%.1f".format(rating)}" else "★ —"

fun formatReleaseDate(raw: String?): String {
    if (raw.isNullOrBlank()) return "Дата неизвестна"
    return runCatching {
        LocalDate.parse(raw).format(
            DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("ru"))
        )
    }.getOrDefault(raw)
}

fun formatRuntime(minutes: Int?): String? {
    if (minutes == null || minutes <= 0) return null
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h > 0 && m > 0 -> "$h ч $m мин"
        h > 0 -> "$h ч"
        else -> "$m мин"
    }
}