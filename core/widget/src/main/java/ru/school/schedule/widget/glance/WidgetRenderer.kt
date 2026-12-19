package ru.school.schedule.widget.glance

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import android.util.TypedValue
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
import ru.school.schedule.domain.widget.WidgetProgressDefaults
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
        when (model.state) {
            WidgetState.LESSON,
            WidgetState.BREAK,
            WidgetState.BEFORE_FIRST,
            -> {
                if (layout == WidgetLayoutClass.COMPACT) {
                    CompactContent(
                        model = model,
                        profile = profile,
                        timeFormat = timeFormat,
                        accent = accent,
                        contentColor = onBackground,
                        muted = muted,
                    )
                } else {
                    ActiveContent(
                        model = model,
                        profile = profile,
                        timeFormat = timeFormat,
                        accent = accent,
                        contentColor = onBackground,
                        muted = muted,
                        layout = layout,
                        size = size,
                    )
                }
            }

            WidgetState.FINISHED,
            WidgetState.WEEKEND,
            WidgetState.NO_DATA,
            -> {
                Column(modifier = GlanceModifier.fillMaxSize()) {
                    HeaderRow(model, accent, muted, layout)
                    Spacer(GlanceModifier.height(6.dp))
                    IdleContent(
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

/**
 * Small (2x2) layout: only the subject, the remaining time in minutes
 * and the progress indicator.
 */
@Composable
private fun CompactContent(
    model: WidgetUiModel,
    profile: WidgetProfile,
    timeFormat: TimeFormat,
    accent: Int,
    contentColor: Int,
    muted: Int,
) {
    val scale = profile.text.scalePercent / 100f
    Column(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.Vertical.CenterVertically,
        horizontalAlignment = Alignment.Horizontal.Start,
    ) {
        Text(
            text = model.subjectTitle,
            style = TextStyle(
                color = fixedColor(contentColor),
                fontSize = (16f * scale).sp,
                fontWeight = FontWeight.Bold,
                fontFamily = profile.text.font.toGlanceFamily(),
            ),
            maxLines = 2,
        )
        Spacer(GlanceModifier.height(2.dp))
        Countdown(
            model = model,
            timeFormat = timeFormat,
            accent = accent,
            muted = muted,
            valueSizeSp = 20f * scale,
            labelSizeSp = 10f,
            chronometerHeightDp = 24f,
        )
        if (profile.content.showProgress && model.state == WidgetState.LESSON) {
            Spacer(GlanceModifier.height(4.dp))
            ProgressBlock(
                model = model,
                profile = profile,
                accent = accent,
                muted = muted,
            )
        }
    }
}

/**
 * Regular layout: subject and room on the left, full lesson list on the right.
 * The current lesson (or the next one when there is no current lesson) is
 * highlighted in the accent colour and slightly larger; the rest are dimmed.
 */
@Composable
private fun ActiveContent(
    model: WidgetUiModel,
    profile: WidgetProfile,
    timeFormat: TimeFormat,
    accent: Int,
    contentColor: Int,
    muted: Int,
    layout: WidgetLayoutClass,
    size: DpSize,
) {
    val scale = profile.text.scalePercent / 100f
    val titleSize = when (layout) {
        WidgetLayoutClass.SHORT_WIDE -> 19f
        WidgetLayoutClass.MEDIUM -> 15f
        WidgetLayoutClass.MEDIUM_WIDE -> 20f
        WidgetLayoutClass.TALL -> 22f
        WidgetLayoutClass.LARGE -> 24f
        WidgetLayoutClass.COMPACT -> 16f
    } * scale
    val countdownSize = when (layout) {
        WidgetLayoutClass.SHORT_WIDE -> 22f
        WidgetLayoutClass.MEDIUM -> 19f
        WidgetLayoutClass.MEDIUM_WIDE -> 23f
        WidgetLayoutClass.TALL -> 25f
        WidgetLayoutClass.LARGE -> 27f
        WidgetLayoutClass.COMPACT -> 20f
    } * scale
    val rowScale = if (layout == WidgetLayoutClass.MEDIUM) 0.9f else 1f
    val rows = model.visibleRows(
        WidgetSizes.visibleRows(
            heightDp = size.height.value,
            showList = profile.content.showLessonList,
            paddingDp = profile.background.paddingDp,
        ),
    )

    val gapDp = 10f
    val availableWidth = (
        size.width.value - profile.background.paddingDp * 2f - gapDp
        ).coerceAtLeast(0f)
    val leftWidth = availableWidth * 0.44f

    Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.Vertical.Top,
    ) {
        Column(modifier = GlanceModifier.width(leftWidth.dp)) {
            if (model.headerAccent.isNotBlank()) {
                Text(
                    text = model.headerAccent,
                    style = TextStyle(
                        color = fixedColor(accent),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
                Spacer(GlanceModifier.height(1.dp))
            }
            Text(
                text = model.subjectTitle,
                style = TextStyle(
                    color = fixedColor(contentColor),
                    fontSize = titleSize.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = profile.text.font.toGlanceFamily(),
                ),
                maxLines = 2,
            )
            if (profile.content.showRooms && model.room.isNotBlank()) {
                Text(
                    text = "каб. ${model.room}",
                    style = TextStyle(
                        color = fixedColor(muted),
                        fontSize = 11.sp,
                    ),
                    maxLines = 1,
                )
            }
            if (profile.content.showTeacher && model.teacher.isNotBlank()) {
                Text(
                    text = model.teacher,
                    style = TextStyle(
                        color = fixedColor(muted),
                        fontSize = 10.sp,
                    ),
                    maxLines = 1,
                )
            }
            Spacer(GlanceModifier.height(3.dp))
            Countdown(
                model = model,
                timeFormat = timeFormat,
                accent = accent,
                muted = muted,
                valueSizeSp = countdownSize,
                labelSizeSp = 10f,
                chronometerHeightDp = 28f,
            )
            if (profile.content.showProgress && model.state == WidgetState.LESSON) {
                Spacer(GlanceModifier.height(6.dp))
                ProgressBlock(
                    model = model,
                    profile = profile,
                    accent = accent,
                    muted = muted,
                )
            }
        }
        Spacer(GlanceModifier.width(gapDp.dp))
        Column(modifier = GlanceModifier.defaultWeight()) {
            rows.forEach { row ->
                LessonLine(
                    row = row,
                    highlighted = row.number == model.activeRowNumber,
                    contentColor = contentColor,
                    muted = muted,
                    accent = accent,
                    showNumber = profile.content.showLessonNumber,
                    showRoom = profile.content.showRooms,
                    rowScale = rowScale,
                )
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
    valueSizeSp: Float,
    labelSizeSp: Float,
    chronometerHeightDp: Float,
) {
    val context = LocalContext.current
    if (timeFormat == TimeFormat.MM_SS && model.secondsLeft > 0) {
        Chronometer(
            context = context,
            secondsLeft = model.secondsLeft,
            color = accent,
            sizeSp = valueSizeSp,
            heightDp = chronometerHeightDp,
        )
    } else if (model.countdownValue.isNotBlank()) {
        Row(verticalAlignment = Alignment.Vertical.Bottom) {
            Text(
                text = model.countdownValue,
                style = TextStyle(
                    color = fixedColor(accent),
                    fontSize = valueSizeSp.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
            if (model.countdownLabel.isNotBlank()) {
                Spacer(GlanceModifier.width(3.dp))
                Text(
                    text = model.countdownLabel,
                    style = TextStyle(
                        color = fixedColor(muted),
                        fontSize = labelSizeSp.sp,
                    ),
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
    heightDp: Float,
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
        modifier = GlanceModifier.height(heightDp.dp),
    )
}

private const val SEGMENT_COUNT = 10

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
    val sizeDp = profile.progress.sizeDp.coerceIn(
        WidgetProgressDefaults.MIN_SIZE_DP,
        WidgetProgressDefaults.MAX_SIZE_DP,
    )
    val baseThicknessDp = profile.progress.thicknessDp.coerceIn(2f, 16f)
    // Bars and segments grow together with the ring.
    val thicknessDp = (baseThicknessDp * sizeDp / WidgetProgressDefaults.DEFAULT_SIZE_DP)
        .coerceIn(2f, 24f)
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
                baseThicknessDp,
                sizeDp,
            ) {
                buildRingRemoteViews(
                    context = context,
                    progress = progress,
                    accent = accent,
                    track = track,
                    thicknessDp = baseThicknessDp,
                    ringSizeDp = sizeDp,
                )
            }
            AndroidRemoteViews(
                remoteViews = ring,
                modifier = GlanceModifier.height(sizeDp.dp),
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
    track: Int,
    thicknessDp: Float,
    ringSizeDp: Float,
): RemoteViews {
    val percentInside = ringSizeDp >= WidgetProgressDefaults.INSIDE_PERCENT_FROM_DP
    val displayDensity = context.resources.displayMetrics.density
    val sizePx = (ringSizeDp * displayDensity).roundToInt().coerceAtLeast(16)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
        // Keep the 1:1 pixel size when the ImageView uses wrap_content.
        density = context.resources.displayMetrics.densityDpi
    }
    val canvas = Canvas(bitmap)
    val maxStrokeDp = if (percentInside) {
        (ringSizeDp * 0.16f).coerceIn(6f, 10f)
    } else {
        6f
    }
    val stroke = thicknessDp.coerceIn(2f, maxStrokeDp).coerceAtMost(ringSizeDp / 3f) * displayDensity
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

    val layoutRes = if (percentInside) {
        R.layout.widget_progress_ring_inside
    } else {
        R.layout.widget_progress_ring
    }
    return RemoteViews(context.packageName, layoutRes).apply {
        setImageViewBitmap(R.id.widget_progress_ring, bitmap)
        setTextViewText(R.id.widget_progress_ring_percent, "${(progress * 100).roundToInt()}%")
        setTextColor(R.id.widget_progress_ring_percent, accent)
        if (percentInside) {
            val percentSizeSp = (ringSizeDp * 0.24f).coerceIn(9f, 15f)
            setTextViewTextSize(
                R.id.widget_progress_ring_percent,
                TypedValue.COMPLEX_UNIT_SP,
                percentSizeSp,
            )
        }
    }
}

@Composable
private fun LessonLine(
    row: WidgetRow,
    highlighted: Boolean,
    contentColor: Int,
    muted: Int,
    accent: Int,
    showNumber: Boolean,
    showRoom: Boolean,
    rowScale: Float = 1f,
) {
    val dimmedContent = contentColor.withAlpha(62)
    val dimmedMuted = muted.withAlpha(58)
    val titleSize = (if (highlighted) 14f else 11f) * rowScale
    val numberSize = (if (highlighted) 11f else 9f) * rowScale
    val roomSize = (if (highlighted) 10f else 9f) * rowScale
    Row(
        modifier = GlanceModifier.fillMaxWidth().padding(vertical = 1.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        if (showNumber) {
            Text(
                text = row.number.toString(),
                style = TextStyle(
                    color = fixedColor(if (highlighted) accent else dimmedMuted),
                    fontSize = numberSize.sp,
                    fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
                ),
                maxLines = 1,
            )
            Spacer(GlanceModifier.width(if (highlighted) 5.dp else 4.dp))
        }
        Box(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = if (row.isCancelled) "— ${row.title}" else row.title,
                style = TextStyle(
                    color = fixedColor(
                        when {
                            highlighted -> accent
                            row.isCancelled -> dimmedMuted
                            else -> dimmedContent
                        },
                    ),
                    fontSize = titleSize.sp,
                    fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Normal,
                ),
                maxLines = 1,
            )
        }
        if (showRoom && row.room.isNotBlank()) {
            Spacer(GlanceModifier.width(4.dp))
            Text(
                text = row.room,
                style = TextStyle(
                    color = fixedColor(if (highlighted) accent else dimmedMuted),
                    fontSize = roomSize.sp,
                    fontWeight = if (highlighted) FontWeight.Medium else FontWeight.Normal,
                ),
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
