package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BlazeOrange
import com.example.ui.theme.BurntRust
import com.example.ui.theme.CardBorder
import kotlinx.coroutines.channels.Channel
import kotlin.math.roundToInt

private data class ScrollbarThumbGeometry(
    val trackTop: Float,
    val trackHeight: Float,
    val thumbTop: Float,
    val thumbHeight: Float,
    val scrollFraction: Float,
    val exactVisibleCount: Float = 0f,
    val avgItemSizePx: Float = 0f
)

/**
 * Draws an interactive, draggable Daylight-themed vertical scrollbar along the trailing edge
 * of a [LazyListState]-backed list (e.g. `LazyColumn`).
 *
 * - Appears ONLY when the list actually overflows and needs scrolling.
 * - Dragging the thumb or tapping/dragging anywhere along the scrollbar track scrolls the list
 *   directly in real time without interfering with touches on list items.
 */
fun Modifier.verticalScrollbar(
    state: LazyListState,
    width: Dp = 5.dp,
    activeWidth: Dp = 7.dp,
    draggingWidth: Dp = 9.dp,
    thumbTouchWidth: Dp = 32.dp,
    trackTouchWidth: Dp = 20.dp,
    endPadding: Dp = 3.dp,
    topPadding: Dp = 6.dp,
    bottomPadding: Dp = 6.dp,
    minThumbHeight: Dp = 40.dp,
    thumbColor: Color = BlazeOrange,
    activeThumbColor: Color = BurntRust,
    trackColor: Color = CardBorder
): Modifier = composed {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val haptics = LocalHapticFeedback.current

    val needsScrolling by remember(state) {
        derivedStateOf { state.canScrollForward || state.canScrollBackward }
    }
    var isDragging by remember(state) { mutableStateOf(false) }
    var dragFraction by remember(state) { mutableFloatStateOf(0f) }
    val dragChannel = remember(state) { Channel<Float>(Channel.CONFLATED) }

    // Latest layout geometry shared between draw pass and pointer pass
    val geometryRef = remember(state) {
        object {
            var value: ScrollbarThumbGeometry? = null
        }
    }

    LaunchedEffect(state) {
        for (targetFraction in dragChannel) {
            val layoutInfo = state.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            if (totalItems <= 0) continue

            val clamped = targetFraction.coerceIn(0f, 1f)
            when {
                clamped <= 0.001f -> {
                    state.scrollToItem(index = 0, scrollOffset = 0)
                }
                clamped >= 0.999f -> {
                    state.scrollToItem(index = totalItems - 1, scrollOffset = 0)
                    val extra = (layoutInfo.viewportSize.height * 3f).coerceAtLeast(1000f)
                    state.scrollBy(extra)
                }
                else -> {
                    val geom = geometryRef.value
                    val visibleCount = (geom?.exactVisibleCount ?: layoutInfo.visibleItemsInfo.size.toFloat())
                        .coerceIn(0.5f, totalItems.toFloat())
                    val scrollableItems = (totalItems.toFloat() - visibleCount).coerceAtLeast(0.001f)
                    val exactPos = clamped * scrollableItems
                    val targetIndex = exactPos.toInt().coerceIn(0, totalItems - 1)
                    val subItemFraction = (exactPos - targetIndex).coerceIn(0f, 1f)
                    val itemSizePx = layoutInfo.visibleItemsInfo
                        .firstOrNull { it.index == targetIndex }?.size?.toFloat()
                        ?: geom?.avgItemSizePx?.takeIf { it > 0f }
                        ?: 120f
                    val targetOffset = (subItemFraction * itemSizePx).roundToInt().coerceAtLeast(0)
                    state.scrollToItem(index = targetIndex, scrollOffset = targetOffset)
                }
            }
        }
    }

    val isActive = isDragging || state.isScrollInProgress
    val thumbAlpha by animateFloatAsState(
        targetValue = when {
            isDragging -> 1.0f
            state.isScrollInProgress -> 0.94f
            else -> 0.76f
        },
        animationSpec = tween(durationMillis = 140),
        label = "lazy_scrollbar_thumb_alpha"
    )
    val trackAlpha by animateFloatAsState(
        targetValue = when {
            isDragging -> 0.85f
            state.isScrollInProgress -> 0.65f
            else -> 0.42f
        },
        animationSpec = tween(durationMillis = 140),
        label = "lazy_scrollbar_track_alpha"
    )
    val animatedWidth by animateDpAsState(
        targetValue = when {
            isDragging -> draggingWidth
            state.isScrollInProgress -> activeWidth
            else -> width
        },
        animationSpec = tween(durationMillis = 120),
        label = "lazy_scrollbar_width"
    )
    val resolvedThumbColor = if (isActive) activeThumbColor else thumbColor
    val thumbTouchPx = with(density) { thumbTouchWidth.toPx() }
    val trackTouchPx = with(density) { trackTouchWidth.toPx() }
    val thumbSlopPx = with(density) { 16.dp.toPx() }

    this
        .pointerInput(state, layoutDirection, thumbTouchPx, trackTouchPx) {
            awaitPointerEventScope {
                while (true) {
                    val downEvent = awaitPointerEvent(PointerEventPass.Initial)
                    val down = downEvent.changes.firstOrNull { it.pressed && !it.previousPressed }
                        ?: continue
                    if (!needsScrolling) continue

                    val geom = geometryRef.value ?: continue
                    val yDown = down.position.y
                    val distFromTrailingEdge = if (layoutDirection == LayoutDirection.Ltr) {
                        size.width - down.position.x
                    } else {
                        down.position.x
                    }
                    val nearThumbY = yDown in (geom.thumbTop - thumbSlopPx)..(geom.thumbTop + geom.thumbHeight + thumbSlopPx)
                    val grabbedThumb = nearThumbY && distFromTrailingEdge <= thumbTouchPx
                    val tappedTrack = !grabbedThumb && distFromTrailingEdge <= trackTouchPx
                    if (!grabbedThumb && !tappedTrack) continue

                    val scrollableTrack = (geom.trackHeight - geom.thumbHeight).coerceAtLeast(1f)

                    // Intercept the gesture before the list consumes it
                    down.consume()
                    val pointerId = down.id

                    val grabOffsetY = if (grabbedThumb) {
                        yDown - geom.thumbTop
                    } else {
                        geom.thumbHeight / 2f
                    }

                    isDragging = true
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)

                    if (grabbedThumb) {
                        dragFraction = geom.scrollFraction
                    } else {
                        val initialTop = (yDown - grabOffsetY)
                            .coerceIn(geom.trackTop, geom.trackTop + scrollableTrack)
                        val initialFraction = ((initialTop - geom.trackTop) / scrollableTrack).coerceIn(0f, 1f)
                        dragFraction = initialFraction
                        dragChannel.trySend(initialFraction)
                    }

                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == pointerId }
                                ?: event.changes.firstOrNull()
                                ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            change.consume()

                            val currentGeom = geometryRef.value ?: geom
                            val currentScrollableTrack = (currentGeom.trackHeight - currentGeom.thumbHeight)
                                .coerceAtLeast(1f)
                            val newThumbTop = (change.position.y - grabOffsetY)
                                .coerceIn(currentGeom.trackTop, currentGeom.trackTop + currentScrollableTrack)
                            val newFraction = ((newThumbTop - currentGeom.trackTop) / currentScrollableTrack)
                                .coerceIn(0f, 1f)
                            dragFraction = newFraction
                            dragChannel.trySend(newFraction)
                        }
                    } finally {
                        isDragging = false
                    }
                }
            }
        }
        .drawWithContent {
            drawContent()
            if (!needsScrolling) {
                geometryRef.value = null
                return@drawWithContent
            }

            val layoutInfo = state.layoutInfo
            val totalItemsCount = layoutInfo.totalItemsCount
            val visibleItems = layoutInfo.visibleItemsInfo
            if (totalItemsCount <= 0 || visibleItems.isEmpty()) {
                geometryRef.value = null
                return@drawWithContent
            }

            val topPaddingPx = topPadding.toPx()
            val bottomPaddingPx = bottomPadding.toPx()
            val trackHeight = (size.height - topPaddingPx - bottomPaddingPx).coerceAtLeast(0f)
            if (trackHeight <= 1f) {
                geometryRef.value = null
                return@drawWithContent
            }

            val firstItem = visibleItems.first()
            val lastItem = visibleItems.last()
            val avgItemSize = visibleItems.sumOf { it.size }.toFloat() / visibleItems.size.toFloat()

            val firstItemHiddenFraction = if (firstItem.size > 0) {
                ((layoutInfo.viewportStartOffset - firstItem.offset).coerceAtLeast(0).toFloat() /
                    firstItem.size.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            val viewportEnd = layoutInfo.viewportEndOffset - layoutInfo.afterContentPadding
            val lastItemOverflow = (lastItem.offset + lastItem.size - viewportEnd).coerceAtLeast(0)
            val lastItemHiddenFraction = if (lastItem.size > 0) {
                (lastItemOverflow.toFloat() / lastItem.size.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }

            val exactVisibleCount = (visibleItems.size.toFloat() - firstItemHiddenFraction - lastItemHiddenFraction)
                .coerceIn(0.5f, totalItemsCount.toFloat())
            val scrollableItems = (totalItemsCount.toFloat() - exactVisibleCount).coerceAtLeast(0.001f)
            val currentScrollItems = (firstItem.index.toFloat() + firstItemHiddenFraction)
                .coerceIn(0f, scrollableItems)

            val computedFraction = when {
                !state.canScrollBackward -> 0f
                !state.canScrollForward -> 1f
                else -> (currentScrollItems / scrollableItems).coerceIn(0f, 1f)
            }
            val effectiveFraction = if (isDragging) dragFraction else computedFraction

            val thumbWidthPx = animatedWidth.toPx()
            val endPaddingPx = endPadding.toPx()
            val minThumbHeightPx = minThumbHeight.toPx().coerceAtMost(trackHeight)
            val thumbRatio = (exactVisibleCount / totalItemsCount.toFloat()).coerceIn(0.10f, 0.85f)
            val thumbHeight = (trackHeight * thumbRatio).coerceIn(minThumbHeightPx, trackHeight)
            val thumbTop = topPaddingPx + (trackHeight - thumbHeight) * effectiveFraction

            geometryRef.value = ScrollbarThumbGeometry(
                trackTop = topPaddingPx,
                trackHeight = trackHeight,
                thumbTop = thumbTop,
                thumbHeight = thumbHeight,
                scrollFraction = effectiveFraction,
                exactVisibleCount = exactVisibleCount,
                avgItemSizePx = avgItemSize
            )

            val x = if (layoutDirection == LayoutDirection.Ltr) {
                size.width - endPaddingPx - thumbWidthPx
            } else {
                endPaddingPx
            }
            val radius = CornerRadius(thumbWidthPx / 2f, thumbWidthPx / 2f)

            drawRoundRect(
                color = (if (isDragging) BlazeOrange else trackColor).copy(
                    alpha = if (isDragging) 0.20f else trackAlpha
                ),
                topLeft = Offset(x, topPaddingPx),
                size = Size(thumbWidthPx, trackHeight),
                cornerRadius = radius
            )
            drawRoundRect(
                color = resolvedThumbColor.copy(alpha = thumbAlpha),
                topLeft = Offset(x, thumbTop),
                size = Size(thumbWidthPx, thumbHeight),
                cornerRadius = radius
            )
        }
}

/**
 * Draws an interactive, draggable Daylight-themed vertical scrollbar along the trailing edge
 * of a [ScrollState]-backed container ONLY when `state.maxValue > 0`.
 *
 * Apply this modifier BEFORE `.verticalScroll(state)` so the scrollbar stays pinned to the
 * visible viewport edge and intercepts scrollbar touches before `.verticalScroll(state)`.
 */
fun Modifier.verticalScrollbar(
    state: ScrollState,
    width: Dp = 5.dp,
    activeWidth: Dp = 7.dp,
    draggingWidth: Dp = 9.dp,
    thumbTouchWidth: Dp = 32.dp,
    trackTouchWidth: Dp = 20.dp,
    endPadding: Dp = 3.dp,
    topPadding: Dp = 6.dp,
    bottomPadding: Dp = 6.dp,
    minThumbHeight: Dp = 40.dp,
    thumbColor: Color = BlazeOrange,
    activeThumbColor: Color = BurntRust,
    trackColor: Color = CardBorder
): Modifier = composed {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val haptics = LocalHapticFeedback.current

    val needsScrolling by remember(state) {
        derivedStateOf { state.maxValue > 0 && state.maxValue < Int.MAX_VALUE }
    }
    var isDragging by remember(state) { mutableStateOf(false) }
    var dragFraction by remember(state) { mutableFloatStateOf(0f) }
    val dragChannel = remember(state) { Channel<Float>(Channel.CONFLATED) }

    val geometryRef = remember(state) {
        object {
            var value: ScrollbarThumbGeometry? = null
        }
    }

    LaunchedEffect(state) {
        for (targetFraction in dragChannel) {
            val maxScroll = state.maxValue
            if (maxScroll <= 0 || maxScroll == Int.MAX_VALUE) continue
            val targetPx = (targetFraction.coerceIn(0f, 1f) * maxScroll.toFloat()).roundToInt()
            state.scrollTo(targetPx)
        }
    }

    val isActive = isDragging || state.isScrollInProgress
    val thumbAlpha by animateFloatAsState(
        targetValue = when {
            isDragging -> 1.0f
            state.isScrollInProgress -> 0.94f
            else -> 0.76f
        },
        animationSpec = tween(durationMillis = 140),
        label = "scroll_scrollbar_thumb_alpha"
    )
    val trackAlpha by animateFloatAsState(
        targetValue = when {
            isDragging -> 0.85f
            state.isScrollInProgress -> 0.65f
            else -> 0.42f
        },
        animationSpec = tween(durationMillis = 140),
        label = "scroll_scrollbar_track_alpha"
    )
    val animatedWidth by animateDpAsState(
        targetValue = when {
            isDragging -> draggingWidth
            state.isScrollInProgress -> activeWidth
            else -> width
        },
        animationSpec = tween(durationMillis = 120),
        label = "scroll_scrollbar_width"
    )
    val resolvedThumbColor = if (isActive) activeThumbColor else thumbColor
    val thumbTouchPx = with(density) { thumbTouchWidth.toPx() }
    val trackTouchPx = with(density) { trackTouchWidth.toPx() }
    val thumbSlopPx = with(density) { 16.dp.toPx() }

    this
        .pointerInput(state, layoutDirection, thumbTouchPx, trackTouchPx) {
            awaitPointerEventScope {
                while (true) {
                    val downEvent = awaitPointerEvent(PointerEventPass.Initial)
                    val down = downEvent.changes.firstOrNull { it.pressed && !it.previousPressed }
                        ?: continue
                    if (!needsScrolling) continue

                    val geom = geometryRef.value ?: continue
                    val yDown = down.position.y
                    val distFromTrailingEdge = if (layoutDirection == LayoutDirection.Ltr) {
                        size.width - down.position.x
                    } else {
                        down.position.x
                    }
                    val nearThumbY = yDown in (geom.thumbTop - thumbSlopPx)..(geom.thumbTop + geom.thumbHeight + thumbSlopPx)
                    val grabbedThumb = nearThumbY && distFromTrailingEdge <= thumbTouchPx
                    val tappedTrack = !grabbedThumb && distFromTrailingEdge <= trackTouchPx
                    if (!grabbedThumb && !tappedTrack) continue

                    val scrollableTrack = (geom.trackHeight - geom.thumbHeight).coerceAtLeast(1f)

                    down.consume()
                    val pointerId = down.id

                    val grabOffsetY = if (grabbedThumb) {
                        yDown - geom.thumbTop
                    } else {
                        geom.thumbHeight / 2f
                    }

                    isDragging = true
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)

                    if (grabbedThumb) {
                        dragFraction = geom.scrollFraction
                    } else {
                        val initialTop = (yDown - grabOffsetY)
                            .coerceIn(geom.trackTop, geom.trackTop + scrollableTrack)
                        val initialFraction = ((initialTop - geom.trackTop) / scrollableTrack).coerceIn(0f, 1f)
                        dragFraction = initialFraction
                        dragChannel.trySend(initialFraction)
                    }

                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == pointerId }
                                ?: event.changes.firstOrNull()
                                ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            change.consume()

                            val currentGeom = geometryRef.value ?: geom
                            val currentScrollableTrack = (currentGeom.trackHeight - currentGeom.thumbHeight)
                                .coerceAtLeast(1f)
                            val newThumbTop = (change.position.y - grabOffsetY)
                                .coerceIn(currentGeom.trackTop, currentGeom.trackTop + currentScrollableTrack)
                            val newFraction = ((newThumbTop - currentGeom.trackTop) / currentScrollableTrack)
                                .coerceIn(0f, 1f)
                            dragFraction = newFraction
                            dragChannel.trySend(newFraction)
                        }
                    } finally {
                        isDragging = false
                    }
                }
            }
        }
        .drawWithContent {
            drawContent()
            if (!needsScrolling) {
                geometryRef.value = null
                return@drawWithContent
            }

            val maxScroll = state.maxValue
            if (maxScroll <= 0 || maxScroll == Int.MAX_VALUE) {
                geometryRef.value = null
                return@drawWithContent
            }

            val topPaddingPx = topPadding.toPx()
            val bottomPaddingPx = bottomPadding.toPx()
            val trackHeight = (size.height - topPaddingPx - bottomPaddingPx).coerceAtLeast(0f)
            if (trackHeight <= 1f) {
                geometryRef.value = null
                return@drawWithContent
            }

            val totalContentHeight = size.height + maxScroll.toFloat()
            val thumbRatio = (size.height / totalContentHeight).coerceIn(0.10f, 0.85f)
            val computedFraction = (state.value.toFloat() / maxScroll.toFloat()).coerceIn(0f, 1f)
            val effectiveFraction = if (isDragging) dragFraction else computedFraction

            val thumbWidthPx = animatedWidth.toPx()
            val endPaddingPx = endPadding.toPx()
            val minThumbHeightPx = minThumbHeight.toPx().coerceAtMost(trackHeight)
            val thumbHeight = (trackHeight * thumbRatio).coerceIn(minThumbHeightPx, trackHeight)
            val thumbTop = topPaddingPx + (trackHeight - thumbHeight) * effectiveFraction

            geometryRef.value = ScrollbarThumbGeometry(
                trackTop = topPaddingPx,
                trackHeight = trackHeight,
                thumbTop = thumbTop,
                thumbHeight = thumbHeight,
                scrollFraction = effectiveFraction
            )

            val x = if (layoutDirection == LayoutDirection.Ltr) {
                size.width - endPaddingPx - thumbWidthPx
            } else {
                endPaddingPx
            }
            val radius = CornerRadius(thumbWidthPx / 2f, thumbWidthPx / 2f)

            drawRoundRect(
                color = (if (isDragging) BlazeOrange else trackColor).copy(
                    alpha = if (isDragging) 0.20f else trackAlpha
                ),
                topLeft = Offset(x, topPaddingPx),
                size = Size(thumbWidthPx, trackHeight),
                cornerRadius = radius
            )
            drawRoundRect(
                color = resolvedThumbColor.copy(alpha = thumbAlpha),
                topLeft = Offset(x, thumbTop),
                size = Size(thumbWidthPx, thumbHeight),
                cornerRadius = radius
            )
        }
}
