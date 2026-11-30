package com.pawan.hirejetpack.presentation.ui.applications

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pawan.hirejetpack.data.local.ApplicationStage
import com.pawan.hirejetpack.presentation.state.ApplicationsViewModel
import com.pawan.hirejetpack.presentation.ui.home.JobCard

/**
 * [ApplicationsScreen] — displays applied jobs with an interactive, Room-persisted
 * Application Stage Tracker (`Submitted` -> `In Review` -> `Interviewing` -> `Offer`).
 *
 * @param viewModel Supplies applied jobs, their stages, and bookmark state.
 * @param onJobClick Called with a job identifier to open its details.
 */
@Composable
fun ApplicationsScreen(
    viewModel: ApplicationsViewModel,
    onJobClick: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    if (uiState.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    } else if (uiState.jobs.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("You haven't applied to any jobs yet.")
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(uiState.jobs, key = { it.id }) { job ->
                val stage = uiState.stagesByJobId[job.id] ?: ApplicationStage.SUBMITTED
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    JobCard(
                        job = job,
                        isBookmarked = job.id in uiState.bookmarkedIds,
                        onClick = { onJobClick(job.id) },
                        onBookmarkClick = { viewModel.toggleBookmark(job.id) }
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Stage: ${stage.label}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FilledTonalButton(
                            onClick = { viewModel.advanceStage(job.id) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text("Advance to ${stage.next().label}")
                        }
                    }
                }
            }
        }
    }
}
