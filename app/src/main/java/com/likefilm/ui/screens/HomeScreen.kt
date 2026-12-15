package com.likefilm.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.likefilm.domain.Genre
import com.likefilm.domain.Movie
import com.likefilm.domain.Person
import com.likefilm.ui.components.AutoScrollRow
import com.likefilm.ui.components.MovieCard
import com.likefilm.ui.navigation.Screen
import com.likefilm.ui.rememberRepository
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(navController: NavController) {
    val repo = rememberRepository()
    var autoScroll by remember { mutableStateOf(true) }

    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Movie>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf(false) }
    var searchRetry by remember { mutableIntStateOf(0) }

    var popular by remember { mutableStateOf<List<Movie>>(emptyList()) }
    var topRated by remember { mutableStateOf<List<Movie>>(emptyList()) }
    var upcoming by remember { mutableStateOf<List<Movie>>(emptyList()) }
    var genrePicks by remember { mutableStateOf<List<Pair<Genre, List<Movie>>>>(emptyList()) }
    var directorPicks by remember { mutableStateOf<List<Pair<Person, List<Movie>>>>(emptyList()) }
    var ready by remember { mutableStateOf(false) }
    var homeError by remember { mutableStateOf(false) }
    var homeRetry by remember { mutableIntStateOf(0) }

    LaunchedEffect(homeRetry) {
        ready = false; homeError = false
        runCatching { repo.cacheGenresIfNeeded() }
        runCatching { repo.refreshMissingCredits() }
        val p = runCatching { repo.popular() }
        popular = p.getOrDefault(emptyList())
        homeError = p.isFailure
        ready = true
        topRated = runCatching { repo.topRated() }.getOrDefault(emptyList())
        upcoming = runCatching { repo.upcoming() }.getOrDefault(emptyList())
        genrePicks = repo.favoriteGenres(2).mapNotNull { g ->
            val list = runCatching { repo.discoverByGenre(g.id) }.getOrDefault(emptyList())
            if (list.isNotEmpty()) g to list else null
        }
        directorPicks = repo.favoriteDirectors(2).mapNotNull { d ->
            val list = runCatching { repo.discoverByDirector(d.id) }.getOrDefault(emptyList())
            if (list.isNotEmpty()) d to list else null
        }
    }

    val searchActive = query.trim().length >= 2
    LaunchedEffect(query, searchRetry) {
        if (!searchActive) {
            results = emptyList(); searching = false; searchError = false
            return@LaunchedEffect
        }
        searching = true; searchError = false
        delay(400)
        val r = runCatching { repo.search(query.trim()) }
        results = r.getOrDefault(emptyList())
        searchError = r.isFailure
        searching = false
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("LikeFilm", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Твой каталог любимых фильмов",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = { autoScroll = !autoScroll }) {
                Icon(
                    if (autoScroll) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (autoScroll) "Остановить автопрокрутку" else "Запустить автопрокрутку",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Поиск фильма") },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Filled.Close, "Очистить")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
        )

        Box(Modifier.weight(1f)) {
            when {
                searchActive -> when {
                    searching -> Box(Modifier.fillMaxSize()) {
                        CircularProgressIndicator(Modifier.align(Alignment.Center))
                    }
                    searchError -> Column(
                        Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("Нет соединения с TMDB 😕")
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { searchRetry++ }) { Text("Повторить") }
                    }
                    results.isEmpty() -> Box(Modifier.fillMaxSize().padding(16.dp)) {
                        Text("Ничего не найдено 🤷")
                    }
                    else -> LazyVerticalGrid(
                        columns = GridCells.Adaptive(140.dp),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(results, key = { it.id }) { m ->
                            MovieCard(m) { navController.navigate(Screen.Detail.build(m.id)) }
                        }
                    }
                }
                !ready -> Box(Modifier.fillMaxSize()) {
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                }
                homeError && popular.isEmpty() -> Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("Не удалось загрузить. Проверь интернет.")
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { homeRetry++ }) { Text("Повторить") }
                }
                else -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    RowSection("Популярное сейчас", popular, 1, autoScroll, navController)
                    RowSection("Топ рейтинга", topRated, -1, autoScroll, navController)

                    genrePicks.forEachIndexed { i, (g, list) ->
                        RowSection(
                            if (i == 0) "Потому что ты любишь: ${g.name}" else "Ещё в жанре «${g.name}»",
                            list, if (i % 2 == 0) 1 else -1, autoScroll, navController
                        )
                    }
                    directorPicks.forEachIndexed { i, (d, list) ->
                        RowSection(
                            "Любимый режиссёр: ${d.name}",
                            list, if (i % 2 == 0) -1 else 1, autoScroll, navController
                        )
                    }

                    if (genrePicks.isEmpty() && directorPicks.isEmpty()) {
                        Card(Modifier.fillMaxWidth().padding(16.dp)) {
                            Column(Modifier.padding(16.dp)) {
                                Text("Персональные подборки", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Добавь фильмы в избранное или «Смотреть» — и здесь появятся ряды по любимым жанрам и режиссёрам.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    RowSection("Скоро в кино", upcoming, 1, autoScroll, navController)
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun RowSection(
    title: String,
    movies: List<Movie>,
    direction: Int,
    autoScroll: Boolean,
    navController: NavController
) {
    if (movies.isEmpty()) return
    Text(
        title,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)
    )
    AutoScrollRow(movies, direction, autoScroll) {
        navController.navigate(Screen.Detail.build(it.id))
    }
}