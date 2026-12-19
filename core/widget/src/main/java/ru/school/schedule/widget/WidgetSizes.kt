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

    /**
     * Breakpoints are tuned to the sizes launchers actually allocate, where
     * one grid cell is roughly 95–110 dp: a 2×2 widget is about 172×224 dp,
     * 3×2 about 266×224 dp and 4×3 about 360×344 dp.
     */
    fun layoutClassFor(widthDp: Float, heightDp: Float): WidgetLayoutClass = when {
        // 2×2 — the smallest widget, shows only subject and progress.
        widthDp < 210f && heightDp < 295f -> WidgetLayoutClass.COMPACT
        // Two rows high (3×2, 4×2, 5×2).
        heightDp < 295f -> WidgetLayoutClass.SHORT_WIDE
        // Narrow multi-row widgets (2×3 and taller).
        widthDp < 210f -> WidgetLayoutClass.MEDIUM
        // Wide three-row widgets (3×3, 4×3).
        heightDp < 405f -> WidgetLayoutClass.MEDIUM_WIDE
        heightDp < 520f -> WidgetLayoutClass.TALL
        else -> WidgetLayoutClass.LARGE
    }

    fun visibleRows(heightDp: Float, showList: Boolean, paddingDp: Float = 16f): Int {
        if (!showList) return 0
        val available = heightDp - paddingDp * 2f - 2f
        if (available < 20f) return 0
        // One highlighted row is taller than the regular ones.
        val count = 1 + ((available - 21f) / 17f).toInt()
        return count.coerceIn(0, 8)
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
