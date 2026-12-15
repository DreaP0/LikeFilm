package com.likefilm.ui.components

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.likefilm.domain.Movie

private const val LOOP_START = 10_000
private const val RESUME_DELAY_MS = 2_000L

@Composable
fun AutoScrollRow(
    movies: List<Movie>,
    direction: Int = 1,
    autoScroll: Boolean = true,
    onMovieClick: (Movie) -> Unit
) {
    if (movies.isEmpty()) return
    val state = rememberLazyListState(initialFirstVisibleItemIndex = LOOP_START)
    val speedPx = with(LocalDensity.current) { 28.dp.toPx() }
    var lastInteraction by remember { mutableLongStateOf(0L) }

    LaunchedEffect(state) {
        snapshotFlow { state.isScrollInProgress }.collect { scrolling ->
            if (!scrolling) lastInteraction = System.currentTimeMillis()
        }
    }

    LaunchedEffect(state, movies.size, direction, autoScroll) {
        if (!autoScroll) return@LaunchedEffect
        var prev = withFrameMillis { it }
        while (true) {
            val now = withFrameMillis { it }
            val dt = (now - prev).coerceAtMost(100L) / 1000f
            prev = now
            val idle = System.currentTimeMillis() - lastInteraction >= RESUME_DELAY_MS
            if (idle && !state.isScrollInProgress) {
                val consumed = state.scrollBy(direction * speedPx * dt)
                if (consumed == 0f) {
                    state.scrollToItem(
                        LOOP_START + state.firstVisibleItemIndex % movies.size,
                        state.firstVisibleItemScrollOffset
                    )
                }
            }
        }
    }

    LazyRow(
        state = state,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(horizontal = 16.dp)
    ) {
        items(count = Int.MAX_VALUE, key = { it }) { i ->
            val m = movies[i % movies.size]
            MovieCard(m) { onMovieClick(m) }
        }
    }
}