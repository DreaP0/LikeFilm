package com.likefilm.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.likefilm.domain.Genre
import com.likefilm.domain.Person
import com.likefilm.domain.SortOption

@Composable
fun <T> FilterChipDropdown(
    label: String,
    options: List<T>,
    selected: T?,
    optionLabel: (T) -> String,
    onSelect: (T?) -> Unit,
    allowClear: Boolean = true
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        FilterChip(
            selected = selected != null,
            onClick = { expanded = true },
            label = {
                Text(
                    if (selected != null) "$label: ${optionLabel(selected)}" else label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, null, Modifier.size(18.dp)) }
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (allowClear) {
                DropdownMenuItem(
                    text = { Text("Все") },
                    onClick = { onSelect(null); expanded = false }
                )
            }
            options.forEach { opt ->
                DropdownMenuItem(
                    text = { Text(optionLabel(opt)) },
                    onClick = { onSelect(opt); expanded = false },
                    trailingIcon = {
                        if (opt == selected) Icon(Icons.Filled.Check, null)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FilterSortBar(
    genres: List<Genre>,
    directors: List<Person>,
    genreFilter: Int?,
    directorFilter: Long?,
    sort: SortOption,
    onGenre: (Int?) -> Unit,
    onDirector: (Long?) -> Unit,
    onSort: (SortOption) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        FilterChipDropdown(
            label = "Жанр",
            options = genres,
            selected = genres.find { it.id == genreFilter },
            optionLabel = { it.name },
            onSelect = { onGenre(it?.id) }
        )
        FilterChipDropdown(
            label = "Режиссёр",
            options = directors,
            selected = directors.find { it.id == directorFilter },
            optionLabel = { it.name },
            onSelect = { onDirector(it?.id) }
        )
        FilterChipDropdown(
            label = "Сортировка",
            options = SortOption.entries.toList(),
            selected = sort,
            optionLabel = { it.label },
            onSelect = { onSort(it ?: SortOption.ADDED_DESC) },
            allowClear = false
        )
    }
}