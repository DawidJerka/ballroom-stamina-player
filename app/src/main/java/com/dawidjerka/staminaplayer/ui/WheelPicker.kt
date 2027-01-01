package com.dawidjerka.staminaplayer.ui

import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlin.math.abs

@Composable
fun <T> WheelPicker(
    items: List<T>,
    selectedItem: T,
    onItemSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    itemLabel: (T) -> String
) {
    val selectedIndex = items.indexOf(selectedItem)
        .coerceAtLeast(0)

    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = selectedIndex
    )

    val flingBehavior = rememberSnapFlingBehavior(
        lazyListState = listState
    )

    val highlightedIndex by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo

            if (layoutInfo.visibleItemsInfo.isEmpty()) {
                selectedIndex
            } else {
                val viewportCenter =
                    (layoutInfo.viewportStartOffset +
                            layoutInfo.viewportEndOffset) / 2

                layoutInfo.visibleItemsInfo
                    .minByOrNull { item ->
                        abs(
                            (item.offset + item.size / 2) -
                                    viewportCenter
                        )
                    }
                    ?.index
                    ?: selectedIndex
            }
        }
    }

    LaunchedEffect(selectedItem) {
        val targetIndex = items.indexOf(selectedItem)

        if (
            targetIndex >= 0 &&
            !listState.isScrollInProgress
        ) {
            listState.scrollToItem(targetIndex)
        }
    }

    val currentIndex by rememberUpdatedState(selectedIndex)
    val onSelection by rememberUpdatedState(onItemSelected)
    LaunchedEffect(listState, items) {
        snapshotFlow {
            listState.isScrollInProgress
        }
            .distinctUntilChanged()
            .filter { isScrolling ->
                !isScrolling
            }
            .collect {
                val index = highlightedIndex

                items.getOrNull(index)?.let { newItem ->
                    if (index != currentIndex) {
                        onSelection(newItem)
                    }
                }
            }
    }

    Box(
        modifier = modifier
            .height(120.dp)
            .fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {

        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            state = listState,
            flingBehavior = flingBehavior,
            contentPadding = PaddingValues(
                vertical = 40.dp
            ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            itemsIndexed(items) { index, item ->

                val isHighlighted =
                    index == highlightedIndex

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp),
                    contentAlignment = Alignment.Center
                ) {

                    Text(
                        text = itemLabel(item),

                        style = if (isHighlighted) {
                            MaterialTheme.typography.titleLarge
                        } else {
                            MaterialTheme.typography.bodyLarge
                        },

                        fontWeight = if (isHighlighted) {
                            FontWeight.Bold
                        } else {
                            FontWeight.Normal
                        },

                        color = if (isHighlighted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .align(Alignment.Center)
        ) {

            HorizontalDivider(
                modifier = Modifier.align(
                    Alignment.TopCenter
                )
            )

            HorizontalDivider(
                modifier = Modifier.align(
                    Alignment.BottomCenter
                )
            )
        }
    }
}
