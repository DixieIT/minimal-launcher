package com.dixieit.minimallauncher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dixieit.minimallauncher.LauncherViewModel
import com.dixieit.minimallauncher.R
import com.dixieit.minimallauncher.data.STAR
import kotlin.math.roundToInt

private val BubbleSize = 64.dp

@Composable
fun LauncherScreen(viewModel: LauncherViewModel) {
    val apps by viewModel.apps.collectAsState()
    val favoriteKeys by viewModel.favoriteKeys.collectAsState()
    val selection by viewModel.selection.collectAsState()

    // Y del dito sulla sidebar mentre si trascina (null = nessun trascinamento)
    var dragY by remember { mutableStateOf<Float?>(null) }
    // Ultima posizione nota: evita che l'indicatore salti in alto mentre svanisce
    var lastDragY by remember { mutableFloatStateOf(0f) }

    val entries = remember(apps) { LauncherViewModel.sidebarEntries(apps) }
    val visibleApps = remember(apps, favoriteKeys, selection) {
        if (selection == STAR) {
            val byKey = apps.associateBy { it.key }
            favoriteKeys.mapNotNull { byKey[it] }
        } else {
            apps.filter { it.initial == selection }
        }
    }

    // Il tasto Indietro non chiude mai il launcher: riporta ai preferiti
    BackHandler(enabled = true) { viewModel.showFavorites() }

    val listState = rememberLazyListState()
    LaunchedEffect(selection) { listState.scrollToItem(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding(),
        ) {
            ClockHeader(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 40.dp, bottom = 16.dp),
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
            ) {
                Row(Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) {
                        if (selection == STAR && visibleApps.isEmpty() && apps.isNotEmpty()) {
                            Text(
                                text = stringResource(R.string.no_favorites),
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 14.sp,
                                textAlign = TextAlign.Start,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(horizontal = 28.dp),
                            )
                        }
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                        ) {
                            items(visibleApps, key = { it.key }) { app ->
                                AppRow(
                                    app = app,
                                    isFavorite = app.key in favoriteKeys,
                                    onClick = { viewModel.launch(app) },
                                    onToggleFavorite = { viewModel.toggleFavorite(app) },
                                    onAppInfo = { viewModel.openAppInfo(app) },
                                )
                            }
                        }
                    }

                    AlphabetSidebar(
                        entries = entries,
                        selected = selection,
                        onSelect = viewModel::select,
                        onDrag = { y ->
                            dragY = y
                            if (y != null) lastDragY = y
                        },
                    )
                }

                LetterBubble(
                    visible = dragY != null,
                    letter = selection,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset {
                            val half = BubbleSize.toPx() / 2f
                            IntOffset(
                                x = -56.dp.roundToPx(),
                                y = (lastDragY - half).roundToInt(),
                            )
                        },
                )
            }
        }
    }
}

/** Indicatore grande della lettera attiva, mostrato accanto al dito durante il trascinamento. */
@Composable
private fun LetterBubble(visible: Boolean, letter: String, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.6f),
        exit = fadeOut() + scaleOut(targetScale = 0.6f),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .size(BubbleSize)
                .background(Color.White.copy(alpha = 0.92f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = letter,
                color = Color.Black,
                fontSize = 30.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}
