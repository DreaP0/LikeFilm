package com.likefilm.data.local.dao

import androidx.room.*
import com.likefilm.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MovieDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMovie(movie: MovieEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGenres(genres: List<GenreEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMovieGenres(links: List<MovieGenreEntity>)

    @Query("SELECT * FROM movies WHERE isFavorite = 1 ORDER BY addedAt DESC")
    fun observeFavorites(): Flow<List<MovieEntity>>

    @Query("SELECT * FROM movies WHERE id = :id")
    suspend fun getMovie(id: Long): MovieEntity?

    @Query("UPDATE movies SET isFavorite = :fav WHERE id = :id")
    suspend fun setFavorite(id: Long, fav: Boolean)

    @Query("SELECT EXISTS(SELECT 1 FROM movies WHERE id = :id AND isFavorite = 1)")
    suspend fun isFavorite(id: Long): Boolean

    @Query("SELECT * FROM genres")
    suspend fun getAllGenres(): List<GenreEntity>

    @Query("SELECT name FROM genres WHERE id = :id")
    suspend fun genreName(id: Int): String?

    @Query("""
        SELECT g.name FROM genres g
        INNER JOIN movie_genres mg ON g.id = mg.genreId
        WHERE mg.movieId = :movieId
    """)
    suspend fun getGenresForMovie(movieId: Long): List<String>

    @Query("SELECT * FROM movie_genres")
    suspend fun allMovieGenres(): List<MovieGenreEntity>

    @Query("SELECT id FROM movies")
    suspend fun allMovieIds(): List<Long>

    @Query("SELECT * FROM movies WHERE isFavorite = 1 OR id IN (SELECT movieId FROM watchlist)")
    suspend fun getSavedMovies(): List<MovieEntity>

    @Query("""
        SELECT mg.genreId FROM movie_genres mg
        WHERE mg.movieId IN (
            SELECT id FROM movies WHERE isFavorite = 1
            UNION SELECT movieId FROM watchlist
        )
        GROUP BY mg.genreId ORDER BY COUNT(*) DESC LIMIT :limit
    """)
    suspend fun topGenreIds(limit: Int): List<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWatchlist(item: WatchlistEntity)

    @Query("DELETE FROM watchlist WHERE movieId = :id")
    suspend fun deleteWatchlist(id: Long)

    @Query("SELECT status FROM watchlist WHERE movieId = :id")
    suspend fun getWatchStatus(id: Long): String?

    @Query("""
        SELECT m.*, w.status AS status, w.addedAt AS watchAddedAt
        FROM movies m INNER JOIN watchlist w ON m.id = w.movieId
        ORDER BY w.addedAt DESC
    """)
    fun observeWatchlist(): Flow<List<WatchlistItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRating(rating: UserRatingEntity)

    @Query("SELECT * FROM user_ratings WHERE movieId = :id")
    suspend fun getRating(id: Long): UserRatingEntity?
}