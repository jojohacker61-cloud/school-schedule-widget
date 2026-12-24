package ru.school.schedule.widget.config

import android.appwidget.AppWidgetManager
import android.os.Bundle
import android.util.Log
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

        setContent {
            val configViewModel: WidgetConfigViewModel = viewModel(
                factory = WidgetConfigViewModel.factory(appWidgetId, dependencies),
            )
            viewModelInstance = configViewModel
            val state by configViewModel.state.collectAsStateWithLifecycle()

            // The config screen keeps the app theme; palette changes affect only
            // the widget preview.
            SchoolScheduleTheme(themeSpec = state.settings.theme) {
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
            val saved = runCatching { viewModelInstance.saveCurrent() }
                .onFailure { Log.e(TAG, "saving widget profile failed", it) }
                .isSuccess
            if (!saved) {
                Toast.makeText(
                    this@WidgetConfigActivity,
                    R.string.widget_config_save_failed,
                    Toast.LENGTH_SHORT,
                ).show()
                return@launch
            }
            // The launcher only accepts the instance after RESULT_OK, so the
            // refresh has to be queued before that and run in an app-wide scope.
            Toast.makeText(
                applicationContext,
                R.string.widget_config_saved,
                Toast.LENGTH_SHORT,
            ).show()
            WidgetRefresh.requestWidgetRefresh(applicationContext, appWidgetId)
            setResult(RESULT_OK)
            finish()
        }
    }

    private fun applyToAll() {
        lifecycleScope.launch {
            val applied = runCatching {
                viewModelInstance.applyToAll()
                WidgetRefresh.refreshAll(this@WidgetConfigActivity)
            }.onFailure { Log.e(TAG, "applying theme to all widgets failed", it) }.isSuccess
            Toast.makeText(
                this@WidgetConfigActivity,
                if (applied) R.string.widget_config_apply_all_done else R.string.widget_config_save_failed,
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    private companion object {
        const val TAG = "WidgetConfigActivity"
    }
}
