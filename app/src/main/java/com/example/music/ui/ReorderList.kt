package com.example.music.ui

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

fun <T> List<T>.moved(from: Int, to: Int): List<T> =
    toMutableList().apply { add(to, removeAt(from)) }

// A list whose rows can be dragged by their handle.
// The first `fixed` rows cannot move.
@Composable
fun <T> ReorderList(
    items: List<T>,
    keyOf: (T) -> Any,
    onMove: (Int, Int) -> Unit,
    fixed: Int = 0,
    row: @Composable (item: T, position: Int, handle: Modifier) -> Unit
) {
    val rowHeight = 64.dp
    val heightPx = with(LocalDensity.current) { rowHeight.toPx() }
    var order by remember(items) { mutableStateOf(items) }
    var dragged by remember(items) { mutableStateOf<Any?>(null) }
    var offset by remember(items) { mutableFloatStateOf(0f) }

    LazyColumn(Modifier.fillMaxSize()) {
        itemsIndexed(order, key = { _, item -> keyOf(item) }) { position, item ->
            val itemKey = keyOf(item)
            val handle = if (position < fixed) Modifier else Modifier.pointerInput(itemKey, items) {
                var start = -1
                fun find() = order.indexOfFirst { keyOf(it) == itemKey }
                detectDragGestures(
                    onDragStart = {
                        start = find()
                        dragged = itemKey
                        offset = 0f
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        offset += amount.y
                        var at = find()
                        while (offset > heightPx / 2 && at < order.lastIndex) {
                            order = order.moved(at, at + 1)
                            at++
                            offset -= heightPx
                        }
                        while (offset < -heightPx / 2 && at > fixed) {
                            order = order.moved(at, at - 1)
                            at--
                            offset += heightPx
                        }
                    },
                    onDragEnd = {
                        val end = find()
                        dragged = null
                        offset = 0f
                        if (start >= 0 && end >= 0 && start != end) onMove(start, end)
                    },
                    onDragCancel = {
                        dragged = null
                        offset = 0f
                        order = items
                    }
                )
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(rowHeight)
                    .zIndex(if (dragged == itemKey) 1f else 0f)
                    .graphicsLayer { translationY = if (dragged == itemKey) offset else 0f },
                contentAlignment = Alignment.CenterStart
            ) {
                row(item, position, handle)
            }
        }
    }
}
