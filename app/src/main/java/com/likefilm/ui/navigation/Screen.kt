package com.likefilm.ui.navigation

sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object Favorites : Screen("favorites")
    data object Watchlist : Screen("watchlist")
    data object Detail : Screen("detail/{movieId}") {
        fun build(id: Long) = "detail/$id"
    }
    data object Person : Screen("person/{personId}") {
        fun build(id: Long) = "person/$id"
    }
}