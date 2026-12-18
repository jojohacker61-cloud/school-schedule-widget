package ru.school.schedule

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.IntOffset
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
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
    NavHost(
        navController = navController,
        startDestination = Routes.TODAY,
        enterTransition = { slideInHorizontally(animationSpec = navSlideSpec) { it } },
        exitTransition = { slideOutHorizontally(animationSpec = navSlideSpec) { -it } },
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
                onOpenSchedule = { navController.navigate(Routes.SCHEDULE) },
                onOpenSubjects = { navController.navigate(Routes.SUBJECTS) },
                onOpenWidgets = { navController.navigate(Routes.WIDGETS) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
            )
        }
        composable(Routes.SCHEDULE) {
            ScheduleRoute(
                onBack = { navController.popBackStack() },
                onOpenSubjects = { navController.navigate(Routes.SUBJECTS) },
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
