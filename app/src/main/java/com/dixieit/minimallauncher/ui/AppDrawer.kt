package com.dixieit.minimallauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dixieit.minimallauncher.LauncherViewModel
import com.dixieit.minimallauncher.R
import com.dixieit.minimallauncher.data.AppInfo

private val DrawerBackground = Color(0xE6000000)
private val FieldBackground = Color(0xFF1C1C1E)

/**
 * Cassetto aperto con lo swipe verso l'alto: barra di ricerca in cima e, sotto,
 * tutte le app in una lista verticale continua che ricomincia da capo (A → Z → A …).
 */
@Composable
fun AppDrawer(
    apps: List<AppInfo>,
    favoriteKeys: List<String>,
    query: String,
    viewModel: LauncherViewModel,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboard?.show()
    }

    val results = remember(apps, query) { LauncherViewModel.search(apps, query) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DrawerBackground)
            .systemBarsPadding()
            .imePadding(),
    ) {
        SearchField(
            query = query,
            onQueryChange = viewModel::setQuery,
            onGo = { results.firstOrNull()?.let(viewModel::launch) },
            focusRequester = focusRequester,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp),
        )

        val rowFor: @Composable (AppInfo) -> Unit = { app ->
            AppRow(
                app = app,
                isFavorite = app.key in favoriteKeys,
                onClick = { viewModel.launch(app) },
                onToggleFavorite = { viewModel.toggleFavorite(app) },
                onAppInfo = { viewModel.openAppInfo(app) },
            )
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                query.isNotBlank() && results.isEmpty() -> Text(
                    text = stringResource(R.string.no_results),
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 16.dp),
                )
                query.isNotBlank() -> LazyColumn(Modifier.fillMaxSize()) {
                    items(results, key = { it.key }) { rowFor(it) }
                }
                else -> InfiniteAppList(
                    apps = apps,
                    listState = rememberInfiniteListState(apps.size),
                    onScrollStart = {
                        focusManager.clearFocus()
                        keyboard?.hide()
                    },
                    row = rowFor,
                )
            }
        }
    }
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onGo: () -> Unit,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        textStyle = TextStyle(color = Color.White, fontSize = 17.sp),
        cursorBrush = SolidColor(Color.White),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go, autoCorrectEnabled = false),
        keyboardActions = KeyboardActions(onGo = { onGo() }),
        modifier = modifier
            .fillMaxWidth()
            .focusRequester(focusRequester),
        decorationBox = { inner ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(FieldBackground)
                    .padding(start = 18.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.55f),
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(12.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.search_hint),
                            color = Color.White.copy(alpha = 0.4f),
                            fontSize = 17.sp,
                        )
                    }
                    inner()
                }
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.7f),
                        )
                    }
                }
            }
        },
    )
}

/** Quante volte la lista viene "ripetuta": abbastanza da non arrivare mai a un bordo. */
internal const val LOOPS = 2_000

/** Stato di una lista infinita: parte a metà della lista "ripetuta", allineata alla prima app. */
@Composable
internal fun rememberInfiniteListState(appCount: Int): LazyListState =
    remember(appCount) { LazyListState(firstVisibleItemIndex = appCount * (LOOPS / 2)) }

/** Scorre la lista infinita alla prima app con l'iniziale [letter], nel giro corrente. */
internal suspend fun LazyListState.scrollToLetter(apps: List<AppInfo>, letter: String) {
    val n = apps.size
    if (n == 0) return
    val offset = apps.indexOfFirst { it.initial == letter }.takeIf { it >= 0 } ?: return
    val current = firstVisibleItemIndex
    scrollToItem(current - current % n + offset)
}

/**
 * Lista di tutte le app che scorre all'infinito in verticale:
 * dopo l'ultima app ricomincia dalla prima.
 */
@Composable
internal fun InfiniteAppList(
    apps: List<AppInfo>,
    listState: LazyListState,
    row: @Composable (AppInfo) -> Unit,
    modifier: Modifier = Modifier,
    onScrollStart: () -> Unit = {},
) {
    val n = apps.size
    if (n == 0) return

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) onScrollStart()
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        items(count = n * LOOPS, key = { it }) { index -> row(apps[index % n]) }
    }
}
