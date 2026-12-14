package ru.school.schedule.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import ru.school.schedule.domain.widget.WidgetSizeMode

/**
 * Responsive breakpoints. Every supported cell count maps to an explicit size,
 * so Glance can rebuild the tree when the user resizes the widget.
 */
object WidgetSizes {

    val CELL_2X2 = DpSize(110.dp, 110.dp)
    val CELL_3X2 = DpSize(180.dp, 110.dp)
    val CELL_4X2 = DpSize(250.dp, 110.dp)
    val CELL_5X2 = DpSize(320.dp, 110.dp)
    val CELL_4X3 = DpSize(250.dp, 180.dp)
    val CELL_4X4 = DpSize(250.dp, 250.dp)
    val CELL_5X4 = DpSize(320.dp, 250.dp)

    val ALL: Set<DpSize> = linkedSetOf(
        CELL_2X2,
        CELL_3X2,
        CELL_4X2,
        CELL_5X2,
        CELL_4X3,
        CELL_4X4,
        CELL_5X4,
    )

    fun sizesFor(mode: WidgetSizeMode): Set<DpSize> = when (mode) {
        WidgetSizeMode.RESPONSIVE -> ALL
        WidgetSizeMode.SMALL -> setOf(CELL_2X2, CELL_3X2)
        WidgetSizeMode.MEDIUM -> setOf(CELL_4X2, CELL_4X3)
        WidgetSizeMode.WIDE -> setOf(CELL_4X2, CELL_5X2)
        WidgetSizeMode.TALL -> setOf(CELL_4X3, CELL_4X4)
        WidgetSizeMode.LARGE -> setOf(CELL_4X4, CELL_5X4)
    }

    fun layoutClassFor(widthDp: Float, heightDp: Float): WidgetLayoutClass = when {
        heightDp < 135f && widthDp >= 220f -> WidgetLayoutClass.SHORT_WIDE
        heightDp < 135f -> WidgetLayoutClass.COMPACT
        heightDp < 195f && widthDp >= 220f -> WidgetLayoutClass.MEDIUM_WIDE
        heightDp < 195f -> WidgetLayoutClass.MEDIUM
        heightDp < 245f -> WidgetLayoutClass.TALL
        else -> WidgetLayoutClass.LARGE
    }

    fun visibleRows(heightDp: Float, showList: Boolean): Int {
        if (!showList) return 0
        val available = heightDp - 128f
        if (available <= 0f) return 0
        return (available / 34f).toInt().coerceIn(0, 8)
    }
}

enum class WidgetLayoutClass {
    COMPACT,
    SHORT_WIDE,
    MEDIUM,
    MEDIUM_WIDE,
    TALL,
    LARGE,
}
