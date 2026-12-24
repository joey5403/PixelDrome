package com.pixeldrome.player.ui.components

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.zIndex

/**
 * Minimal long-press drag-to-reorder list with fixed row height.
 *
 * The dragged row follows the finger; crossing a row boundary swaps the
 * underlying list immediately (the row slides under the finger), and the
 * final order is committed once on release. One reorder at a time — this is
 * a pixel app, not a spreadsheet.
 */
@Composable
fun <T> ReorderList(
    items: List<T>,
    key: (T) -> String,
    rowHeightPx: Float,
    modifier: Modifier = Modifier,
    onCommit: (List<T>) -> Unit,
    rowContent: @Composable (item: T, index: Int, dragging: Boolean) -> Unit,
) {
    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    val offsets = remember { mutableStateMapOf<Int, Float>() }

    LazyColumn(modifier = modifier) {
        itemsIndexed(items, key = { _, item -> key(item) }) { index, item ->
            val dragging = draggingIndex == index
            Column(
                Modifier
                    .zIndex(if (dragging) 1f else 0f)
                    .graphicsLayer { translationY = offsets[index] ?: 0f }
                    .pointerInput(key(item)) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                draggingIndex = index
                                offsets[index] = 0f
                            },
                            onDrag = { change, amount ->
                                change.consume()
                                val current = (offsets[index] ?: 0f) + amount.y
                                offsets[index] = current
                                // crossing a row boundary -> swap now
                                val delta = Math.round(current / rowHeightPx).toInt()
                                val target = (index + delta).coerceIn(items.indices)
                                if (target != draggingIndex && delta != 0) {
                                    val mutable = items.toMutableList()
                                    val moved = mutable.removeAt(index)
                                    mutable.add(target, moved)
                                    onCommit(mutable)
                                    draggingIndex = target
                                    offsets.clear()
                                    offsets[target] = current - (target - index) * rowHeightPx
                                }
                            },
                            onDragEnd = {
                                draggingIndex = null
                                offsets.clear()
                            },
                            onDragCancel = {
                                draggingIndex = null
                                offsets.clear()
                            },
                        )
                    },
            ) {
                rowContent(item, index, dragging)
            }
        }
    }
}
