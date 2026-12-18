package ru.school.schedule.widget.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.school.schedule.designsystem.theme.WidgetColors
import ru.school.schedule.domain.model.TimeFormat
import ru.school.schedule.domain.widget.WidgetPreviewSamples
import ru.school.schedule.domain.widget.WidgetProfile

/**
 * Swipeable widget preview with example states instead of the live schedule.
 */
@Composable
fun WidgetPreviewPager(
    profile: WidgetProfile,
    colors: WidgetColors,
    modifier: Modifier = Modifier,
    height: Dp = 190.dp,
    timeFormat: TimeFormat = TimeFormat.MINUTES,
) {
    val samples = remember(profile, timeFormat) {
        WidgetPreviewSamples.build(profile, timeFormat)
    }
    val pagerState = rememberPagerState(pageCount = { samples.size })

    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth(),
        ) { page ->
            WidgetPreviewCard(
                model = samples[page].model,
                profile = profile,
                colors = colors,
                height = height,
                timeFormat = timeFormat,
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = samples[pagerState.currentPage].title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                samples.forEachIndexed { index, _ ->
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(
                                if (index == pagerState.currentPage) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                            ),
                    )
                }
            }
        }
    }
}
