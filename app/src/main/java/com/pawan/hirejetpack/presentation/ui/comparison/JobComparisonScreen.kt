@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.pawan.hirejetpack.presentation.ui.comparison

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pawan.hirejetpack.domain.Job
import com.pawan.hirejetpack.domain.UserProfile
import com.pawan.hirejetpack.domain.usecase.CalculateSkillMatchUseCase
import com.pawan.hirejetpack.presentation.state.SavedJobsViewModel

/**
 * Lets the user choose up to two bookmarked jobs and compare their key details.
 *
 * Each role is displayed in a side-by-side card. The cards scroll horizontally
 * so all comparison details remain readable on a phone-sized screen.
 *
 * @param viewModel Supplies the saved jobs and handles bookmark updates.
 * @param onBack Called when the user returns to the previous screen.
 * @param onJobClick Opens the selected job's detail screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JobComparisonScreen(
    viewModel: SavedJobsViewModel,
    onBack: () -> Unit,
    onJobClick: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectionMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(uiState.jobs) {
        val savedIds = uiState.jobs.map { it.id }.toSet()
        selectedIds = selectedIds.filter { it in savedIds }.toSet()
        if (selectedIds.isEmpty()) {
            selectedIds = uiState.jobs.take(2).map { it.id }.toSet()
        }
    }

    val selectedJobs = uiState.jobs.filter { it.id in selectedIds }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Compare Jobs") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            uiState.jobs.isEmpty() -> {
                ComparisonMessage(
                    text = "No saved jobs to compare yet. Save jobs from the feed and they will appear here.",
                    modifier = Modifier.padding(paddingValues)
                )
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Select up to two saved jobs",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Compare role details and see how your sample skill profile matches each role.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        uiState.jobs.forEach { job ->
                            FilterChip(
                                selected = job.id in selectedIds,
                                onClick = {
                                    selectionMessage = null
                                    selectedIds = when {
                                        job.id in selectedIds -> selectedIds - job.id
                                        selectedIds.size < 2 -> selectedIds + job.id
                                        else -> {
                                            selectionMessage = "Compare up to two jobs at a time. Deselect one to choose another."
                                            selectedIds
                                        }
                                    }
                                },
                                label = { Text(job.title, maxLines = 1) }
                            )
                        }
                    }

                    selectionMessage?.let { message ->
                        Text(
                            text = message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    if (uiState.jobs.size < 2) {
                        Text(
                            text = "Save one more job to compare roles side by side.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    Text(
                        text = "Comparison",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        selectedJobs.forEach { job ->
                            JobComparisonCard(
                                job = job,
                                onJobClick = { onJobClick(job.id) }
                            )
                        }
                        if (selectedJobs.size == 1 && uiState.jobs.size > 1) {
                            Card(modifier = Modifier.width(280.dp)) {
                                Text(
                                    text = "Select another saved job above to see it next to this role.",
                                    modifier = Modifier.padding(20.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (selectedJobs.isEmpty()) {
                            Card(modifier = Modifier.width(280.dp)) {
                                Text(
                                    text = "Choose a saved job above to start comparing.",
                                    modifier = Modifier.padding(20.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Shows one role's details and skill match inside a horizontally scrollable card.
 *
 * @param job Job whose information should be displayed.
 * @param onJobClick Opens the full details for this role.
 */
@Composable
private fun JobComparisonCard(job: Job, onJobClick: () -> Unit) {
    val match = remember(job.id) {
        CalculateSkillMatchUseCase().invoke(
            candidateSkills = UserProfile("", "", "").skills,
            job = job
        )
    }

    Card(modifier = Modifier.width(280.dp)) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = job.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = job.company,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "${match.matchPercent}% skill match",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            ComparisonDetail("Location", job.location)
            ComparisonDetail("Experience", job.experienceRange)
            ComparisonDetail("Salary", job.salary)
            ComparisonDetail("Domain", job.domain)
            ComparisonDetail("Description", job.description.ifBlank { "No description provided." })
            ComparisonDetail(
                "Matched skills",
                match.matchedSkills.joinToString().ifBlank { "No matching skills found." }
            )
            ComparisonDetail(
                "Skills to prepare",
                match.missingSkills.joinToString().ifBlank { "No listed skill gaps." }
            )
            ComparisonDetail(
                "Interview prep",
                job.interviewPrepTopics.joinToString().ifBlank { "No prep topics provided." }
            )

            Button(onClick = onJobClick, modifier = Modifier.fillMaxWidth()) {
                Text("View role details")
            }
        }
    }
}

/**
 * Displays one labeled value in a job comparison card.
 *
 * @param label Short name of the detail being compared.
 * @param value Detail value, or a helpful message when the data is missing.
 */
@Composable
private fun ComparisonDetail(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
}

/**
 * Shows a centered message for empty or unavailable comparison content.
 *
 * @param text Explanation shown to the user.
 * @param modifier Layout modifiers supplied by the calling screen.
 */
@Composable
private fun ComparisonMessage(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
