package com.likefilm.data

import com.likefilm.data.local.entity.MovieEntity
import com.likefilm.data.remote.MovieDetailsDto
import com.likefilm.data.remote.MovieDto
import com.likefilm.data.remote.VideosDto
import com.likefilm.domain.Movie
import com.likefilm.domain.Person

fun MovieDto.toDomain() = Movie(
    id = id, title = title, posterPath = poster_path,
    overview = overview ?: "", releaseDate = release_date,
    rating = vote_average ?: 0.0, genreIds = genre_ids ?: emptyList()
)

fun MovieDetailsDto.toDomain() = Movie(
    id = id, title = title, posterPath = poster_path,
    overview = overview ?: "", releaseDate = release_date,
    rating = vote_average ?: 0.0,
    genreIds = genres?.map { it.id } ?: emptyList(),
    genreNames = genres?.map { it.name } ?: emptyList(),
    directors = credits?.crew
        ?.filter { it.job == "Director" }
        ?.map { Person(it.id, it.name) }
        ?.distinctBy { it.id }
        ?: emptyList(),
    writers = credits?.crew
        ?.filter { it.job == "Screenplay" || it.job == "Writer" || it.job == "Story" }
        ?.map { Person(it.id, it.name) }
        ?.distinctBy { it.id }
        ?: emptyList(),
    producers = credits?.crew
        ?.filter { it.job == "Producer" }
        ?.map { Person(it.id, it.name) }
        ?.distinctBy { it.id }
        ?: emptyList(),
    trailerKey = pickTrailerKey(videos),
    runtime = runtime
)

private fun pickTrailerKey(videos: VideosDto?): String? {
    val yt = videos?.results?.filter { it.site == "YouTube" && it.key.isNotBlank() }
        ?: return null
    return (yt.firstOrNull { it.type == "Trailer" && it.official == true }
        ?: yt.firstOrNull { it.type == "Trailer" }
        ?: yt.firstOrNull { it.type == "Teaser" }
        ?: yt.firstOrNull())?.key
}

fun MovieEntity.toDomain(genreNames: List<String> = emptyList()) = Movie(
    id = id, title = title, posterPath = posterPath,
    overview = overview, releaseDate = releaseDate,
    rating = rating, genreNames = genreNames,
    directors = parsePeople(directorIds, directorNames),
    writers = parsePeople(writerIds, writerNames),
    producers = parsePeople(producerIds, producerNames),
    trailerKey = trailerKey.takeIf { it.isNotBlank() && it != "NONE" },
    runtime = runtime.takeIf { it > 0 }
)

private fun parsePeople(ids: String, names: String): List<Person> {
    if (ids.isBlank() || ids == "NONE") return emptyList()
    val idList = ids.split("|").mapNotNull { it.toLongOrNull() }
    val nameList = names.split("|")
    return idList.mapIndexed { i, id -> Person(id, nameList.getOrElse(i) { "" }) }
        .filter { it.name.isNotBlank() && it.name != "NONE" }
}

fun Movie.toEntity(
    isFavorite: Boolean = false,
    addedAt: Long = System.currentTimeMillis()
) = MovieEntity(
    id = id, title = title, posterPath = posterPath,
    overview = overview, releaseDate = releaseDate,
    rating = rating, isFavorite = isFavorite, addedAt = addedAt,
    directorIds = directors.joinToString("|") { it.id.toString() },
    directorNames = directors.joinToString("|") { it.name },
    producerIds = producers.joinToString("|") { it.id.toString() },
    producerNames = producers.joinToString("|") { it.name },
    trailerKey = trailerKey ?: "",
    writerIds = writers.joinToString("|") { it.id.toString() },
    writerNames = writers.joinToString("|") { it.name },
    runtime = runtime ?: 0
)