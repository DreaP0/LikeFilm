package com.likefilm.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.likefilm.LikeFilmApp
import com.likefilm.data.repository.MovieRepository

@Composable
fun rememberRepository(): MovieRepository {
    val app = LocalContext.current.applicationContext as LikeFilmApp
    return remember { app.repository }
}

/** Сначала приложение YouTube, при его отсутствии — браузер. */
fun openTrailer(context: Context, youtubeKey: String): Boolean {
    val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse("vnd.youtube:$youtubeKey"))
    val webIntent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("https://www.youtube.com/watch?v=$youtubeKey")
    )
    return runCatching { context.startActivity(appIntent); true }.getOrNull()
        ?: runCatching { context.startActivity(webIntent); true }.getOrDefault(false)
}