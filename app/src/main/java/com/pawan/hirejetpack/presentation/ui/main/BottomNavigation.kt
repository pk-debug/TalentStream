package com.pawan.hirejetpack.presentation.ui.main

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * [BottomNavItem] — the app's four top-level, always-visible destinations.
 *
 * OOP note: an `enum class` (rather than a sealed class, which [Screen]
 * uses) is the right tool specifically because these four tabs are a
 * fixed, exhaustive, ordered set that will never take a runtime
 * parameter — exactly what enums are for. [Screen.JobDetail] needs a
 * sealed class because it carries a `jobId` argument; nothing here does.
 * Picking between "enum" and "sealed class" isn't a style preference —
 * it should track whether the cases carry data or not.
 *
 * @param title Short label shown in the tab bar and app bar.
 * @param icon Icon used to represent this destination.
 */
enum class BottomNavItem(val title: String, val icon: ImageVector) {
    /** Job search and recommendations. */
    Home("Job Feed", Icons.Filled.Home),
    /** Chat interface for the AI career assistant. */
    Copilot("AI Copilot", Icons.Filled.AutoAwesome),
    /** Jobs bookmarked by the user. */
    Saved("Saved", Icons.Filled.Bookmark),
    /** Jobs the user has applied to. */
    Applications("Applied", Icons.Filled.Assignment),
    /** User profile, theme selection, and analytics link. */
    Profile("Profile", Icons.Filled.AccountCircle)
}