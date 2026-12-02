package com.pawan.hirejetpack.presentation.navigation

/**
 * [Screen] — sealed class defining every top-level navigation route.
 *
 * OOP Concept: Type-Safe Abstraction
 * Using a sealed class instead of raw string constants means the compiler
 * catches typos in route names, and every destination is enumerable in
 * one place.
 *
 * Staff note: [Home] and [Profile] used to be separate routes here.
 * They're gone — both are now tabs inside [Main]'s bottom navigation
 * (see [com.pawan.hirejetpack.presentation.ui.main.BottomNavItem]), not
 * destinations the `NavHost` itself knows about. [JobDetail] stays a
 * `NavHost`-level route because it's something you genuinely PUSH and
 * BACK out of, unlike a tab switch.
 *
 * @param route Navigation route pattern for this destination.
 */
sealed class Screen(val route: String) {
    /** Login destination shown when the app starts. */
    object Login : Screen("login_screen")
    /** Main destination containing the app's tab-based screens. */
    object Main : Screen("main_screen")
    /** Destination containing the embedded market analytics screen. */
    object Analytics : Screen("analytics_screen")
    /** Destination for comparing bookmarked jobs side by side. */
    object JobComparison : Screen("job_comparison_screen")

    /** Job detail destination; its route pattern accepts a job identifier. */
    object JobDetail : Screen("job_detail_screen/{jobId}") {
        /**
         * Creates a concrete job-detail route for navigation.
         *
         * @param jobId Identifier of the job to display.
         * @return The route string containing the supplied job identifier.
         */
        fun createRoute(jobId: String) = "job_detail_screen/$jobId"
    }
}