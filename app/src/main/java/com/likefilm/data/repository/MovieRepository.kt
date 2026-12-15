package com.likefilm.data.repository

import com.likefilm.data.local.LikeFilmDatabase
import com.likefilm.data.local.entity.*
import com.likefilm.data.remote.PersonDto
import com.likefilm.data.remote.RetrofitClient
import com.likefilm.data.toDomain
import com.likefilm.data.toEntity
import com.likefilm.domain.*

class MovieRepository(private val db: LikeFilmDatabase) {
    private val dao = db.movieDao()
    private val api = RetrofitClient.api

    suspend fun popular(): List<Movie> = api.popular().results.map { it.toDomain() }
    suspend fun topRated(): List<Movie> = api.topRated().results.map { it.toDomain() }
    suspend fun upcoming(): List<Movie> = api.upcoming().results.map { it.toDomain() }
    suspend fun search(query: String): List<Movie> = api.search(query).results.map { it.toDomain() }

    suspend fun person(id: Long): PersonDto = api.person(id)

    suspend fun personWorks(personId: Long): List<PersonWork> {
        val dto = api.personCredits(personId)
        val acc = linkedMapOf<Long, Pair<Movie, LinkedHashSet<String>>>()
        fun add(credit: com.likefilm.data.remote.PersonCreditDto, role: String) {
            val movie = Movie(
                id = credit.id, title = credit.title, posterPath = credit.poster_path,
                overview = "", releaseDate = credit.release_date,
                rating = credit.vote_average ?: 0.0
            )
            acc.getOrPut(credit.id) { movie to linkedSetOf() }.second.add(role)
        }
        dto.crew?.forEach { add(it, crewRoleLabel(it.job)) }
        dto.cast?.forEach { add(it, "Актёр") }
        return acc.values
            .map { PersonWork(it.first, it.second.toList()) }
            .sortedWith(
                compareByDescending<PersonWork> { it.movie.releaseDate ?: "" }
                    .thenByDescending { it.movie.rating }
            )
    }

    suspend fun cacheGenresIfNeeded() {
        if (dao.getAllGenres().isEmpty()) {
            dao.upsertGenres(api.genres().genres.map { GenreEntity(it.id, it.name) })
        }
    }

    suspend fun discoverByGenre(genreId: Int): List<Movie> =
        withoutSaved(api.discover(withGenres = genreId.toString(), minVotes = 200).results.map { it.toDomain() })

    suspend fun discoverByDirector(personId: Long): List<Movie> =
        withoutSaved(api.discover(withCrew = personId.toString(), minVotes = 30).results.map { it.toDomain() })

    private suspend fun withoutSaved(list: List<Movie>): List<Movie> {
        val saved = dao.allMovieIds().toSet()
        return list.filter { it.id !in saved }
    }

    suspend fun favoriteGenres(limit: Int = 2): List<Genre> =
        dao.topGenreIds(limit).mapNotNull { id -> dao.genreName(id)?.let { Genre(id, it) } }

    suspend fun favoriteDirectors(limit: Int = 2): List<Person> {
        val counts = mutableMapOf<Long, Pair<Person, Int>>()
        dao.getSavedMovies().forEach { e ->
            e.toDomain().directors.forEach { p ->
                counts[p.id] = p to ((counts[p.id]?.second ?: 0) + 1)
            }
        }
        return counts.values.sortedByDescending { it.second }.take(limit).map { it.first }
    }

    suspend fun refreshMissingCredits(limit: Int = 6) {
        dao.getSavedMovies()
            .filter {
                it.directorIds.isBlank() || it.trailerKey.isBlank() ||
                        it.writerIds.isBlank() || it.producerIds.isBlank() || it.runtime == 0
            }
            .take(limit)
            .forEach { e ->
                runCatching { api.details(e.id).toDomain() }.getOrNull()?.let { remote ->
                    ensureCached(remote, authoritative = true)
                }
            }
    }

    suspend fun getMovieDetails(id: Long): Movie {
        val local = dao.getMovie(id)
        if (local != null && local.directorIds.isNotBlank() && local.trailerKey.isNotBlank() &&
            local.writerIds.isNotBlank() && local.producerIds.isNotBlank() && local.runtime != 0
        ) {
            return local.toDomain(dao.getGenresForMovie(id))
        }
        val remote = runCatching { api.details(id).toDomain() }.getOrNull()
        if (remote != null) {
            ensureCached(remote, authoritative = true)
            return remote
        }
        return local?.toDomain(dao.getGenresForMovie(id))
            ?: throw IllegalStateException("Фильм недоступен офлайн")
    }

    private fun idsField(list: List<Person>, fetched: Boolean, existing: String?): String = when {
        list.isNotEmpty() -> list.joinToString("|") { it.id.toString() }
        fetched -> "NONE"
        else -> existing ?: ""
    }

    private fun namesField(list: List<Person>, existing: String?): String =
        if (list.isNotEmpty()) list.joinToString("|") { it.name } else (existing ?: "")

    suspend fun ensureCached(movie: Movie, authoritative: Boolean = false) {
        runCatching { cacheGenresIfNeeded() }
        val existing = dao.getMovie(movie.id)
        val existingDomain = existing?.toDomain()
        var m = movie
        var fetched = authoritative
        if (!authoritative && m.directors.isEmpty() && existing?.directorIds.isNullOrBlank()) {
            runCatching { api.details(movie.id).toDomain() }.getOrNull()?.let {
                m = it; fetched = true
            }
        }
        val directors = m.directors.ifEmpty { existingDomain?.directors ?: emptyList() }
        val writers = m.writers.ifEmpty { existingDomain?.writers ?: emptyList() }
        val producers = m.producers.ifEmpty { existingDomain?.producers ?: emptyList() }
        val trailer = m.trailerKey ?: if (fetched) "NONE" else (existing?.trailerKey ?: "")
        val runtimeField = m.runtime ?: if (fetched) -1 else (existing?.runtime ?: 0)
        val entity = m.toEntity(
            isFavorite = existing?.isFavorite ?: false,
            addedAt = existing?.addedAt ?: System.currentTimeMillis()
        ).copy(
            directorIds = idsField(directors, fetched, existing?.directorIds),
            directorNames = namesField(directors, existing?.directorNames),
            writerIds = idsField(writers, fetched, existing?.writerIds),
            writerNames = namesField(writers, existing?.writerNames),
            producerIds = idsField(producers, fetched, existing?.producerIds),
            producerNames = namesField(producers, existing?.producerNames),
            trailerKey = trailer,
            runtime = runtimeField
        )
        dao.upsertMovie(entity)
        if (m.genreIds.isNotEmpty()) {
            if (m.genreNames.size == m.genreIds.size) {
                dao.upsertGenres(m.genreIds.zip(m.genreNames) { id, name -> GenreEntity(id, name) })
            }
            dao.upsertMovieGenres(m.genreIds.map { MovieGenreEntity(m.id, it) })
        }
    }

    suspend fun setFavorite(movie: Movie, favorite: Boolean) {
        ensureCached(movie)
        dao.setFavorite(movie.id, favorite)
    }

    suspend fun isFavorite(id: Long): Boolean = dao.isFavorite(id)

    fun observeFavorites() = dao.observeFavorites()
    fun observeWatchlist() = dao.observeWatchlist()

    suspend fun enrich(
        entities: List<MovieEntity>,
        statuses: Map<Long, WatchStatus> = emptyMap()
    ): List<SavedMovie> {
        val links = dao.allMovieGenres().groupBy { it.movieId }
        val genreMap = dao.getAllGenres().associateBy { it.id }
        return entities.map { e ->
            val domain = e.toDomain()
            SavedMovie(
                movie = domain,
                genres = links[e.id]?.mapNotNull { l ->
                    genreMap[l.genreId]?.let { Genre(it.id, it.name) }
                } ?: emptyList(),
                directors = domain.directors,
                status = statuses[e.id],
                addedAt = e.addedAt
            )
        }
    }

    suspend fun setWatchStatus(movie: Movie, status: WatchStatus) {
        ensureCached(movie)
        dao.upsertWatchlist(WatchlistEntity(movie.id, status.name))
    }

    suspend fun removeWatchStatus(id: Long) = dao.deleteWatchlist(id)

    suspend fun getWatchStatus(id: Long): WatchStatus? =
        dao.getWatchStatus(id)?.let { WatchStatus.valueOf(it) }

    suspend fun saveRating(id: Long, rating: Int, review: String?) =
        dao.upsertRating(
            UserRatingEntity(id, rating, review?.takeIf { it.isNotBlank() }, System.currentTimeMillis())
        )

    suspend fun getRating(id: Long) = dao.getRating(id)
}