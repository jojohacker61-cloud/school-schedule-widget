package ru.school.schedule

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import ru.school.schedule.feature.schedule.BellsRoute
import ru.school.schedule.feature.schedule.ScheduleRoute
import ru.school.schedule.feature.schedule.SubjectsRoute
import ru.school.schedule.feature.settings.AboutRoute
import ru.school.schedule.feature.settings.AppearanceRoute
import ru.school.schedule.feature.settings.BackupRoute
import ru.school.schedule.feature.settings.GeneralSettingsRoute
import ru.school.schedule.feature.settings.HyperOsRoute
import ru.school.schedule.feature.settings.SettingsRoute
import ru.school.schedule.feature.settings.WidgetsRoute
import ru.school.schedule.feature.today.TodayRoute

private object Routes {
    const val TODAY = "today"
    const val SCHEDULE = "schedule"
    const val SUBJECTS = "subjects"
    const val BELLS = "bells"
    const val SETTINGS = "settings"
    const val APPEARANCE = "appearance"
    const val WIDGETS = "widgets"
    const val GENERAL = "general"
    const val HYPEROS = "hyperos"
    const val BACKUP = "backup"
    const val ABOUT = "about"
}

private val navSlideSpec = tween<IntOffset>(
    durationMillis = 280,
    easing = FastOutSlowInEasing,
)

@Composable
fun SchoolScheduleNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val selectedTab = selectedTabFor(navController, currentRoute)

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            AppBottomBar(
                selectedTab = selectedTab,
                onTabSelected = { tab -> selectTab(navController, selectedTab, currentRoute, tab) },
            )
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.TODAY,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            enterTransition = {
                val direction = tabTransitionDirection()
                slideInHorizontally(animationSpec = navSlideSpec) { direction * it }
            },
            exitTransition = {
                val direction = tabTransitionDirection()
                slideOutHorizontally(animationSpec = navSlideSpec) { -direction * it }
            },
            popEnterTransition = { slideInHorizontally(animationSpec = navSlideSpec) { -it } },
            popExitTransition = { slideOutHorizontally(animationSpec = navSlideSpec) { it } },
            predictivePopEnterTransition = { _ ->
                slideInHorizontally(animationSpec = navSlideSpec) { -it }
            },
            predictivePopExitTransition = { _ ->
                slideOutHorizontally(animationSpec = navSlideSpec) { it }
            },
        ) {
            composable(Routes.TODAY) {
                TodayRoute(
                    onOpenSchedule = { navigateToTab(navController, AppTab.SCHEDULE) },
                )
            }
            composable(Routes.SCHEDULE) {
                ScheduleRoute(
                    onBack = { navController.popBackStack() },
                    onOpenSubjects = { navigateToTab(navController, AppTab.SUBJECTS) },
                    onOpenBells = { navController.navigate(Routes.BELLS) },
                )
            }
            composable(Routes.SUBJECTS) {
                SubjectsRoute(onBack = { navController.popBackStack() })
            }
            composable(Routes.BELLS) {
                BellsRoute(onBack = { navController.popBackStack() })
            }
            composable(Routes.SETTINGS) {
                SettingsRoute(
                    appVersion = BuildConfig.VERSION_NAME,
                    onOpenAppearance = { navController.navigate(Routes.APPEARANCE) },
                    onOpenWidgets = { navController.navigate(Routes.WIDGETS) },
                    onOpenGeneral = { navController.navigate(Routes.GENERAL) },
                    onOpenHyperOs = { navController.navigate(Routes.HYPEROS) },
                    onOpenBackup = { navController.navigate(Routes.BACKUP) },
                    onOpenAbout = { navController.navigate(Routes.ABOUT) },
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.APPEARANCE) {
                AppearanceRoute(onBack = { navController.popBackStack() })
            }
            composable(Routes.WIDGETS) {
                WidgetsRoute(onBack = { navController.popBackStack() })
            }
            composable(Routes.GENERAL) {
                GeneralSettingsRoute(
                    onOpenBells = { navController.navigate(Routes.BELLS) },
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.HYPEROS) {
                HyperOsRoute(onBack = { navController.popBackStack() })
            }
            composable(Routes.BACKUP) {
                BackupRoute(onBack = { navController.popBackStack() })
            }
            composable(Routes.ABOUT) {
                AboutRoute(
                    appVersion = BuildConfig.VERSION_NAME,
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}

private fun tabOrderForRoute(route: String?): Int? = when (route) {
    Routes.TODAY -> 0
    Routes.SUBJECTS -> 1
    Routes.SCHEDULE, Routes.BELLS -> 2
    Routes.SETTINGS, Routes.APPEARANCE, Routes.WIDGETS,
    Routes.GENERAL, Routes.HYPEROS, Routes.BACKUP, Routes.ABOUT -> 3
    else -> null
}

private fun androidx.compose.animation.AnimatedContentTransitionScope<NavBackStackEntry>
    .tabTransitionDirection(): Int {
    val from = tabOrderForRoute(initialState.destination.route) ?: return 1
    val to = tabOrderForRoute(targetState.destination.route) ?: return 1
    return if (to >= from) 1 else -1
}

private fun selectedTabFor(navController: NavController, route: String?): AppTab = when (route) {
    Routes.TODAY, null -> AppTab.TODAY
    Routes.SUBJECTS -> AppTab.SUBJECTS
    Routes.SCHEDULE -> AppTab.SCHEDULE
    Routes.BELLS -> if (
        navController.previousBackStackEntry?.destination?.route == Routes.GENERAL
    ) {
        AppTab.SETTINGS
    } else {
        AppTab.SCHEDULE
    }
    Routes.WIDGETS -> AppTab.SETTINGS
    Routes.SETTINGS, Routes.APPEARANCE, Routes.GENERAL,
    Routes.HYPEROS, Routes.BACKUP, Routes.ABOUT -> AppTab.SETTINGS
    else -> AppTab.TODAY
}

private fun selectTab(
    navController: NavController,
    selectedTab: AppTab,
    currentRoute: String?,
    tab: AppTab,
) {
    if (tab == selectedTab) {
        if (currentRoute != tab.route) {
            navController.popBackStack(tab.route, inclusive = false)
        }
        return
    }
    navigateToTab(navController, tab)
}

private fun navigateToTab(navController: NavController, tab: AppTab) {
    navController.navigate(tab.route) {
        popUpTo(Routes.TODAY) {
            inclusive = false
            saveState = false
        }
        launchSingleTop = true
        restoreState = false
    }
}
