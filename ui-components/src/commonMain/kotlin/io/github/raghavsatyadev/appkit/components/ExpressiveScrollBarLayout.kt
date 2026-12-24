// SPDX-License-Identifier: MIT
// From PixelPlayerOSS (https://github.com/PixelPlayerHQ/PixelPlayer), adapted for AppKit.
// Copyright (c) 2026 Theo Vilardo and PixelPlayerOSS contributors. Used under MIT with their permission.
package io.github.raghavsatyadev.appkit.components

import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridItemInfo
import androidx.compose.foundation.lazy.grid.LazyGridLayoutInfo
import androidx.compose.foundation.lazy.grid.LazyGridState

internal data class ScrollMetrics(
    val progress: Float,
    val totalItemsCount: Int,
    val maxScrollIndex: Int,
    val scrollableHeight: Float
)

private data class VisibleGridLineMetrics(
    val index: Int,
    val offsetPx: Int,
    val sizePx: Int
)

private fun estimateListFallbackStridePx(
    visibleItems: List<LazyListItemInfo>,
    spacingPx: Int
): Float {
    val strideSamples = visibleItems
        .zipWithNext()
        .mapNotNull { (current, next) ->
            (next.offset - current.offset)
                .takeIf { next.index == current.index + 1 && it > 0 }
                ?.toFloat()
        }

    return medianOrNull(strideSamples)
        ?: medianOrNull(visibleItems.map { it.size.toFloat() + spacingPx })
        ?: 1f
}

private fun observeListLayoutMetrics(
    layoutInfo: LazyListLayoutInfo,
    tracker: AxisObservationTracker
) {
    tracker.resetIfNeeded(
        totalItemsCount = layoutInfo.totalItemsCount,
        spacingPx = layoutInfo.mainAxisItemSpacing
    )

    val visibleItems = layoutInfo.visibleItemsInfo
    if (visibleItems.isEmpty()) return

    tracker.observeRepresentativeSample(
        strideSamplePx = estimateListFallbackStridePx(
            visibleItems = visibleItems,
            spacingPx = layoutInfo.mainAxisItemSpacing
        ),
        itemSizeSamplePx = medianOrNull(visibleItems.map { it.size.toFloat() })
    )

    visibleItems.forEach { item ->
        tracker.observeItemSize(index = item.index, sizePx = item.size.toFloat())
    }

    visibleItems
        .zipWithNext()
        .forEach { (current, next) ->
            if (next.index == current.index + 1) {
                tracker.observeStride(
                    index = current.index,
                    stridePx = (next.offset - current.offset).toFloat()
                )
            }
        }

    val lastVisibleItem = visibleItems.last()
    if (lastVisibleItem.index < layoutInfo.totalItemsCount - 1) {
        tracker.observeStride(
            index = lastVisibleItem.index,
            stridePx = (lastVisibleItem.size + layoutInfo.mainAxisItemSpacing).toFloat()
        )
    }
}

private fun buildVisibleGridLines(layoutInfo: LazyGridLayoutInfo): List<VisibleGridLineMetrics> {
    val isVertical =
        layoutInfo.orientation == androidx.compose.foundation.gestures.Orientation.Vertical
    val groupedLines = linkedMapOf<Int, MutableList<LazyGridItemInfo>>()

    layoutInfo.visibleItemsInfo.forEach { item ->
        val lineIndex = if (isVertical) item.row else item.column
        if (lineIndex >= 0) {
            groupedLines.getOrPut(lineIndex) { mutableListOf() }.add(item)
        }
    }

    return groupedLines
        .entries
        .map { (lineIndex, itemsInLine) ->
            VisibleGridLineMetrics(
                index = lineIndex,
                offsetPx = itemsInLine.minOf { if (isVertical) it.offset.y else it.offset.x },
                sizePx = itemsInLine.maxOf { if (isVertical) it.size.height else it.size.width }
            )
        }
        .sortedBy { it.index }
}

private fun estimateGridFallbackStridePx(
    visibleLines: List<VisibleGridLineMetrics>,
    spacingPx: Int
): Float {
    val strideSamples = visibleLines
        .zipWithNext()
        .mapNotNull { (current, next) ->
            (next.offsetPx - current.offsetPx)
                .takeIf { next.index == current.index + 1 && it > 0 }
                ?.toFloat()
        }

    return medianOrNull(strideSamples)
        ?: medianOrNull(visibleLines.map { it.sizePx.toFloat() + spacingPx })
        ?: 1f
}

private fun observeGridLayoutMetrics(
    layoutInfo: LazyGridLayoutInfo,
    tracker: AxisObservationTracker
): List<VisibleGridLineMetrics> {
    tracker.resetIfNeeded(
        totalItemsCount = layoutInfo.totalItemsCount,
        spacingPx = layoutInfo.mainAxisItemSpacing
    )

    val visibleLines = buildVisibleGridLines(layoutInfo)
    if (visibleLines.isEmpty()) return visibleLines

    tracker.observeRepresentativeSample(
        strideSamplePx = estimateGridFallbackStridePx(
            visibleLines = visibleLines,
            spacingPx = layoutInfo.mainAxisItemSpacing
        ),
        itemSizeSamplePx = medianOrNull(visibleLines.map { it.sizePx.toFloat() })
    )

    visibleLines.forEach { line ->
        tracker.observeItemSize(index = line.index, sizePx = line.sizePx.toFloat())
    }

    visibleLines
        .zipWithNext()
        .forEach { (current, next) ->
            if (next.index == current.index + 1) {
                tracker.observeStride(
                    index = current.index,
                    stridePx = (next.offsetPx - current.offsetPx).toFloat()
                )
            }
        }

    val totalLines = ((layoutInfo.totalItemsCount + layoutInfo.maxSpan - 1) / layoutInfo.maxSpan)
        .coerceAtLeast(1)
    val lastVisibleLine = visibleLines.last()
    if (lastVisibleLine.index < totalLines - 1) {
        tracker.observeStride(
            index = lastVisibleLine.index,
            stridePx = (lastVisibleLine.sizePx + layoutInfo.mainAxisItemSpacing).toFloat()
        )
    }

    return visibleLines
}

/**
 * Where the list or grid is now: progress, item count, the last index a thumb drag can reach and
 * the height the thumb travels. Sizes rows the list has not laid out from those it has seen.
 */
internal fun computeScrollMetrics(
    listState: LazyListState?,
    gridState: LazyGridState?,
    listMetricsTracker: AxisObservationTracker,
    gridMetricsTracker: AxisObservationTracker,
    availableHeight: Float,
    handleHeightPx: Float,
): ScrollMetrics {
    val totalItemsCount: Int
    val currentScrollPx: Float
    val totalScrollableContentPx: Float
    val approximateMaxScrollIndex: Int

    if (listState != null) {
        val layoutInfo = listState.layoutInfo
        val visibleItems = layoutInfo.visibleItemsInfo
        totalItemsCount = layoutInfo.totalItemsCount

        if (visibleItems.isEmpty()) {
            return ScrollMetrics(
                progress = 0f,
                totalItemsCount = totalItemsCount,
                maxScrollIndex = 1,
                scrollableHeight = 1f
            )
        }

        observeListLayoutMetrics(layoutInfo, listMetricsTracker)

        val viewportHeightPx =
            (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset).toFloat()
                .coerceAtLeast(1f)
        val itemStridePx = listMetricsTracker.representativeStridePx(
            fallbackStridePx = estimateListFallbackStridePx(
                visibleItems = visibleItems,
                spacingPx = layoutInfo.mainAxisItemSpacing
            )
        )
        val representativeItemSizePx = listMetricsTracker.representativeItemSizePx(
            fallbackItemSizePx = medianOrNull(visibleItems.map { it.size.toFloat() }) ?: 1f
        )
        val estimatedVisibleItems = (viewportHeightPx / itemStridePx).coerceAtLeast(1f)
        val lastItemIndex = (totalItemsCount - 1).coerceAtLeast(0)

        currentScrollPx = (
            listMetricsTracker.distanceBeforeIndex(
                index = listState.firstVisibleItemIndex,
                representativeStridePx = itemStridePx
            ) + listState.firstVisibleItemScrollOffset
            ).coerceAtLeast(0f)
        totalScrollableContentPx = (
            layoutInfo.beforeContentPadding +
                layoutInfo.afterContentPadding
            ).toFloat()
            .plus(
                listMetricsTracker.distanceBeforeIndex(
                    index = lastItemIndex,
                    representativeStridePx = itemStridePx
                ) + listMetricsTracker.itemSizePx(
                    index = lastItemIndex,
                    representativeItemSizePx = representativeItemSizePx
                ) - viewportHeightPx
            )
            .coerceAtLeast(1f)
        approximateMaxScrollIndex =
            (totalItemsCount - estimatedVisibleItems).toInt().coerceAtLeast(1)
    } else if (gridState != null) {
        val layoutInfo = gridState.layoutInfo
        totalItemsCount = layoutInfo.totalItemsCount

        val visibleLines = observeGridLayoutMetrics(layoutInfo, gridMetricsTracker)
        val viewportHeightPx =
            (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset).toFloat()
                .coerceAtLeast(1f)
        val itemsPerRow = layoutInfo.maxSpan.coerceAtLeast(1)
        val totalRows = ((totalItemsCount + itemsPerRow - 1) / itemsPerRow).coerceAtLeast(1)
        val rowStridePx = gridMetricsTracker.representativeStridePx(
            fallbackStridePx = estimateGridFallbackStridePx(
                visibleLines = visibleLines,
                spacingPx = layoutInfo.mainAxisItemSpacing
            )
        )
        val representativeRowSizePx = gridMetricsTracker.representativeItemSizePx(
            fallbackItemSizePx = medianOrNull(visibleLines.map { it.sizePx.toFloat() }) ?: 1f
        )
        val estimatedVisibleRows = (viewportHeightPx / rowStridePx).coerceAtLeast(1f)
        val currentRow = visibleLines.firstOrNull()?.index ?: 0
        val lastRowIndex = (totalRows - 1).coerceAtLeast(0)

        currentScrollPx = (
            gridMetricsTracker.distanceBeforeIndex(
                index = currentRow,
                representativeStridePx = rowStridePx
            ) + gridState.firstVisibleItemScrollOffset
            ).coerceAtLeast(0f)
        totalScrollableContentPx = (
            layoutInfo.beforeContentPadding +
                layoutInfo.afterContentPadding
            ).toFloat()
            .plus(
                gridMetricsTracker.distanceBeforeIndex(
                    index = lastRowIndex,
                    representativeStridePx = rowStridePx
                ) + gridMetricsTracker.itemSizePx(
                    index = lastRowIndex,
                    representativeItemSizePx = representativeRowSizePx
                ) - viewportHeightPx
            )
            .coerceAtLeast(1f)
        approximateMaxScrollIndex =
            (((totalRows - estimatedVisibleRows).toInt().coerceAtLeast(1)) * itemsPerRow)
                .coerceAtMost((totalItemsCount - 1).coerceAtLeast(1))
    } else {
        return ScrollMetrics(
            progress = 0f,
            totalItemsCount = 0,
            maxScrollIndex = 1,
            scrollableHeight = 1f
        )
    }

    if (totalItemsCount == 0) {
        return ScrollMetrics(
            progress = 0f,
            totalItemsCount = 0,
            maxScrollIndex = 1,
            scrollableHeight = 1f
        )
    }

    val forward = listState?.canScrollForward ?: gridState?.canScrollForward ?: false
    val backward = listState?.canScrollBackward ?: gridState?.canScrollBackward ?: false

    val boundedScrollPx = currentScrollPx.coerceIn(0f, totalScrollableContentPx)
    val realProgress = if (!forward && totalItemsCount > 0) {
        1f
    } else if (!backward) {
        0f
    } else {
        (boundedScrollPx / totalScrollableContentPx).coerceIn(0f, 0.999f)
    }

    val scrollableHeight = (availableHeight - handleHeightPx).coerceAtLeast(1f)

    return ScrollMetrics(
        progress = realProgress,
        totalItemsCount = totalItemsCount,
        maxScrollIndex = approximateMaxScrollIndex,
        scrollableHeight = scrollableHeight
    )
}
