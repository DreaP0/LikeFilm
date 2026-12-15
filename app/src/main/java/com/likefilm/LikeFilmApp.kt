package com.likefilm

import android.app.Application
import com.likefilm.data.local.LikeFilmDatabase
import com.likefilm.data.repository.MovieRepository

class LikeFilmApp : Application() {
    lateinit var repository: MovieRepository
    override fun onCreate() {
        super.onCreate()
        repository = MovieRepository(LikeFilmDatabase.get(this))
    }
}