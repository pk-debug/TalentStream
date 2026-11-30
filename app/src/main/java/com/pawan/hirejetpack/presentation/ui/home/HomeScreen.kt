package com.pawan.hirejetpack.presentation.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pawan.hirejetpack.presentation.state.HomeViewModel

/**
 * [HomeScreenContent] — the Job Feed tab's body: search bar + filters + job list.
 *
 * The search input is state-hoisted so selecting or clearing a recent query
 * always keeps the text field and filtered results in sync.
 *
 * @param viewModel Supplies job, search, recent-query, and bookmark state.
 * @param onJobClick Called with the selected job identifier to open its details.
 */
@Composable
fun HomeScreenContent(
    viewModel: HomeViewModel,
    onJobClick: (String) -> Unit
) {
    val homeState by viewModel.uiState.collectAsStateWithLifecycle()
    val searchText by viewModel.searchText.collectAsStateWithLifecycle()
    val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        JobSearchField(
            value = searchText,
            onQueryChanged = viewModel::onSearchQueryChanged,
            onSearchTriggered = viewModel::onSearchTriggered,
            onClear = viewModel::onClearSearch
        )

        if (homeState.searchQuery.isBlank() && recentSearches.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(recentSearches) { query ->
                    FilterChip(
                        selected = false,
                        onClick = {
                            viewModel.onSearchQueryChanged(query)
                            viewModel.onSearchTriggered(query)
                        },
                        label = { Text(query) }
                    )
                }
            }
        }

        // Filter Tags Row
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(homeState.availableTags) { tag ->
                val isSelected = tag in homeState.selectedTags
                FilterChip(
                    selected = isSelected,
                    onClick = { viewModel.toggleTag(tag) },
                    label = { Text(tag) },
                    leadingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Filled.Clear,
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize)
                            )
                        }
                    } else null
                )
            }
        }

        Text(
            text = "${homeState.jobs.size} roles",
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.outline
        )

        when {
            homeState.jobs.isNotEmpty() -> {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(homeState.jobs, key = { it.id }) { job ->
                        JobCard(
                            job = job,
                            isBookmarked = job.id in homeState.bookmarkedIds,
                            onClick = { onJobClick(job.id) },
                            onBookmarkClick = { viewModel.toggleBookmark(job.id) }
                        )
                    }
                }
            }

            homeState.searchQuery.isNotBlank() -> {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No jobs match \"${homeState.searchQuery}\".")
                }
            }

            else -> {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No jobs available right now.")
                }
            }
        }
    }
}

/**
 * Draws the job search field and forwards edits, submission, and clearing.
 *
 * Editing updates the query as the user types; submitting separately records
 * the query as recent, while clearing empties the current search.
 *
 * @param value Text currently shown in the field.
 * @param onQueryChanged Called whenever the entered text changes.
 * @param onSearchTriggered Called when the keyboard's Search action is used.
 * @param onClear Called when the clear icon is selected.
 */
@Composable
private fun JobSearchField(
    value: String,
    onQueryChanged: (String) -> Unit,
    onSearchTriggered: (String) -> Unit,
    onClear: () -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = {
            onQueryChanged(it)
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        placeholder = { Text("Search title, company, location, skill...") },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = {
                    onClear()
                }) {
                    Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                }
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = {
            onSearchTriggered(value)
        })
    )
}