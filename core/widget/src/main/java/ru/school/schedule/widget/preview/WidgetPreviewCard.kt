package ru.school.schedule.widget.preview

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
import androidx.compose.ui.graphics.Color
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
import ru.school.schedule.domain.widget.WidgetShape
import ru.school.schedule.domain.widget.WidgetState
import ru.school.schedule.domain.widget.WidgetUiModel

/**
 * Compose preview of the widget. Used by the per-instance config activity and by
 * the in-app widget gallery.
 */
@Composable
fun WidgetPreviewCard(
    model: WidgetUiModel,
    profile: WidgetProfile,
    colors: WidgetColors,
    modifier: Modifier = Modifier,
    height: Dp = 190.dp,
    timeFormat: TimeFormat = TimeFormat.MINUTES,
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
            when (model.state) {
                WidgetState.LESSON,
                WidgetState.BREAK,
                WidgetState.BEFORE_FIRST,
                -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (model.subjectIcon.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(accent).copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(model.subjectIcon, fontSize = 16.sp)
                            }
                            Spacer(Modifier.width(8.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = model.subjectTitle,
                                color = content,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (model.room.isNotBlank()) {
                                Text(
                                    text = "каб. ${model.room}",
                                    color = muted,
                                    fontSize = 10.sp,
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (timeFormat == TimeFormat.MM_SS && model.secondsLeft > 0) {
                                    formatMmSs(model.secondsLeft)
                                } else {
                                    model.countdownValue
                                },
                                color = accentColor,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            if (model.countdownLabel.isNotBlank()) {
                                Text(
                                    text = model.countdownLabel,
                                    color = muted,
                                    fontSize = 9.sp,
                                )
                            }
                        }
                    }
                    if (profile.content.showProgress && model.state == WidgetState.LESSON) {
                        Spacer(Modifier.height(8.dp))
                        if (profile.progress.style == ProgressStyle.BAR ||
                            profile.progress.style == ProgressStyle.RING
                        ) {
                            LinearProgressIndicator(
                                progress = { model.progress.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp),
                                color = Color(accent),
                                trackColor = muted.copy(alpha = 0.25f),
                            )
                        }
                    }
                    if (model.hasNext) {
                        Spacer(Modifier.height(8.dp))
                        Row {
                            Text(
                                text = model.nextPrefix,
                                color = muted,
                                fontSize = 10.sp,
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = model.nextTitle,
                                color = content,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    val rowsCount = ((height.value - 120f) / 30f).toInt().coerceIn(0, 4)
                    if (profile.content.showLessonList && rowsCount > 0) {
                        Spacer(Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            model.rows.take(rowsCount).forEach { row ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = row.number.toString(),
                                        color = if (row.isCurrent) accentColor else muted,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = row.title,
                                        color = if (row.isCancelled) muted else content,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (profile.content.showRooms && row.room.isNotBlank()) {
                                        Text(row.room, color = muted, fontSize = 9.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (model.subjectIcon.isNotBlank()) {
                            Text(model.subjectIcon, fontSize = 24.sp)
                            Spacer(Modifier.height(4.dp))
                        }
                        Text(
                            text = if (model.subjectTitle.isNotBlank()) {
                                model.subjectTitle
                            } else {
                                model.headerTop
                            },
                            color = content,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        if (model.message.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = model.message,
                                color = muted,
                                fontSize = 10.sp,
                                maxLines = 2,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatMmSs(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0)
    return "%02d:%02d".format(safe / 60, safe % 60)
}
