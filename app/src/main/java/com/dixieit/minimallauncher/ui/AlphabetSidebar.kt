package com.dixieit.minimallauncher.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Barra verticale sul bordo destro: "☆" in cima e poi le iniziali.
 * Tocco o trascinamento verticale selezionano la voce sotto il dito.
 * [onDrag] riceve la Y del dito durante il trascinamento (null quando finisce).
 */
@Composable
fun AlphabetSidebar(
    entries: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    onDrag: (Float?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    var heightPx by remember { mutableIntStateOf(0) }
    val currentEntries by rememberUpdatedState(entries)
    val currentSelected by rememberUpdatedState(selected)
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentOnDrag by rememberUpdatedState(onDrag)
    var lastPicked by remember { mutableIntStateOf(-1) }

    fun pickAt(y: Float) {
        val list = currentEntries
        if (heightPx <= 0 || list.isEmpty()) return
        val index = ((y / heightPx) * list.size).toInt().coerceIn(0, list.lastIndex)
        val entry = list[index]
        if (index != lastPicked || entry != currentSelected) {
            lastPicked = index
            if (entry != currentSelected) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                currentOnSelect(entry)
            }
        }
    }

    Column(
        modifier = modifier
            .width(40.dp)
            .fillMaxHeight()
            .onSizeChanged { heightPx = it.height }
            .pointerInput(Unit) {
                detectTapGestures(onTap = { offset -> pickAt(offset.y) })
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        lastPicked = -1
                        pickAt(offset.y)
                        currentOnDrag(offset.y)
                    },
                    onDragEnd = { currentOnDrag(null) },
                    onDragCancel = { currentOnDrag(null) },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        val y = change.position.y.coerceIn(0f, heightPx.toFloat())
                        pickAt(y)
                        currentOnDrag(y)
                    },
                )
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        entries.forEach { entry ->
            val isActive = entry == selected
            val scale by animateFloatAsState(if (isActive) 1.25f else 1f, label = "sidebarScale")
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .scale(scale)
                        .background(
                            color = if (isActive) Color.White.copy(alpha = 0.18f) else Color.Transparent,
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = entry,
                        color = if (isActive) Color.White else Color.White.copy(alpha = 0.55f),
                        fontSize = 12.sp,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}
