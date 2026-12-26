package com.hal2000pd.gamepoints

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

@Composable
internal fun rememberPlayerOrderDragState(
    listState: LazyListState,
    playerIds: List<String>,
    move: (from: Int, to: Int) -> Unit,
): PlayerOrderDragState {
    val currentIds by rememberUpdatedState(playerIds)
    val currentMove by rememberUpdatedState(move)
    val state = remember(listState) {
        PlayerOrderDragState(listState, playerIds = { currentIds }, move = { from, to -> currentMove(from, to) })
    }
    val edge = with(LocalDensity.current) { 56.dp.toPx() }
    LaunchedEffect(state.draggedKey, edge) {
        if (state.draggedKey == null) return@LaunchedEffect
        var previousFrame = withFrameNanos { it }
        while (state.draggedKey != null) {
            val frame = withFrameNanos { it }
            val elapsedSeconds = ((frame - previousFrame) / 1_000_000_000f).coerceAtMost(0.05f)
            previousFrame = frame
            val scroll = state.edgeScroll(edge) * elapsedSeconds
            if (scroll != 0f) {
                listState.scrollBy(scroll)
                state.moveIfCrossed()
            }
        }
    }
    return state
}

internal class PlayerOrderDragState(
    private val listState: LazyListState,
    private val playerIds: () -> List<String>,
    private val move: (Int, Int) -> Unit,
) {
    var draggedKey: String? by mutableStateOf(null)
        private set
    private var startOffset = 0
    private var startCenter = 0f
    private var firstOrderItemIndex = 0
    private var playerIndex = 0
    private var dragDistance by mutableFloatStateOf(0f)

    private val draggedItem: LazyListItemInfo?
        get() = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == draggedKey }

    fun start(playerId: String, initialDistance: Float) {
        val key = orderKey(playerId)
        val index = playerIds().indexOf(playerId)
        val item = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key } ?: return
        if (index < 0) return
        startOffset = item.offset
        startCenter = item.offset + item.size / 2f
        firstOrderItemIndex = item.index - index
        playerIndex = index
        dragDistance = initialDistance
        draggedKey = key
    }

    fun dragBy(distance: Float) {
        dragDistance += distance
        moveIfCrossed()
    }

    fun finish() {
        draggedKey = null
        dragDistance = 0f
    }

    fun translation(): Float = draggedItem?.let { startOffset + dragDistance - it.offset } ?: 0f

    fun moveIfCrossed() {
        if (draggedKey == null) return
        val from = playerIndex
        val currentSlot = firstOrderItemIndex + from
        val orderSlots = firstOrderItemIndex until firstOrderItemIndex + playerIds().size
        val center = startCenter + dragDistance
        val visible = listState.layoutInfo.visibleItemsInfo
        // The indices describe slots. The dragged row can move again before LazyColumn remeasures.
        val next = visible.lastOrNull {
            it.index in orderSlots && it.index > currentSlot && center >= it.offset + it.size / 2f
        }
        val destination = next ?: visible.firstOrNull {
            it.index in orderSlots && it.index < currentSlot && center <= it.offset + it.size / 2f
        } ?: return

        playerIndex = destination.index - firstOrderItemIndex
        move(from, playerIndex)
    }

    fun edgeScroll(edge: Float): Float {
        val info = listState.layoutInfo
        val center = startCenter + dragDistance
        val top = info.viewportStartOffset + edge
        val bottom = info.viewportEndOffset - edge
        return when {
            center < top && playerIndex > 0 -> -((top - center).coerceAtMost(edge) * 12)
            center > bottom && playerIndex < playerIds().lastIndex -> (center - bottom).coerceAtMost(edge) * 12
            else -> 0f
        }
    }
}

internal fun LazyListScope.orderItems(
    players: List<Player>,
    busy: Boolean,
    drag: PlayerOrderDragState,
    move: (from: Int, to: Int) -> Unit,
) {
    itemsIndexed(players, key = { _, player -> orderKey(player.id) }) { index, player ->
        val dragging = drag.draggedKey == orderKey(player.id)
        val enabled = !busy && players.size > 1
        val position = if (dragging) {
            Modifier.zIndex(1f).graphicsLayer { translationY = drag.translation() }
        } else {
            Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null)
        }
        Column(position) {
            ListItem(
                trailingContent = {
                    val description = AppString.ReorderPlayer.text(player.name)
                    val moveUp = AppString.Up.text()
                    val moveDown = AppString.Down.text()
                    val actions = buildList {
                        if (enabled && index > 0) add(CustomAccessibilityAction(moveUp) {
                            move(index, index - 1)
                            true
                        })
                        if (enabled && index < players.lastIndex) add(CustomAccessibilityAction(moveDown) {
                            move(index, index + 1)
                            true
                        })
                    }
                    val gesture = if (enabled) {
                        Modifier.pointerInput(drag, player.id) {
                            detectDragGestures(
                                orientationLock = Orientation.Vertical,
                                onDragStart = { down, slopTrigger, overSlop ->
                                    val initialDistance = slopTrigger.position.y - down.position.y - overSlop.y
                                    drag.start(player.id, initialDistance)
                                },
                                onDragEnd = { up ->
                                    drag.dragBy(up.position.y - up.previousPosition.y)
                                    drag.finish()
                                },
                                onDragCancel = drag::finish,
                            ) { change, amount ->
                                change.consume()
                                drag.dragBy(amount.y)
                            }
                        }
                    } else {
                        Modifier
                    }
                    Box(
                        Modifier.size(48.dp).then(gesture).semantics {
                            contentDescription = description
                            customActions = actions
                        },
                        contentAlignment = Alignment.Center,
                    ) {
                        val color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.38f)
                        Canvas(Modifier.size(24.dp)) {
                            for (column in 1..2) {
                                for (row in 1..3) {
                                    drawCircle(
                                        color = color,
                                        radius = 1.5.dp.toPx(),
                                        center = Offset(size.width * (column + 1) / 5f, size.height * row / 4f),
                                    )
                                }
                            }
                        }
                    }
                },
            ) { Text(player.name) }
            HorizontalDivider()
        }
    }
}

private const val OrderKeyPrefix = "order-"

private fun orderKey(playerId: String) = OrderKeyPrefix + playerId
