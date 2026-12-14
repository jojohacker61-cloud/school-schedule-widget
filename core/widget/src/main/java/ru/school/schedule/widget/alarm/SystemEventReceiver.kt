package ru.school.schedule.widget.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ru.school.schedule.widget.WidgetRefresh

/**
 * Keeps widgets and alarms correct after reboot, manual clock changes,
 * timezone travel, date rollover and app updates.
 */
class SystemEventReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                WidgetRefresh.refreshAll(appContext)
            } catch (error: Throwable) {
                Log.e("SystemEventReceiver", "Refresh after ${intent.action} failed", error)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
