package ru.school.schedule.widget.preview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.school.schedule.designsystem.theme.WidgetColors
import ru.school.schedule.domain.model.TimeFormat
import ru.school.schedule.domain.widget.BackgroundStyle
import ru.school.schedule.domain.widget.ProgressStyle
import ru.school.schedule.domain.widget.WidgetProfile
import ru.school.schedule.domain.widget.WidgetProgressDefaults
import ru.school.schedule.domain.widget.WidgetRow
import ru.school.schedule.domain.widget.WidgetShape
import ru.school.schedule.domain.widget.WidgetState
import ru.school.schedule.domain.widget.WidgetUiModel
import kotlin.math.roundToInt

/**
 * Compose preview of the widget. Used by the per-instance config activity and by
 * the in-app widget gallery. Mirrors the Glance layout: subject and room on the
 * left, the lesson list on the right.
 */
@Composable
fun WidgetPreviewCard(
    model: WidgetUiModel,
    profile: WidgetProfile,
    colors: WidgetColors,
    modifier: Modifier = Modifier,
    height: Dp = 190.dp,
    timeFormat: TimeFormat = TimeFormat.MINUTES,
    showContent: Boolean = true,
) {
    val radius = when (profile.background.shape) {
        WidgetShape.NONE -> 0.dp
        WidgetShape.CAPSULE -> 48.dp
        WidgetShape.SQUIRCLE -> profile.background.cornerRadiusDp.dp
        WidgetShape.ROUNDED_RECT -> (profile.background.cornerRadiusDp * 0.7f).dp
    }
    val background = when (profile.background.style) {
        BackgroundStyle.THEME_SURFACE -> colors.surface
        BackgroundStyle.SOLID -> profile.background.colorArgb ?: colors.primary
        BackgroundStyle.TRANSPARENT -> colors.surface
    }
    val content = Color(colors.onSurface)
    val muted = content.copy(alpha = 0.7f)
    val accent = profile.accentArgb ?: colors.primary
    val accentColor = Color(accent)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(radius))
            .background(Color(background))
            .padding(profile.background.paddingDp.dp),
    ) {
        if (showContent) {
            when (model.state) {
                WidgetState.LESSON,
                WidgetState.BREAK,
                WidgetState.BEFORE_FIRST,
                -> ActivePreviewContent(
                    model = model,
                    profile = profile,
                    content = content,
                    muted = muted,
                    accent = accent,
                    accentColor = accentColor,
                    height = height,
                    timeFormat = timeFormat,
                )

                else -> IdlePreviewContent(
                    model = model,
                    content = content,
                    muted = muted,
                    accent = accent,
                    accentColor = accentColor,
                )
            }
        }
    }
}

@Composable
private fun ActivePreviewContent(
    model: WidgetUiModel,
    profile: WidgetProfile,
    content: Color,
    muted: Color,
    accent: Int,
    accentColor: Color,
    height: Dp,
    timeFormat: TimeFormat,
) {
    val scale = profile.text.scalePercent / 100f
    Row(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.weight(0.44f)) {
            if (model.headerAccent.isNotBlank()) {
                Text(
                    text = model.headerAccent,
                    color = accentColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
            Text(
                text = model.subjectTitle,
                color = content,
                fontSize = (19f * scale).sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (profile.content.showRooms && model.room.isNotBlank()) {
                Text(
                    text = "каб. ${model.room}",
                    color = muted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (profile.content.showTeacher && model.teacher.isNotBlank()) {
                Text(
                    text = model.teacher,
                    color = muted,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(4.dp))
            PreviewCountdown(
                model = model,
                timeFormat = timeFormat,
                accentColor = accentColor,
                muted = muted,
                valueSizeSp = 21f * scale,
            )
            if (profile.content.showProgress && model.state == WidgetState.LESSON) {
                Spacer(Modifier.height(6.dp))
                WidgetProgressPreview(
                    progress = model.progress.coerceIn(0f, 1f),
                    profile = profile,
                    accent = accent,
                    muted = muted,
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(0.56f)) {
            if (profile.content.showLessonList) {
                val contentHeight = height.value - profile.background.paddingDp * 2f
                val maxRows = (contentHeight / 19f).toInt().coerceAtLeast(1)
                model.visibleRows(maxRows).forEach { row ->
                    PreviewLessonRow(
                        row = row,
                        highlighted = row.number == model.activeRowNumber,
                        content = content,
                        muted = muted,
                        accentColor = accentColor,
                        showNumber = profile.content.showLessonNumber,
                        showRoom = profile.content.showRooms,
                    )
                }
            }
        }
    }
}

@Composable
private fun IdlePreviewContent(
    model: WidgetUiModel,
    content: Color,
    muted: Color,
    accent: Int,
    accentColor: Color,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = model.headerTop,
                color = muted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (model.headerAccent.isNotBlank()) {
                Text(
                    text = model.headerAccent,
                    color = accentColor,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(accent).copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (model.subjectTitle.isNotBlank()) {
                    model.subjectTitle
                } else {
                    model.headerTop
                },
                color = content,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (model.message.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = model.message,
                    color = muted,
                    fontSize = 10.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (model.state == WidgetState.FINISHED && model.lastBellText.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = model.lastBellText,
                    color = accentColor,
                    fontSize = 9.sp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(accent).copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun PreviewCountdown(
    model: WidgetUiModel,
    timeFormat: TimeFormat,
    accentColor: Color,
    muted: Color,
    valueSizeSp: Float,
) {
    val value = if (timeFormat == TimeFormat.MM_SS && model.secondsLeft > 0) {
        formatMmSs(model.secondsLeft)
    } else {
        model.countdownValue
    }
    if (value.isNotBlank()) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                color = accentColor,
                fontSize = valueSizeSp.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            if (model.countdownLabel.isNotBlank()) {
                Spacer(Modifier.width(3.dp))
                Text(
                    text = model.countdownLabel,
                    color = muted,
                    fontSize = 10.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun PreviewLessonRow(
    row: WidgetRow,
    highlighted: Boolean,
    content: Color,
    muted: Color,
    accentColor: Color,
    showNumber: Boolean,
    showRoom: Boolean,
) {
    val dimmedContent = content.copy(alpha = 0.62f)
    val dimmedMuted = muted.copy(alpha = 0.55f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = if (highlighted) 2.dp else 1.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showNumber) {
            Text(
                text = row.number.toString(),
                color = if (highlighted) accentColor else dimmedMuted,
                fontSize = if (highlighted) 12.sp else 9.sp,
                fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
            )
            Spacer(Modifier.width(if (highlighted) 6.dp else 4.dp))
        }
        Text(
            text = if (row.isCancelled) "— ${row.title}" else row.title,
            color = when {
                highlighted -> accentColor
                row.isCancelled -> dimmedMuted
                else -> dimmedContent
            },
            fontSize = if (highlighted) 14.sp else 11.sp,
            fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (showRoom && row.room.isNotBlank()) {
            Spacer(Modifier.width(4.dp))
            Text(
                text = row.room,
                color = if (highlighted) accentColor else dimmedMuted,
                fontSize = if (highlighted) 10.sp else 9.sp,
                fontWeight = if (highlighted) FontWeight.Medium else FontWeight.Normal,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun WidgetProgressPreview(
    progress: Float,
    profile: WidgetProfile,
    accent: Int,
    muted: Color,
) {
    val sizeDp = profile.progress.sizeDp.coerceIn(
        WidgetProgressDefaults.MIN_SIZE_DP,
        WidgetProgressDefaults.MAX_SIZE_DP,
    )
    val baseThickness = profile.progress.thicknessDp.coerceIn(2f, 16f)
    // Bars and segments grow together with the ring.
    val thickness = (baseThickness * sizeDp / WidgetProgressDefaults.DEFAULT_SIZE_DP)
        .coerceIn(2f, 24f)
    val accentColor = Color(accent)
    val trackColor = muted.copy(alpha = 0.3f)
    when (profile.progress.style) {
        ProgressStyle.NONE -> Unit
        ProgressStyle.BAR -> {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(thickness.dp),
                color = accentColor,
                trackColor = trackColor,
            )
        }

        ProgressStyle.SEGMENTS -> {
            val filled = (progress * 10f).toInt()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                repeat(10) { index ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(thickness.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (index < filled) accentColor else trackColor),
                    )
                }
            }
        }

        ProgressStyle.RING -> {
            val ringSize = sizeDp
            val percentInside = ringSize >= WidgetProgressDefaults.INSIDE_PERCENT_FROM_DP
            val maxStroke = if (percentInside) {
                (ringSize * 0.16f).coerceIn(6f, 10f)
            } else {
                6f
            }
            val ringWidth = baseThickness.coerceIn(2f, maxStroke).coerceAtMost(ringSize / 3f).dp
            val percent = "${(progress * 100f).roundToInt()}%"
            if (percentInside) {
                val percentSize = (ringSize * 0.24f).coerceIn(9f, 15f).sp
                Box(
                    modifier = Modifier.size(ringSize.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    RingCanvas(
                        ringSizeDp = ringSize,
                        ringWidth = ringWidth,
                        progress = progress,
                        accentColor = accentColor,
                        trackColor = trackColor,
                    )
                    Text(
                        text = percent,
                        color = accentColor,
                        fontSize = percentSize,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RingCanvas(
                        ringSizeDp = ringSize,
                        ringWidth = ringWidth,
                        progress = progress,
                        accentColor = accentColor,
                        trackColor = trackColor,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = percent,
                        color = accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun RingCanvas(
    ringSizeDp: Float,
    ringWidth: Dp,
    progress: Float,
    accentColor: Color,
    trackColor: Color,
) {
    Canvas(modifier = Modifier.size(ringSizeDp.dp)) {
        val strokePx = ringWidth.toPx()
        val inset = strokePx / 2f
        val arcSize = Size(size.width - strokePx, size.height - strokePx)
        val style = Stroke(width = strokePx, cap = StrokeCap.Round)
        drawArc(
            color = trackColor,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = style,
        )
        if (progress > 0f) {
            drawArc(
                color = accentColor,
                startAngle = -90f,
                sweepAngle = 360f * progress,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = style,
            )
        }
    }
}

private fun formatMmSs(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0)
    return "%02d:%02d".format(safe / 60, safe % 60)
}
