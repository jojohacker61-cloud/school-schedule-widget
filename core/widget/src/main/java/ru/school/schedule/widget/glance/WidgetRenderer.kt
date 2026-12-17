package ru.school.schedule.widget.glance

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import ru.school.schedule.designsystem.theme.WidgetColors
import ru.school.schedule.domain.model.TimeFormat
import ru.school.schedule.domain.widget.BackgroundStyle
import ru.school.schedule.domain.widget.ProgressStyle
import ru.school.schedule.domain.widget.WidgetFont
import ru.school.schedule.domain.widget.WidgetProfile
import ru.school.schedule.domain.widget.WidgetRow
import ru.school.schedule.domain.widget.WidgetShape
import ru.school.schedule.domain.widget.WidgetState
import ru.school.schedule.domain.widget.WidgetUiModel
import ru.school.schedule.widget.R
import ru.school.schedule.widget.WidgetLayoutClass
import ru.school.schedule.widget.WidgetSizes
import kotlin.math.roundToInt

/**
 * Glance has an overload [ColorProvider] taking a `@ColorRes Int`, which is chosen by Kotlin
 * when an ARGB `Int` is passed. The launcher then tries to resolve the colour value as a
 * resource id and the widget fails with «Can't load widget». Always wrap ARGB values in [Color].
 */
private fun fixedColor(argb: Int): ColorProvider = ColorProvider(Color(argb))

private fun Int.withAlpha(percent: Int): Int {
    val alpha = (percent.coerceIn(0, 100) * 255) / 100
    return (this and 0x00FFFFFF) or (alpha shl 24)
}

private fun Int.isLight(): Boolean {
    val luminance = (
        (this shr 16 and 0xFF) * 0.299 +
            (this shr 8 and 0xFF) * 0.587 +
            (this and 0xFF) * 0.114
        ) / 255.0
    return luminance > 0.55
}

@Composable
fun WidgetContent(
    model: WidgetUiModel,
    profile: WidgetProfile,
    colors: WidgetColors,
    timeFormat: TimeFormat,
) {
    val context = LocalContext.current
    val size = LocalSize.current
    val layout = WidgetSizes.layoutClassFor(size.width.value, size.height.value)
    val radius = when (profile.background.shape) {
        WidgetShape.NONE -> 0.dp
        WidgetShape.CAPSULE -> 48.dp
        WidgetShape.SQUIRCLE -> profile.background.cornerRadiusDp.dp
        WidgetShape.ROUNDED_RECT -> (profile.background.cornerRadiusDp * 0.7f).dp
    }

    val background = when (profile.background.style) {
        BackgroundStyle.THEME_SURFACE -> colors.surface
        BackgroundStyle.SOLID -> (profile.background.colorArgb ?: colors.primary)
            .withAlpha(profile.background.alphaPercent)
        BackgroundStyle.TRANSPARENT -> colors.surface.withAlpha(profile.background.alphaPercent)
    }
    val onBackground = when (profile.background.style) {
        BackgroundStyle.SOLID -> if (background.isLight()) 0xFF111111.toInt() else 0xFFFFFFFF.toInt()
        else -> colors.onSurface
    }
    val accent = profile.accentArgb ?: colors.primary
    val muted = onBackground.withAlpha(72)

    val launchComponent: ComponentName? = remember(context) {
        context.packageManager.getLaunchIntentForPackage(context.packageName)?.component
    }

    var root = GlanceModifier
        .fillMaxSize()
        .background(Color(background))
        .cornerRadius(radius)
        .padding(profile.background.paddingDp.dp)
    if (launchComponent != null) {
        root = root.clickable(actionStartActivity(launchComponent))
    }

    Box(modifier = root) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            HeaderRow(model, accent, muted, layout)
            Spacer(GlanceModifier.height(6.dp))
            when (model.state) {
                WidgetState.LESSON,
                WidgetState.BREAK,
                WidgetState.BEFORE_FIRST,
                -> ActiveContent(
                    model = model,
                    profile = profile,
                    colors = colors,
                    timeFormat = timeFormat,
                    accent = accent,
                    contentColor = onBackground,
                    muted = muted,
                    layout = layout,
                    size = size,
                )

                WidgetState.FINISHED,
                WidgetState.WEEKEND,
                WidgetState.NO_DATA,
                -> IdleContent(
                    model = model,
                    contentColor = onBackground,
                    muted = muted,
                    accent = accent,
                    compact = layout == WidgetLayoutClass.COMPACT,
                )
            }
        }
    }
}

@Composable
private fun HeaderRow(
    model: WidgetUiModel,
    accent: Int,
    muted: Int,
    layout: WidgetLayoutClass,
) {
    val compact = layout == WidgetLayoutClass.COMPACT
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        Box(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = model.headerTop,
                style = TextStyle(
                    color = fixedColor(muted),
                    fontSize = if (compact) 11.sp else 12.sp,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
            )
        }
        if (model.headerAccent.isNotBlank()) {
            Box(
                modifier = GlanceModifier
                    .background(Color(accent.withAlpha(24)))
                    .cornerRadius(50.dp)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = model.headerAccent,
                    style = TextStyle(
                        color = fixedColor(accent),
                        fontSize = if (compact) 9.sp else 10.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ActiveContent(
    model: WidgetUiModel,
    profile: WidgetProfile,
    colors: WidgetColors,
    timeFormat: TimeFormat,
    accent: Int,
    contentColor: Int,
    muted: Int,
    layout: WidgetLayoutClass,
    size: DpSize,
) {
    val compact = layout == WidgetLayoutClass.COMPACT
    val scale = profile.text.scalePercent / 100f
    val titleSize = when (layout) {
        WidgetLayoutClass.COMPACT -> 18f
        WidgetLayoutClass.SHORT_WIDE -> 18f
        WidgetLayoutClass.MEDIUM -> 20f
        WidgetLayoutClass.MEDIUM_WIDE -> 20f
        WidgetLayoutClass.TALL -> 22f
        WidgetLayoutClass.LARGE -> 24f
    } * scale

    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        if (model.subjectIcon.isNotBlank()) {
            Box(
                modifier = GlanceModifier
                    .size(if (compact) 30.dp else 38.dp)
                    .background(Color(accent.withAlpha(24)))
                    .cornerRadius(12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = model.subjectIcon,
                    style = TextStyle(fontSize = if (compact) 15.sp else 19.sp),
                )
            }
            Spacer(GlanceModifier.width(8.dp))
        }
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = model.subjectTitle,
                style = TextStyle(
                    color = fixedColor(contentColor),
                    fontSize = titleSize.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = profile.text.font.toGlanceFamily(),
                ),
                maxLines = if (compact) 2 else 1,
            )
            if (profile.content.showRooms && model.room.isNotBlank()) {
                Text(
                    text = "каб. ${model.room}",
                    style = TextStyle(
                        color = fixedColor(muted),
                        fontSize = (if (compact) 10f else 11f).sp,
                    ),
                    maxLines = 1,
                )
            }
            if (profile.content.showTeacher && model.teacher.isNotBlank()) {
                Text(
                    text = model.teacher,
                    style = TextStyle(color = fixedColor(muted), fontSize = 10.sp),
                    maxLines = 1,
                )
            }
        }
        Spacer(GlanceModifier.width(6.dp))
        Countdown(
            model = model,
            timeFormat = timeFormat,
            accent = accent,
            muted = muted,
            compact = compact,
        )
    }

    if (profile.content.showProgress && model.state == WidgetState.LESSON) {
        Spacer(GlanceModifier.height(6.dp))
        ProgressBlock(
            model = model,
            profile = profile,
            accent = accent,
            muted = muted,
        )
    }

    if (profile.content.showNext && model.hasNext && layout != WidgetLayoutClass.COMPACT) {
        Spacer(GlanceModifier.height(6.dp))
        Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
            Text(
                text = model.nextPrefix,
                style = TextStyle(color = fixedColor(muted), fontSize = 11.sp),
            )
            Spacer(GlanceModifier.width(5.dp))
            Text(
                text = model.nextTitle,
                style = TextStyle(
                    color = fixedColor(contentColor),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
            )
        }
    }

    val rows = WidgetSizes.visibleRows(size.height.value, profile.content.showLessonList)
    if (rows > 0 && model.rows.isNotEmpty() && layout != WidgetLayoutClass.SHORT_WIDE) {
        Spacer(GlanceModifier.height(6.dp))
        Column(modifier = GlanceModifier.fillMaxWidth()) {
            model.rows.take(rows).forEach { row ->
                LessonLine(row = row, contentColor = contentColor, muted = muted, accent = accent)
            }
        }
    }
}

@Composable
private fun Countdown(
    model: WidgetUiModel,
    timeFormat: TimeFormat,
    accent: Int,
    muted: Int,
    compact: Boolean,
) {
    val context = LocalContext.current
    if (timeFormat == TimeFormat.MM_SS && model.secondsLeft > 0) {
        Chronometer(
            context = context,
            secondsLeft = model.secondsLeft,
            color = accent,
            sizeSp = if (compact) 18f else 22f,
        )
    } else if (model.countdownValue.isNotBlank()) {
        Column(horizontalAlignment = Alignment.Horizontal.End) {
            Text(
                text = model.countdownValue,
                style = TextStyle(
                    color = fixedColor(accent),
                    fontSize = (if (compact) 20f else 24f).sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
            if (model.countdownLabel.isNotBlank()) {
                Text(
                    text = model.countdownLabel,
                    style = TextStyle(color = fixedColor(muted), fontSize = 9.sp),
                    maxLines = 1,
                )
            }
        }
    }
}

@OptIn(ExperimentalGlanceRemoteViewsApi::class)
@Composable
private fun Chronometer(
    context: Context,
    secondsLeft: Long,
    color: Int,
    sizeSp: Float,
) {
    val remoteViews = remember(context, secondsLeft, color, sizeSp) {
        val base = SystemClock.elapsedRealtime() + secondsLeft.coerceAtLeast(0L) * 1000L
        RemoteViews(context.packageName, R.layout.widget_countdown).apply {
            setChronometerCountDown(R.id.widget_chronometer, true)
            setChronometer(R.id.widget_chronometer, base, "%s", true)
            setTextColor(R.id.widget_chronometer, color)
            setTextViewTextSize(
                R.id.widget_chronometer,
                TypedValue.COMPLEX_UNIT_SP,
                sizeSp,
            )
        }
    }
    AndroidRemoteViews(
        remoteViews = remoteViews,
        modifier = GlanceModifier.height(30.dp),
    )
}

private const val SEGMENT_COUNT = 10
private const val RING_SIZE_DP = 26f

@OptIn(ExperimentalGlanceRemoteViewsApi::class)
@Composable
private fun ProgressBlock(
    model: WidgetUiModel,
    profile: WidgetProfile,
    accent: Int,
    muted: Int,
) {
    val context = LocalContext.current
    val progress = model.progress.coerceIn(0f, 1f)
    val thicknessDp = profile.progress.thicknessDp.coerceIn(2f, 16f)
    val track = muted.withAlpha(30)
    when (profile.progress.style) {
        ProgressStyle.NONE -> Unit
        ProgressStyle.BAR -> LinearProgressIndicator(
            progress = progress,
            modifier = GlanceModifier.fillMaxWidth().height(thicknessDp.dp),
            color = fixedColor(accent),
            backgroundColor = fixedColor(track),
        )

        ProgressStyle.SEGMENTS -> {
            // Glance rows accept at most 10 children, so gaps are drawn by the
            // padding of each weighted segment instead of separate spacers.
            val filled = (progress * SEGMENT_COUNT).toInt()
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                repeat(SEGMENT_COUNT) { index ->
                    Box(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .height(thicknessDp.dp)
                            .padding(horizontal = 1.dp),
                    ) {
                        Box(
                            modifier = GlanceModifier
                                .fillMaxSize()
                                .background(Color(if (index < filled) accent else track))
                                .cornerRadius(2.dp),
                        ) {}
                    }
                }
            }
        }

        ProgressStyle.RING -> {
            val ring = remember(
                context,
                progress,
                accent,
                track,
                thicknessDp,
                profile.progress.showElapsed,
            ) {
                buildRingRemoteViews(
                    context = context,
                    progress = progress,
                    accent = accent,
                    muted = muted,
                    track = track,
                    thicknessDp = thicknessDp,
                    showElapsed = profile.progress.showElapsed,
                )
            }
            AndroidRemoteViews(
                remoteViews = ring,
                modifier = GlanceModifier.height(RING_SIZE_DP.dp),
            )
        }
    }
}

/**
 * Circular progress in Glance has no native primitive. The ring is painted into
 * a small bitmap and shown through a plain RemoteViews layout, which every
 * launcher renders reliably.
 */
private fun buildRingRemoteViews(
    context: Context,
    progress: Float,
    accent: Int,
    muted: Int,
    track: Int,
    thicknessDp: Float,
    showElapsed: Boolean,
): RemoteViews {
    val density = context.resources.displayMetrics.density
    val sizePx = (RING_SIZE_DP * density).roundToInt().coerceAtLeast(16)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val stroke = thicknessDp.coerceIn(2f, 6f).coerceAtMost(RING_SIZE_DP / 3f) * density
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = stroke
        strokeCap = Paint.Cap.ROUND
    }
    val inset = stroke / 2f + 1f
    val bounds = RectF(inset, inset, sizePx - inset, sizePx - inset)
    paint.color = track
    canvas.drawArc(bounds, 0f, 360f, false, paint)
    if (progress > 0f) {
        paint.color = accent
        canvas.drawArc(bounds, -90f, 360f * progress, false, paint)
    }

    return RemoteViews(context.packageName, R.layout.widget_progress_ring).apply {
        setImageViewBitmap(R.id.widget_progress_ring, bitmap)
        setTextViewText(R.id.widget_progress_ring_percent, "${(progress * 100).roundToInt()}%")
        setTextColor(R.id.widget_progress_ring_percent, accent)
        setTextViewText(R.id.widget_progress_ring_elapsed, "прошло")
        setTextColor(R.id.widget_progress_ring_elapsed, muted)
        setViewVisibility(
            R.id.widget_progress_ring_elapsed,
            if (showElapsed) View.VISIBLE else View.GONE,
        )
    }
}

@Composable
private fun LessonLine(
    row: WidgetRow,
    contentColor: Int,
    muted: Int,
    accent: Int,
) {
    Row(
        modifier = GlanceModifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        Text(
            text = row.number.toString(),
            style = TextStyle(
                color = fixedColor(if (row.isCurrent) accent else muted),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
            ),
        )
        Spacer(GlanceModifier.width(6.dp))
        Box(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = if (row.isCancelled) "— ${row.title}" else row.title,
                style = TextStyle(
                    color = fixedColor(
                        if (row.isCancelled) muted else if (row.isCurrent) accent else contentColor,
                    ),
                    fontSize = 11.sp,
                    fontWeight = if (row.isCurrent) FontWeight.Bold else FontWeight.Normal,
                ),
                maxLines = 1,
            )
        }
        if (row.room.isNotBlank()) {
            Text(
                text = row.room,
                style = TextStyle(color = fixedColor(muted), fontSize = 10.sp),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun IdleContent(
    model: WidgetUiModel,
    contentColor: Int,
    muted: Int,
    accent: Int,
    compact: Boolean,
) {
    Column(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.Vertical.CenterVertically,
        horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
    ) {
        if (model.subjectIcon.isNotBlank()) {
            Text(
                text = model.subjectIcon,
                style = TextStyle(fontSize = if (compact) 22.sp else 28.sp),
            )
            Spacer(GlanceModifier.height(4.dp))
        }
        Text(
            text = if (model.subjectTitle.isNotBlank()) model.subjectTitle else model.headerTop,
            style = TextStyle(
                color = fixedColor(contentColor),
                fontSize = (if (compact) 15f else 17f).sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            ),
            maxLines = 2,
        )
        if (model.message.isNotBlank() && !compact) {
            Spacer(GlanceModifier.height(3.dp))
            Text(
                text = model.message,
                style = TextStyle(
                    color = fixedColor(muted),
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center,
                ),
                maxLines = 2,
            )
        }
        if (model.state == WidgetState.FINISHED && model.lastBellText.isNotBlank()) {
            Spacer(GlanceModifier.height(6.dp))
            Box(
                modifier = GlanceModifier
                    .background(Color(accent.withAlpha(22)))
                    .cornerRadius(50.dp)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Text(
                    text = model.lastBellText,
                    style = TextStyle(color = fixedColor(accent), fontSize = 9.sp),
                )
            }
        }
    }
}

private fun WidgetFont.toGlanceFamily(): FontFamily = when (this) {
    WidgetFont.SYSTEM -> FontFamily.SansSerif
    WidgetFont.ROUNDED -> FontFamily.Cursive
    WidgetFont.MONOSPACE -> FontFamily.Monospace
}
