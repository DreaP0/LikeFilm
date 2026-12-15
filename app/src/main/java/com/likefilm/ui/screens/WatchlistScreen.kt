package com.likefilm.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.likefilm.domain.SavedMovie
import com.likefilm.domain.SortOption
import com.likefilm.domain.WatchStatus
import com.likefilm.domain.savedComparator
import com.likefilm.ui.components.FilterSortBar
import com.likefilm.ui.components.MovieRow
import com.likefilm.ui.navigation.Screen
import com.likefilm.ui.rememberRepository

@Composable
fun WatchlistScreen(navController: NavController) {
    val repo = rememberRepository()
    val items by repo.observeWatchlist().collectAsState(initial = emptyList())

    var saved by remember { mutableStateOf<List<SavedMovie>>(emptyList()) }
    var genreFilter by remember { mutableStateOf<Int?>(null) }
    var directorFilter by remember { mutableStateOf<Long?>(null) }
    var sort by remember { mutableStateOf(SortOption.ADDED_DESC) }

    LaunchedEffect(items) {
        val statuses = items.associate { it.movie.id to WatchStatus.valueOf(it.status) }
        saved = repo.enrich(items.map { it.movie }, statuses)
    }

    val genres = saved.flatMap { it.genres }.distinctBy { it.id }.sortedBy { it.name }
    val directors = saved.flatMap { it.directors }.distinctBy { it.id }.sortedBy { it.name }
    val visible = saved
        .filter { s -> genreFilter == null || s.genres.any { it.id == genreFilter } }
        .filter { s -> directorFilter == null || s.directors.any { it.id == directorFilter } }
        .sortedWith(savedComparator(sort))

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Хочу посмотреть", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(12.dp))
        if (saved.isEmpty()) {
            Text("Список пуст. Отметь статус на странице фильма 🎬")
        } else {
            FilterSortBar(
                genres = genres, directors = directors,
                genreFilter = genreFilter, directorFilter = directorFilter, sort = sort,
                onGenre = { genreFilter = it }, onDirector = { directorFilter = it }, onSort = { sort = it }
            )
            Spacer(Modifier.height(12.dp))
            if (visible.isEmpty()) {
                Text("Под выбранные фильтры ничего не попало")
                TextButton(onClick = { genreFilter = null; directorFilter = null }) {
                    Text("Сбросить фильтры")
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(visible, key = { it.movie.id }) { s ->
                        MovieRow(
                            movie = s.movie,
                            extraLine = s.directors.joinToString(", ") { it.name }.ifBlank { null },
                            onClick = { navController.navigate(Screen.Detail.build(s.movie.id)) },
                            trailing = {
                                Text(
                                    s.status?.label() ?: "",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}