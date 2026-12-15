package com.likefilm.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.likefilm.domain.PersonWork
import com.likefilm.domain.posterUrl
import com.likefilm.ui.components.MovieRow
import com.likefilm.ui.rememberRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonScreen(personId: Long, onBack: () -> Unit, onMovie: (Long) -> Unit) {
    val repo = rememberRepository()
    var name by remember { mutableStateOf("") }
    var photo by remember { mutableStateOf<String?>(null) }
    var works by remember { mutableStateOf<List<PersonWork>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }
    var roleFilter by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(personId) { roleFilter = null }

    LaunchedEffect(personId, retry) {
        loading = true; error = false
        val p = runCatching { repo.person(personId) }.getOrNull()
        name = p?.name ?: "Автор"
        photo = p?.profile_path
        val w = runCatching { repo.personWorks(personId) }
        works = w.getOrDefault(emptyList())
        error = w.isFailure
        loading = false
    }

    val presentRoles = works.flatMap { it.roles }.distinct()
    val priority = listOf("Режиссёр", "Сценарист", "Продюсер", "Актёр")
    val orderedRoles = priority.filter { it in presentRoles } +
            presentRoles.filter { it !in priority }.sorted()
    val counts = works.flatMap { it.roles }.groupingBy { it }.eachCount()
    val visible = if (roleFilter == null) works else works.filter { roleFilter in it.roles }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад")
                    }
                }
            )
        }
    ) { padding ->
        when {
            loading -> Box(Modifier.fillMaxSize().padding(padding)) {
                CircularProgressIndicator(Modifier.align(Alignment.Center))
            }
            error -> Column(
                Modifier.fillMaxSize().padding(padding).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("Не удалось загрузить фильмографию 😕")
                Spacer(Modifier.height(12.dp))
                Button(onClick = { retry++ }) { Text("Повторить") }
            }
            else -> Column(Modifier.fillMaxSize().padding(padding)) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (photo != null) {
                        AsyncImage(
                            model = posterUrl(photo, "w185"),
                            contentDescription = name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(72.dp).clip(CircleShape)
                        )
                        Spacer(Modifier.width(12.dp))
                    }
                    Column {
                        Text(name, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            if (roleFilter == null) "Работ в кино: ${works.size}"
                            else "Показано ${visible.size} из ${works.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (orderedRoles.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    // ЗАМЕНИЛИ FlowRow НА LazyRow
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = roleFilter == null,
                                onClick = { roleFilter = null },
                                label = { Text("Все · ${works.size}") }
                            )
                        }
                        items(orderedRoles) { role ->
                            FilterChip(
                                selected = roleFilter == role,
                                onClick = { roleFilter = if (roleFilter == role) null else role },
                                label = { Text("$role · ${counts[role] ?: 0}") }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                if (visible.isEmpty()) {
                    // ДОБАВИЛИ weight(1f)
                    Column(Modifier.weight(1f).padding(16.dp)) {
                        Text("Под выбранную роль работ не найдено")
                        TextButton(onClick = { roleFilter = null }) { Text("Показать все") }
                    }
                } else {
                    // ДОБАВИЛИ weight(1f)
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(visible, key = { it.movie.id }) { w ->
                            val roles = if (roleFilter != null && roleFilter in w.roles) {
                                listOf(roleFilter) + w.roles.filter { it != roleFilter }
                            } else w.roles
                            MovieRow(
                                movie = w.movie,
                                extraLine = roles.joinToString(", "),
                                onClick = { onMovie(w.movie.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}