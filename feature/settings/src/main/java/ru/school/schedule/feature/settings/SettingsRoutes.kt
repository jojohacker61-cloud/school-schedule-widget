package ru.school.schedule.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun SettingsRoute(
    appVersion: String,
    onOpenAppearance: () -> Unit,
    onOpenWidgets: () -> Unit,
    onOpenGeneral: () -> Unit,
    onOpenHyperOs: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenAbout: () -> Unit,
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SettingsHomeScreen(
        settings = state.settings,
        widgetCount = state.widgets.size,
        bellCount = state.bells.size,
        appVersion = appVersion,
        onOpenAppearance = onOpenAppearance,
        onOpenWidgets = onOpenWidgets,
        onOpenGeneral = onOpenGeneral,
        onOpenHyperOs = onOpenHyperOs,
        onOpenBackup = onOpenBackup,
        onOpenAbout = onOpenAbout,
        onBack = onBack,
    )
}

@Composable
fun AppearanceRoute(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    AppearanceScreen(
        settings = state.settings,
        onUpdate = viewModel::update,
        onApplyWidgetThemeToAll = { viewModel.applyWidgetThemeToAll(context) },
        onBack = onBack,
    )
}

@Composable
fun GeneralSettingsRoute(
    onOpenBells: () -> Unit,
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    GeneralSettingsScreen(
        settings = state.settings,
        bells = state.bells,
        onUpdate = viewModel::update,
        onOpenBells = onOpenBells,
        onBack = onBack,
    )
}

@Composable
fun HyperOsRoute(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HyperOsScreen(
        onboardingCompleted = state.settings.onboardingCompleted,
        onComplete = viewModel::completeOnboarding,
        onBack = onBack,
    )
}

@Composable
fun BackupRoute(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    BackupScreen(
        onExport = viewModel::exportJson,
        onImport = viewModel::importJson,
        onReset = {
            viewModel.resetAll {
                viewModel.refreshWidgets(context)
            }
        },
        onBack = onBack,
    )
}

@Composable
fun AboutRoute(
    appVersion: String,
    onBack: () -> Unit,
) {
    AboutScreen(appVersion = appVersion, onBack = onBack)
}
