package com.likefilm.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.likefilm.domain.Movie
import com.likefilm.domain.Person
import com.likefilm.domain.WatchStatus
import com.likefilm.domain.formatReleaseDate
import com.likefilm.domain.formatRuntime
import com.likefilm.domain.posterUrl
import com.likefilm.domain.ratingLabel
import com.likefilm.ui.openTrailer
import com.likefilm.ui.rememberRepository
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(movieId: Long, onBack: () -> Unit, onPerson: (Long) -> Unit) {
    val repo = rememberRepository()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var movie by remember { mutableStateOf<Movie?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf(false) }
    var retryTick by remember { mutableIntStateOf(0) }
    var isFav by remember { mutableStateOf(false) }
    var watchStatus by remember { mutableStateOf<WatchStatus?>(null) }
    var myRating by remember { mutableFloatStateOf(0f) }
    var review by remember { mutableStateOf("") }

    LaunchedEffect(movieId, retryTick) {
        loading = true; error = false
        movie = runCatching { repo.getMovieDetails(movieId) }.getOrNull()
        error = movie == null
        isFav = repo.isFavorite(movieId)
        watchStatus = repo.getWatchStatus(movieId)
        repo.getRating(movieId)?.let {
            myRating = it.myRating.toFloat()
            review = it.review ?: ""
        }
        loading = false
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        movie?.title ?: "Фильм",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад")
                    }
                },
                actions = {
                    IconButton(
                        enabled = movie != null,
                        onClick = {
                            val m = movie ?: return@IconButton
                            scope.launch {
                                repo.setFavorite(m, !isFav)
                                isFav = !isFav
                            }
                        }
                    ) {
                        Icon(
                            if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Избранное",
                            tint = MaterialTheme.colorScheme.primary
                        )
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
                Text("Не удалось загрузить фильм 😕")
                Spacer(Modifier.height(12.dp))
                Button(onClick = { retryTick++ }) { Text("Повторить") }
            }
            else -> movie?.let { m ->
                val crew = buildList {
                    if (m.directors.isNotEmpty()) add("Режиссёр" to m.directors)
                    if (m.writers.isNotEmpty()) add("Сценарист" to m.writers)
                    if (m.producers.isNotEmpty()) add("Продюсер" to m.producers)
                }
                val trailerKey = m.trailerKey

                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    Row {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.width(140.dp)
                        ) {
                            Box(
                                Modifier
                                    .height(210.dp)
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                val url = posterUrl(m.posterPath)
                                if (url != null) {
                                    AsyncImage(
                                        model = url,
                                        contentDescription = m.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(Icons.Filled.Movie, null, Modifier.align(Alignment.Center))
                                }
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text(m.title, style = MaterialTheme.typography.headlineSmall)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "${formatReleaseDate(m.releaseDate)}  •  ${ratingLabel(m.rating)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            formatRuntime(m.runtime)?.let { rt ->
                                Spacer(Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Filled.Schedule,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        rt,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (m.genreNames.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    m.genreNames.joinToString(", "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (trailerKey != null) {
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                val opened = openTrailer(context, trailerKey)
                                if (!opened) {
                                    scope.launch {
                                        snackbar.showSnackbar("Не удалось открыть трейлер")
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.OpenInNew, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Смотреть трейлер на YouTube")
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Text("Описание", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(m.overview.ifBlank { "Описание отсутствует." })

                    if (crew.isNotEmpty()) {
                        Spacer(Modifier.height(16.dp))
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp)) {
                                crew.forEachIndexed { i, (label, people) ->
                                    if (i > 0) Spacer(Modifier.height(10.dp))
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        people.forEach { p ->
                                            AssistChip(
                                                onClick = { onPerson(p.id) },
                                                label = { Text(p.name) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))
                    Text("Статус просмотра", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WatchStatus.entries.forEach { s ->
                            FilterChip(
                                selected = watchStatus == s,
                                onClick = {
                                    scope.launch {
                                        if (watchStatus == s) {
                                            repo.removeWatchStatus(m.id)
                                            watchStatus = null
                                        } else {
                                            repo.setWatchStatus(m, s)
                                            watchStatus = s
                                        }
                                    }
                                },
                                label = { Text(s.label()) }
                            )
                        }
                    }

                    Spacer(Modifier.height(20.dp))
                    Text(
                        if (myRating > 0) "Моя оценка: ${myRating.toInt()}/10"
                        else "Моя оценка: ещё не оценён",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Slider(
                        value = myRating.coerceAtLeast(1f),
                        onValueChange = { myRating = it },
                        onValueChangeFinished = {
                            scope.launch { repo.saveRating(m.id, myRating.toInt(), review) }
                        },
                        valueRange = 1f..10f,
                        steps = 8
                    )

                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = review,
                        onValueChange = { review = it },
                        label = { Text("Мой отзыв") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            scope.launch {
                                repo.saveRating(m.id, myRating.toInt(), review)
                                snackbar.showSnackbar("Сохранено ✓")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Сохранить оценку и отзыв") }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}