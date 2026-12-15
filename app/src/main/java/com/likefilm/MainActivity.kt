package com.likefilm

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.likefilm.ui.navigation.Screen
import com.likefilm.ui.screens.*
import com.likefilm.ui.theme.LikeFilmTheme

private data class BottomItem(val route: String, val label: String, val icon: ImageVector)

private val bottomItems = listOf(
    BottomItem(Screen.Home.route, "Главная", Icons.Filled.Home),
    BottomItem(Screen.Favorites.route, "Избранное", Icons.Filled.Favorite),
    BottomItem(Screen.Watchlist.route, "Смотреть", Icons.Filled.VideoLibrary)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LikeFilmTheme {
                val navController = rememberNavController()
                val backStack by navController.currentBackStackEntryAsState()
                val currentRoute = backStack?.destination?.route
                val showBar = bottomItems.any { it.route == currentRoute }

                Scaffold(
                    bottomBar = {
                        if (showBar) {
                            NavigationBar {
                                bottomItems.forEach { item ->
                                    NavigationBarItem(
                                        selected = currentRoute == item.route,
                                        onClick = {
                                            navController.navigate(item.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = { Icon(item.icon, item.label) },
                                        label = { Text(item.label) }
                                    )
                                }
                            }
                        }
                    }
                ) { padding ->
                    NavHost(
                        navController = navController,
                        startDestination = Screen.Home.route,
                        modifier = Modifier.padding(padding)
                    ) {
                        composable(Screen.Home.route) { HomeScreen(navController) }
                        composable(Screen.Favorites.route) { FavoritesScreen(navController) }
                        composable(Screen.Watchlist.route) { WatchlistScreen(navController) }
                        composable(
                            Screen.Detail.route,
                            arguments = listOf(navArgument("movieId") { type = NavType.LongType })
                        ) { entry ->
                            DetailScreen(
                                movieId = entry.arguments!!.getLong("movieId"),
                                onBack = { navController.popBackStack() },
                                onPerson = { navController.navigate(Screen.Person.build(it)) }
                            )
                        }
                        composable(
                            Screen.Person.route,
                            arguments = listOf(navArgument("personId") { type = NavType.LongType })
                        ) { entry ->
                            PersonScreen(
                                personId = entry.arguments!!.getLong("personId"),
                                onBack = { navController.popBackStack() },
                                onMovie = { navController.navigate(Screen.Detail.build(it)) }
                            )
                        }
                    }
                }
            }
        }
    }
}