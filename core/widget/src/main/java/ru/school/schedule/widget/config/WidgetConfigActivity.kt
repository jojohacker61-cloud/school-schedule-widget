package ru.school.schedule.widget.config

import android.appwidget.AppWidgetManager
import android.content.res.Configuration
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import ru.school.schedule.designsystem.theme.SchoolScheduleTheme
import ru.school.schedule.widget.R
import ru.school.schedule.widget.WidgetGraph
import ru.school.schedule.widget.WidgetRefresh

/**
 * Launched by the launcher when a widget instance is placed or reconfigured.
 * Persists an independent profile for the `appWidgetId` and returns OK so the
 * host keeps the instance.
 */
class WidgetConfigActivity : ComponentActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private lateinit var viewModelInstance: WidgetConfigViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        )
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        setResult(RESULT_CANCELED)
        enableEdgeToEdge()

        val dependencies = WidgetGraph.from(this)
        val systemDark = (resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

        setContent {
            val configViewModel: WidgetConfigViewModel = viewModel(
                factory = WidgetConfigViewModel.factory(appWidgetId, dependencies, systemDark),
            )
            viewModelInstance = configViewModel
            val state by configViewModel.state.collectAsStateWithLifecycle()

            SchoolScheduleTheme(themeSpec = state.profile.theme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    WidgetConfigScreen(
                        state = state,
                        onUpdate = configViewModel::update,
                        onPreset = configViewModel::applyPreset,
                        onSave = { saveAndFinish() },
                        onApplyAll = { applyToAll() },
                        onCancel = {
                            setResult(RESULT_CANCELED)
                            finish()
                        },
                    )
                }
            }
        }
    }

    private fun saveAndFinish() {
        lifecycleScope.launch {
            viewModelInstance.saveCurrent()
            WidgetRefresh.refreshWidget(this@WidgetConfigActivity, appWidgetId)
            setResult(RESULT_OK)
            finish()
        }
    }

    private fun applyToAll() {
        lifecycleScope.launch {
            viewModelInstance.applyToAll()
            WidgetRefresh.refreshAll(this@WidgetConfigActivity)
            Toast.makeText(
                this@WidgetConfigActivity,
                R.string.widget_config_apply_all_done,
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
}
