package cc.xdan.materialtv.ui

import cc.xdan.materialtv.input.TvNav

/**
 * Pure Back-press decision helper (never exits the launcher).
 * - If an overlay is open: closes it.
 * - Else if content is focused: focuses the top bar.
 * - Else if on top bar of any tab: goes to Home and focuses Spotlight (or shelf 0).
 */
internal data class BackResult(
    val closeOverlay: Boolean = false,
    val barFocus: Boolean,
    val tabOrdinal: Int,
    val row: Int,
    val spotIdx: Int,
)

internal fun computeBack(
    hasOverlay: Boolean,
    barFocus: Boolean,
    tabOrdinal: Int,
    hasSpotlight: Boolean,
    currentRow: Int,
    currentSpotIdx: Int,
): BackResult {
    if (hasOverlay) return BackResult(closeOverlay = true, barFocus = barFocus, tabOrdinal = tabOrdinal, row = currentRow, spotIdx = currentSpotIdx)
    if (!barFocus) return BackResult(barFocus = true, tabOrdinal = tabOrdinal, row = currentRow, spotIdx = currentSpotIdx)
    val topRow = if (hasSpotlight) -1 else 0
    return BackResult(barFocus = false, tabOrdinal = 0, row = topRow, spotIdx = 0)
}

/**
 * Pure D-pad state transition for the Apps tab (filter chip bar + app grid).
 * Kept framework-free so category navigation can be unit-tested cleanly on the JVM.
 */
internal data class AppsNavState(
    val barFocus: Boolean,
    val filterRowFocus: Boolean,
    val filterIdx: Int,
    val filterFocusIdx: Int,
    val gridIdx: Int,
    val activateApp: Boolean = false,
    val openAppActions: Boolean = false,
)

internal fun stepAppsNav(
    nav: TvNav,
    filterRowFocus: Boolean,
    filterIdx: Int,
    filterFocusIdx: Int,
    filterCount: Int,
    gridIdx: Int,
    gridCols: Int,
    appCount: Int,
): AppsNavState {
    val safeFilterCount = filterCount.coerceAtLeast(1)
    val safeCols = gridCols.coerceAtLeast(1)
    val safeFilterIdx = filterIdx.coerceIn(0, safeFilterCount - 1)
    val safeFilterFocusIdx = filterFocusIdx.coerceIn(0, safeFilterCount - 1)
    val safeGridIdx = if (appCount > 0) gridIdx.coerceIn(0, appCount - 1) else 0

    // If the current category has no apps, keep D-pad focus in the filter row so the user is never stranded.
    if (filterRowFocus || appCount == 0) {
        return when (nav) {
            TvNav.UP -> AppsNavState(
                barFocus = true,
                filterRowFocus = false,
                filterIdx = safeFilterIdx,
                filterFocusIdx = safeFilterFocusIdx,
                gridIdx = safeGridIdx,
            )
            TvNav.DOWN -> AppsNavState(
                barFocus = false,
                filterRowFocus = appCount == 0,
                filterIdx = safeFilterIdx,
                filterFocusIdx = safeFilterFocusIdx,
                gridIdx = 0,
            )
            TvNav.LEFT -> AppsNavState(
                barFocus = false,
                filterRowFocus = true,
                filterIdx = safeFilterIdx,
                filterFocusIdx = (safeFilterFocusIdx - 1).coerceAtLeast(0),
                gridIdx = safeGridIdx,
            )
            TvNav.RIGHT -> AppsNavState(
                barFocus = false,
                filterRowFocus = true,
                filterIdx = safeFilterIdx,
                filterFocusIdx = (safeFilterFocusIdx + 1).coerceAtMost(safeFilterCount - 1),
                gridIdx = safeGridIdx,
            )
            TvNav.CONFIRM -> AppsNavState(
                barFocus = false,
                filterRowFocus = true,
                filterIdx = safeFilterFocusIdx,
                filterFocusIdx = safeFilterFocusIdx,
                gridIdx = 0,
            )
            TvNav.PREV_PAGE -> {
                val next = (safeFilterIdx - 1 + safeFilterCount) % safeFilterCount
                AppsNavState(false, appCount == 0, next, next, 0)
            }
            TvNav.NEXT_PAGE -> {
                val next = (safeFilterIdx + 1) % safeFilterCount
                AppsNavState(false, appCount == 0, next, next, 0)
            }
            else -> AppsNavState(false, true, safeFilterIdx, safeFilterFocusIdx, safeGridIdx)
        }
    }

    return when (nav) {
        TvNav.LEFT -> AppsNavState(false, false, safeFilterIdx, safeFilterFocusIdx, (safeGridIdx - 1).coerceAtLeast(0))
        TvNav.RIGHT -> AppsNavState(false, false, safeFilterIdx, safeFilterFocusIdx, (safeGridIdx + 1).coerceAtMost(appCount - 1))
        TvNav.UP -> if (safeGridIdx < safeCols) {
            AppsNavState(false, true, safeFilterIdx, safeFilterIdx, safeGridIdx)
        } else {
            AppsNavState(false, false, safeFilterIdx, safeFilterFocusIdx, (safeGridIdx - safeCols).coerceAtLeast(0))
        }
        TvNav.DOWN -> AppsNavState(false, false, safeFilterIdx, safeFilterFocusIdx, (safeGridIdx + safeCols).coerceAtMost(appCount - 1))
        TvNav.PREV_PAGE -> {
            val next = (safeFilterIdx - 1 + safeFilterCount) % safeFilterCount
            AppsNavState(false, false, next, next, 0)
        }
        TvNav.NEXT_PAGE -> {
            val next = (safeFilterIdx + 1) % safeFilterCount
            AppsNavState(false, false, next, next, 0)
        }
        TvNav.CONFIRM -> AppsNavState(false, false, safeFilterIdx, safeFilterFocusIdx, safeGridIdx, activateApp = true)
        TvNav.LONG_CONFIRM -> AppsNavState(false, false, safeFilterIdx, safeFilterFocusIdx, safeGridIdx, openAppActions = true)
        else -> AppsNavState(false, false, safeFilterIdx, safeFilterFocusIdx, safeGridIdx)
    }
}
