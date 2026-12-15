package com.likefilm.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "movies")
data class MovieEntity(
    @PrimaryKey val id: Long,
    val title: String,
    val posterPath: String?,
    val overview: String,
    val releaseDate: String?,
    val rating: Double,
    val isFavorite: Boolean = false,
    val addedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "") val directorIds: String = "",
    @ColumnInfo(defaultValue = "") val directorNames: String = "",
    @ColumnInfo(defaultValue = "") val producerNames: String = "",
    @ColumnInfo(defaultValue = "") val trailerKey: String = "",
    @ColumnInfo(defaultValue = "") val writerNames: String = "",
    @ColumnInfo(defaultValue = "0") val runtime: Int = 0,
    @ColumnInfo(defaultValue = "") val writerIds: String = "",
    @ColumnInfo(defaultValue = "") val producerIds: String = ""
)

@Entity(tableName = "genres")
data class GenreEntity(
    @PrimaryKey val id: Int,
    val name: String
)

@Entity(tableName = "movie_genres", primaryKeys = ["movieId", "genreId"])
data class MovieGenreEntity(
    val movieId: Long,
    val genreId: Int
)

@Entity(tableName = "watchlist", primaryKeys = ["movieId"])
data class WatchlistEntity(
    val movieId: Long,
    val status: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_ratings", primaryKeys = ["movieId"])
data class UserRatingEntity(
    val movieId: Long,
    val myRating: Int,
    val review: String?,
    val watchedAt: Long
)

data class WatchlistItem(
    @Embedded val movie: MovieEntity,
    val status: String,
    val watchAddedAt: Long
)