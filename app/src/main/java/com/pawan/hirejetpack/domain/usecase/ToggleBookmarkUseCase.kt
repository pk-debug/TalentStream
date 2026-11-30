package com.pawan.hirejetpack.domain.usecase

import com.pawan.hirejetpack.data.BookmarkRepository
import kotlinx.coroutines.flow.Flow

/**
 * Exposes bookmark observation and the action for toggling one job's saved state.
 *
 * @param bookmarkRepository Storage contract that owns bookmark state.
 */
class ToggleBookmarkUseCase(
    private val bookmarkRepository: BookmarkRepository
) {
    val bookmarkedIds: Flow<Set<String>> = bookmarkRepository.bookmarkedIds

    /**
     * Adds the job to bookmarks if absent, or removes it if already saved.
     *
     * @param jobId Identifier of the job to toggle.
     */
    suspend operator fun invoke(jobId: String) {
        bookmarkRepository.toggleBookmark(jobId)
    }
}
