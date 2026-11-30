package com.pawan.hirejetpack.presentation.state

import com.pawan.hirejetpack.domain.Job

/**
 * [HomeUiState] — Single Source of Truth for the Home screen.
 *
 * Noob note: this is "everything the Home screen needs in order to draw
 * itself" bundled into one object.
 * Staff note: exposing this wrapper (instead of a bare
 * `StateFlow<List<Job>>`) means adding `error: String?` later doesn't
 * change the shape consumers collect — one state object, one collector,
 * no risk of `isLoading` and `jobs` updating on different frames.
 */
data class HomeUiState(
    /** Jobs matching the current search text and selected tags. */
    val jobs: List<Job> = emptyList(),
    /** Current search text displayed by the search field. */
    val searchQuery: String = "",
    /** Identifiers of jobs currently bookmarked by the user. */
    val bookmarkedIds: Set<String> = emptySet(),
    /** Tags currently selected as job filters. */
    val selectedTags: Set<String> = emptySet(),
    /** All distinct tags available for filtering. */
    val availableTags: List<String> = emptyList(),
    /** Whether the job list is still being loaded. */
    val isLoading: Boolean = false
)