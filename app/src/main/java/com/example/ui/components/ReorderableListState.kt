package com.example.ui.components

import android.os.SystemClock
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.example.data.moveListItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Stable
class ReorderableListState<T, K : Any>(
    val lazyListState: LazyListState,
    private val keySelector: (T) -> K,
    private val canSwap: (from: T, to: T) -> Boolean,
    private val haptic: HapticFeedback,
    private val coroutineScope: CoroutineScope,
    private val autoScrollEdgePx: Float,
    private val maxAutoScrollSpeedPx: Float,
    private val onReorderCommitted: (List<T>) -> Unit
) {
    var displayItems by mutableStateOf<List<T>>(emptyList())
        private set

    var draggingKey by mutableStateOf<K?>(null)
        private set

    var draggingOffsetY by mutableFloatStateOf(0f)
        private set

    var pendingCommittedKeys by mutableStateOf<List<K>?>(null)
        private set

    private var initialKeysOnDragStart: List<K> = emptyList()
    private var suppressClickUntilMs by mutableLongStateOf(0L)

    fun isClickSuppressed(): Boolean =
        draggingKey != null || SystemClock.uptimeMillis() < suppressClickUntilMs

    fun syncUpstream(items: List<T>) {
        if (draggingKey != null) return
        val incomingKeys = items.map(keySelector)
        val pending = pendingCommittedKeys
        if (pending != null) {
            if (incomingKeys == pending) {
                pendingCommittedKeys = null
                displayItems = items
            }
            return
        }
        displayItems = items
    }

    fun clearPendingAndSync(items: List<T>) {
        pendingCommittedKeys = null
        if (draggingKey == null) {
            displayItems = items
        }
    }

    fun startDrag(key: K) {
        if (draggingKey != null) return
        if (displayItems.none { keySelector(it) == key }) return
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        draggingKey = key
        draggingOffsetY = 0f
        initialKeysOnDragStart = displayItems.map(keySelector)
    }

    fun onDragBy(deltaY: Float) {
        val key = draggingKey ?: return
        draggingOffsetY += deltaY
        checkAndPerformSwap(key)
    }

    fun endDrag(cancelled: Boolean) {
        draggingKey ?: return
        suppressClickUntilMs = SystemClock.uptimeMillis() + 240L
        draggingKey = null
        draggingOffsetY = 0f

        if (cancelled) {
            val byKey = displayItems.associateBy(keySelector)
            val restored = initialKeysOnDragStart.mapNotNull { byKey[it] }
            if (restored.size == displayItems.size) {
                displayItems = restored
            }
            return
        }

        val finalKeys = displayItems.map(keySelector)
        if (finalKeys != initialKeysOnDragStart && finalKeys.isNotEmpty()) {
            pendingCommittedKeys = finalKeys
            onReorderCommitted(displayItems)
        }
    }

    suspend fun performAutoScrollStep() {
        val delta = calculateAutoScrollDelta()
        if (delta == 0f) return
        val consumed = lazyListState.scrollBy(delta)
        if (consumed != 0f) {
            draggingOffsetY += consumed
            draggingKey?.let { checkAndPerformSwap(it) }
        }
    }

    private fun calculateAutoScrollDelta(): Float {
        val key = draggingKey ?: return 0f
        val info = lazyListState.layoutInfo
        val itemInfo = info.visibleItemsInfo.firstOrNull { it.key == key } ?: return 0f
        val viewportStart = info.viewportStartOffset.toFloat()
        val viewportEnd = info.viewportEndOffset.toFloat()
        val itemTop = itemInfo.offset + draggingOffsetY
        val itemBottom = itemTop + itemInfo.size

        return when {
            itemTop < viewportStart + autoScrollEdgePx && lazyListState.canScrollBackward -> {
                val ratio = ((viewportStart + autoScrollEdgePx - itemTop) / autoScrollEdgePx)
                    .coerceIn(0.15f, 1f)
                -maxAutoScrollSpeedPx * ratio
            }

            itemBottom > viewportEnd - autoScrollEdgePx && lazyListState.canScrollForward -> {
                val ratio = ((itemBottom - (viewportEnd - autoScrollEdgePx)) / autoScrollEdgePx)
                    .coerceIn(0.15f, 1f)
                maxAutoScrollSpeedPx * ratio
            }

            else -> 0f
        }
    }

    private fun checkAndPerformSwap(key: K) {
        val currentIndex = displayItems.indexOfFirst { keySelector(it) == key }
        if (currentIndex < 0) return

        val layoutInfo = lazyListState.layoutInfo
        val currentItemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.key == key } ?: return
        val draggedStart = currentItemInfo.offset + draggingOffsetY
        val draggedMiddle = draggedStart + currentItemInfo.size / 2f

        val nextItem = displayItems.getOrNull(currentIndex + 1)
        if (nextItem != null && canSwap(displayItems[currentIndex], nextItem)) {
            val nextKey = keySelector(nextItem)
            val nextInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.key == nextKey }
            if (nextInfo != null && draggedMiddle > nextInfo.offset + nextInfo.size * 0.5f) {
                val deltaOffset =
                    (nextInfo.offset + nextInfo.size) - (currentItemInfo.offset + currentItemInfo.size)
                swapItems(currentIndex, currentIndex + 1, currentItemInfo, nextInfo)
                draggingOffsetY -= deltaOffset
                return
            }
        }

        val prevItem = displayItems.getOrNull(currentIndex - 1)
        if (prevItem != null && canSwap(displayItems[currentIndex], prevItem)) {
            val prevKey = keySelector(prevItem)
            val prevInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.key == prevKey }
            if (prevInfo != null && draggedMiddle < prevInfo.offset + prevInfo.size * 0.5f) {
                val deltaOffset = prevInfo.offset - currentItemInfo.offset
                swapItems(currentIndex, currentIndex - 1, currentItemInfo, prevInfo)
                draggingOffsetY -= deltaOffset
                return
            }
        }
    }

    private fun swapItems(
        fromIndex: Int,
        toIndex: Int,
        fromInfo: LazyListItemInfo,
        toInfo: LazyListItemInfo
    ) {
        val firstVisIdx = lazyListState.firstVisibleItemIndex
        val firstVisOff = lazyListState.firstVisibleItemScrollOffset
        displayItems = moveListItem(displayItems, fromIndex, toIndex)
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (firstVisIdx == fromInfo.index || firstVisIdx == toInfo.index) {
            coroutineScope.launch {
                lazyListState.scrollToItem(firstVisIdx, firstVisOff)
            }
        }
    }
}

@Composable
fun <T, K : Any> rememberReorderableListState(
    items: List<T>,
    keySelector: (T) -> K,
    canSwap: (from: T, to: T) -> Boolean = { _, _ -> true },
    onReorderCommitted: (List<T>) -> Unit
): ReorderableListState<T, K> {
    val lazyListState = rememberLazyListState()
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val autoScrollEdgePx = with(density) { 64.dp.toPx() }
    val maxAutoScrollSpeedPx = with(density) { 14.dp.toPx() }

    val currentCanSwap by rememberUpdatedState(canSwap)
    val currentOnReorderCommitted by rememberUpdatedState(onReorderCommitted)

    val state = remember(lazyListState, haptic, coroutineScope, autoScrollEdgePx, maxAutoScrollSpeedPx) {
        ReorderableListState(
            lazyListState = lazyListState,
            keySelector = keySelector,
            canSwap = { from, to -> currentCanSwap(from, to) },
            haptic = haptic,
            coroutineScope = coroutineScope,
            autoScrollEdgePx = autoScrollEdgePx,
            maxAutoScrollSpeedPx = maxAutoScrollSpeedPx,
            onReorderCommitted = { reordered -> currentOnReorderCommitted(reordered) }
        )
    }

    LaunchedEffect(items) {
        state.syncUpstream(items)
    }

    LaunchedEffect(state.pendingCommittedKeys, items) {
        if (state.pendingCommittedKeys != null) {
            delay(2500L)
            state.clearPendingAndSync(items)
        }
    }

    LaunchedEffect(state.draggingKey) {
        while (state.draggingKey != null) {
            state.performAutoScrollStep()
            withFrameMillis { }
        }
    }

    return state
}

fun <T, K : Any> Modifier.longPressDragToReorder(
    state: ReorderableListState<T, K>,
    key: K,
    enabled: Boolean
): Modifier = if (!enabled) {
    this
} else {
    this.pointerInput(key, enabled) {
        detectDragGesturesAfterLongPress(
            onDragStart = {
                state.startDrag(key)
            },
            onDrag = { change, dragAmount ->
                change.consume()
                state.onDragBy(dragAmount.y)
            },
            onDragEnd = {
                state.endDrag(cancelled = false)
            },
            onDragCancel = {
                state.endDrag(cancelled = true)
            }
        )
    }
}

fun <T, K : Any> Modifier.dragHandleToReorder(
    state: ReorderableListState<T, K>,
    key: K,
    enabled: Boolean
): Modifier = if (!enabled) {
    this
} else {
    this.pointerInput(key, enabled) {
        detectVerticalDragGestures(
            onDragStart = {
                state.startDrag(key)
            },
            onVerticalDrag = { change, dragAmount ->
                change.consume()
                state.onDragBy(dragAmount)
            },
            onDragEnd = {
                state.endDrag(cancelled = false)
            },
            onDragCancel = {
                state.endDrag(cancelled = true)
            }
        )
    }
}
