package ru.school.schedule.feature.settings

import android.Manifest
import android.app.AlarmManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import ru.school.schedule.designsystem.component.Dimens
import ru.school.schedule.designsystem.component.LabelPill

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HyperOsScreen(
    onboardingCompleted: Boolean,
    onComplete: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }

    val notificationsGranted = remember(tick) { notificationsGranted(context) }
    val exactAlarmsAllowed = remember(tick) { exactAlarmsAllowed(context) }
    val batteryUnrestricted = remember(tick) { batteryUnrestricted(context) }

    var showAutostartHint by remember { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { tick++ }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("HyperOS") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.screenPadding, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "HyperOS и MIUI агрессивно останавливают фоновые приложения. " +
                    "Чтобы виджет всегда показывал актуальный урок и звонок, разрешите " +
                    "автозапуск и снимите ограничения батареи.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            SettingsSection(title = "Состояние разрешений") {
                StatusRow(
                    title = "Уведомления",
                    granted = notificationsGranted,
                    action = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            openAppSettings(context)
                        }
                    },
                )
                StatusRow(
                    title = "Точные будильники",
                    granted = exactAlarmsAllowed,
                    action = { openExactAlarmSettings(context) },
                )
                StatusRow(
                    title = "Батарея без ограничений",
                    granted = batteryUnrestricted,
                    action = { openBatterySettings(context) },
                )
            }

            SettingsSection(title = "Пошагово") {
                StepCard(
                    number = 1,
                    title = "Автозапуск",
                    text = "Настройки → Приложения → Приложения → Школьное расписание → " +
                        "Автозапуск. Включите переключатель.",
                    actionLabel = "Открыть автозапуск",
                    onAction = {
                        val opened = openAutostart(context)
                        showAutostartHint = !opened
                    },
                )
                StepCard(
                    number = 2,
                    title = "Энергосбережение",
                    text = "Настройки → Приложения → Школьное расписание → " +
                        "Энергосбережение → «Без ограничений».",
                    actionLabel = "Настройки батареи",
                    onAction = { openBatterySettings(context) },
                )
                StepCard(
                    number = 3,
                    title = "Точные будильники",
                    text = "Разрешите «Будильники и напоминания», иначе границы уроков " +
                        "могут обновляться с задержкой.",
                    actionLabel = "Разрешить",
                    onAction = { openExactAlarmSettings(context) },
                )
                StepCard(
                    number = 4,
                    title = "Виджет",
                    text = "Добавьте виджет через приложение. Каждый виджет настраивается " +
                        "отдельно: палитра, фон, форма, содержимое.",
                    actionLabel = null,
                    onAction = {},
                )
                if (showAutostartHint) {
                    Text(
                        text = "Автозапуск не открылся автоматически. Откройте настройки " +
                            "приложения и найдите раздел «Автозапуск» вручную.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }

            SettingsSection(title = "Версии HyperOS") {
                SettingsCard {
                    HyperOsRow("HyperOS 2", "Приложения → Автозапуск → разрешить")
                    HyperOsRow("HyperOS 3", "Приложения → Автозапуск + Батарея → Без ограничений")
                    HyperOsRow(
                        "HyperOS 4",
                        "Приложения → Автозапуск + Батарея → Без ограничений + " +
                            "Будильники и напоминания",
                    )
                }
                Text(
                    text = "Отсчёт на виджете использует системный Chronometer и идёт без " +
                        "будильников. Будильники нужны только для смены урока, перемены и " +
                        "состояния «уроки закончились».",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Button(
                onClick = onComplete,
                modifier = Modifier.fillMaxWidth(),
                enabled = !onboardingCompleted,
            ) {
                Text(
                    if (onboardingCompleted) {
                        "Настройка завершена"
                    } else {
                        "Я всё проверил"
                    },
                )
            }

            OutlinedButton(
                onClick = { openAppSettings(context) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Открыть настройки приложения")
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun StatusRow(
    title: String,
    granted: Boolean,
    action: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        LabelPill(
            text = if (granted) "разрешено" else "нет",
            container = if (granted) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.errorContainer
            },
            content = if (granted) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onErrorContainer
            },
        )
        Spacer(Modifier.width(8.dp))
        OutlinedButton(onClick = action, enabled = !granted) {
            Text(if (granted) "Готово" else "Разрешить")
        }
    }
}

@Composable
private fun StepCard(
    number: Int,
    title: String,
    text: String,
    actionLabel: String?,
    onAction: () -> Unit,
) {
    SettingsCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = number.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (actionLabel != null) {
            OutlinedButton(onClick = onAction, modifier = Modifier.fillMaxWidth()) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
private fun HyperOsRow(version: String, steps: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = version,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(96.dp),
        )
        Text(text = steps, style = MaterialTheme.typography.bodySmall)
    }
}

private fun notificationsGranted(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
    return ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
    ) == PackageManager.PERMISSION_GRANTED
}

private fun exactAlarmsAllowed(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
    return context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
}

private fun batteryUnrestricted(context: Context): Boolean {
    val power = context.getSystemService(PowerManager::class.java)
    return power.isIgnoringBatteryOptimizations(context.packageName)
}

private fun openAppSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.parse("package:${context.packageName}"),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        // Some launchers do not expose the app details screen.
    }
}

private fun openBatterySettings(context: Context) {
    val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
        .onFailure { openAppSettings(context) }
}

private fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        openAppSettings(context)
        return
    }
    val intent = Intent(
        Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
        Uri.parse("package:${context.packageName}"),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
        .onFailure { openAppSettings(context) }
}

private fun openAutostart(context: Context): Boolean {
    val candidates = listOf(
        ComponentName(
            "com.miui.securitycenter",
            "com.miui.permcenter.autostart.AutoStartManagementActivity",
        ),
        ComponentName(
            "com.miui.securitycenter",
            "com.miui.powercenter.PowerSettings",
        ),
        ComponentName(
            "com.huawei.systemmanager",
            "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity",
        ),
    )
    for (component in candidates) {
        val intent = Intent().apply {
            this.component = component
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val resolved = runCatching { context.startActivity(intent) }
        if (resolved.isSuccess) return true
    }
    return false
}
