package com.dixieit.minimallauncher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dixieit.minimallauncher.LauncherViewModel
import com.dixieit.minimallauncher.R
import com.dixieit.minimallauncher.data.AppInfo
import com.dixieit.minimallauncher.data.STAR
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Distanza di trascinamento che apre o chiude il cassetto delle app. */
private val SwipeThreshold = 72.dp

@Composable
fun LauncherScreen(viewModel: LauncherViewModel) {
    val apps by viewModel.apps.collectAsState()
    val favoriteKeys by viewModel.favoriteKeys.collectAsState()
    val drawerOpen by viewModel.drawerOpen.collectAsState()
    val query by viewModel.query.collectAsState()
    val browsing by viewModel.browsing.collectAsState()
    val reordering by viewModel.reordering.collectAsState()

    val favorites = remember(apps, favoriteKeys) {
        val byKey = apps.associateBy { it.key }
        favoriteKeys.mapNotNull { byKey[it] }
    }

    // Il tasto Indietro non chiude mai il launcher: chiude il cassetto e torna alla home
    BackHandler(enabled = true) { viewModel.goHome() }

    val homeAlpha by animateFloatAsState(if (drawerOpen) 0f else 1f, label = "homeAlpha")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.35f)),
    ) {
        HomeContent(
            apps = apps,
            favorites = favorites,
            favoriteKeys = favoriteKeys,
            browsing = browsing,
            reordering = reordering,
            viewModel = viewModel,
            modifier = Modifier
                .alpha(homeAlpha)
                .verticalSwipe(SwipeThreshold, onSwipeUp = viewModel::openDrawer),
        )

        AnimatedVisibility(
            visible = drawerOpen,
            enter = slideInVertically { it / 3 } + fadeIn(),
            exit = slideOutVertically { it / 3 } + fadeOut(),
        ) {
            AppDrawer(
                apps = apps,
                favoriteKeys = favoriteKeys,
                query = query,
                viewModel = viewModel,
                modifier = Modifier.verticalSwipe(SwipeThreshold, onSwipeDown = viewModel::goHome),
            )
        }
    }
}

/**
 * Home: orologio, preferiti e barra delle lettere a destra.
 * Scegliendo una lettera la lista diventa quella completa, che scorre all'infinito;
 * la stella riporta ai preferiti. Uno swipe verso l'alto apre la ricerca.
 */
@Composable
private fun HomeContent(
    apps: List<AppInfo>,
    favorites: List<AppInfo>,
    favoriteKeys: List<String>,
    browsing: Boolean,
    reordering: Boolean,
    viewModel: LauncherViewModel,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val listState = rememberInfiniteListState(apps.size)
    val entries = remember(apps) { LauncherViewModel.sidebarEntries(apps) }
    val currentLetter by remember(apps, listState) {
        derivedStateOf { if (apps.isEmpty()) STAR else apps[listState.firstVisibleItemIndex % apps.size].initial }
    }

    // Y del dito sulla sidebar mentre si trascina (null = nessun trascinamento)
    var dragY by remember { mutableStateOf<Float?>(null) }
    // Ultima posizione nota: evita che l'indicatore salti in alto mentre svanisce
    var lastDragY by remember { mutableFloatStateOf(0f) }
    val selected = if (browsing) currentLetter else STAR

    val rowFor: @Composable (AppInfo) -> Unit = { app ->
        AppRow(
            app = app,
            isFavorite = app.key in favoriteKeys,
            onClick = { viewModel.launch(app) },
            onToggleFavorite = { viewModel.toggleFavorite(app) },
            onAppInfo = { viewModel.openAppInfo(app) },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            // Pressione prolungata su un'area vuota: riordina i preferiti; un tocco esce
            .pointerInput(browsing, reordering, favorites.size) {
                detectTapGestures(
                    onLongPress = {
                        if (!browsing && !reordering && favorites.size > 1) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.startReordering()
                        }
                    },
                    onTap = { if (reordering) viewModel.stopReordering() },
                )
            }
            .systemBarsPadding(),
    ) {
        ClockHeader(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 40.dp, bottom = 12.dp),
        )

        GlanceWidgets(Modifier.fillMaxWidth())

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
                    // Preferiti un po' sotto il centro, più comodi da raggiungere col pollice
                    contentAlignment = if (browsing) Alignment.CenterStart else BiasAlignment(-1f, 0.12f),
                ) {
                    if (browsing) {
                        InfiniteAppList(apps = apps, listState = listState, row = rowFor)
                    } else {
                        if (favorites.isEmpty() && apps.isNotEmpty()) {
                            Text(
                                text = stringResource(R.string.no_favorites),
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 14.sp,
                                modifier = Modifier.padding(horizontal = 28.dp),
                            )
                        }
                        if (reordering) {
                            ReorderableFavorites(
                                favorites = favorites,
                                onSwap = viewModel::swapFavorites,
                                onDone = viewModel::stopReordering,
                            )
                        } else {
                            Column { favorites.forEach { rowFor(it) } }
                        }
                    }
                }

                AlphabetSidebar(
                    entries = entries,
                    selected = selected,
                    onSelect = { entry ->
                        if (entry == STAR) {
                            viewModel.goHome()
                        } else {
                            viewModel.startBrowsing()
                            scope.launch { listState.scrollToLetter(apps, entry) }
                        }
                    },
                    onDrag = { y ->
                        dragY = y
                        if (y != null) lastDragY = y
                    },
                )
            }

            LetterBubble(
                visible = dragY != null,
                letter = selected,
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

        Icon(
            imageVector = Icons.Rounded.KeyboardArrowUp,
            contentDescription = null,
            tint = Color.White.copy(alpha = if (browsing) 0f else 0.35f),
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(bottom = 12.dp)
                .size(28.dp),
        )
    }
}

/**
 * Riconosce uno swipe verticale sull'area non occupata da elementi scorrevoli.
 * Scatta una sola volta per gesto, appena si supera [threshold].
 */
private fun Modifier.verticalSwipe(
    threshold: Dp,
    onSwipeUp: () -> Unit = {},
    onSwipeDown: () -> Unit = {},
): Modifier = this.pointerInput(Unit) {
    val limit = threshold.toPx()
    var total = 0f
    var fired = false
    detectVerticalDragGestures(
        onDragStart = {
            total = 0f
            fired = false
        },
        onVerticalDrag = { change, dragAmount ->
            change.consume()
            total += dragAmount
            if (!fired) {
                if (total < -limit) {
                    fired = true
                    change.consume()
                    onSwipeUp()
                } else if (total > limit) {
                    fired = true
                    change.consume()
                    onSwipeDown()
                }
            }
        },
    )
}

internal val BubbleSize = 64.dp

/** Indicatore grande della lettera attiva, mostrato accanto al dito durante il trascinamento. */
@Composable
internal fun LetterBubble(visible: Boolean, letter: String, modifier: Modifier = Modifier) {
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
