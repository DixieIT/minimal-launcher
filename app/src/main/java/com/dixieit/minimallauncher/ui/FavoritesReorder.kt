package com.dixieit.minimallauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.dixieit.minimallauncher.R
import com.dixieit.minimallauncher.data.AppInfo

/**
 * Preferiti in modalità riordino: si trascina una riga in su o in giù per spostarla.
 * "Fatto" (o Indietro / Home) esce dalla modalità.
 */
@Composable
fun ReorderableFavorites(
    favorites: List<AppInfo>,
    onSwap: (String, String) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val currentFavorites by rememberUpdatedState(favorites)
    val currentOnSwap by rememberUpdatedState(onSwap)

    var draggedKey by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var rowHeight by remember { mutableIntStateOf(0) }

    Column(modifier) {
        favorites.forEach { app ->
            key(app.key) {
                val isDragged = app.key == draggedKey
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onSizeChanged { rowHeight = it.height }
                        .zIndex(if (isDragged) 1f else 0f)
                        .graphicsLayer {
                            translationY = if (isDragged) dragOffset else 0f
                            val scale = if (isDragged) 1.04f else 1f
                            scaleX = scale
                            scaleY = scale
                        }
                        .padding(horizontal = 12.dp, vertical = 2.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = if (isDragged) 0.14f else 0.06f))
                        .pointerInput(app.key) {
                            detectDragGestures(
                                onDragStart = {
                                    draggedKey = app.key
                                    dragOffset = 0f
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                },
                                onDrag = { change, amount ->
                                    change.consume()
                                    dragOffset += amount.y
                                    val list = currentFavorites
                                    val from = list.indexOfFirst { it.key == draggedKey }
                                    if (from < 0 || rowHeight == 0) return@detectDragGestures
                                    val half = rowHeight / 2f
                                    if (dragOffset > half && from < list.lastIndex) {
                                        currentOnSwap(list[from].key, list[from + 1].key)
                                        dragOffset -= rowHeight
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    } else if (dragOffset < -half && from > 0) {
                                        currentOnSwap(list[from].key, list[from - 1].key)
                                        dragOffset += rowHeight
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                },
                                onDragEnd = {
                                    draggedKey = null
                                    dragOffset = 0f
                                },
                                onDragCancel = {
                                    draggedKey = null
                                    dragOffset = 0f
                                },
                            )
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIcon(app)
                    Spacer(Modifier.width(18.dp))
                    Text(
                        text = app.label,
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Light,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = DragHandleIcon,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }

        Text(
            text = stringResource(R.string.reorder_done),
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 12.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White.copy(alpha = 0.12f))
                .clickable(onClick = onDone)
                .padding(horizontal = 28.dp, vertical = 10.dp),
        )
    }
}

private val DragHandleIcon: ImageVector =
    ImageVector.Builder("DragHandle", 24.dp, 24.dp, 24f, 24f)
        .addPath(addPathNodes("M20,9H4v2h16V9zM4,15h16v-2H4v2z"), fill = SolidColor(Color.White))
        .build()
