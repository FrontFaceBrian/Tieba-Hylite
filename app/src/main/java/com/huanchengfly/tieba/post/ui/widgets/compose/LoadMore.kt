package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.loadMoreIndicator
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@OptIn(FlowPreview::class)
@Composable
fun LoadMoreLayout(
    isLoading: Boolean,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier,
    enableLoadMore: Boolean = true,
    loadEnd: Boolean = false,
    indicator: @Composable (Boolean, Boolean, Boolean) -> Unit = { loading, end, willLoad ->
        DefaultIndicator(
            isLoading = loading,
            loadEnd = end,
            willLoad = willLoad
        )
    },
    lazyListState: LazyListState? = null,
    isEmpty: Boolean = lazyListState?.layoutInfo?.totalItemsCount == 0,
    preloadCount: Int = 3,
    content: @Composable () -> Unit,
) {
    val curOnLoadMore by rememberUpdatedState(newValue = onLoadMore)
    var lastTriggerTime by remember { mutableLongStateOf(0L) }
    val loadMoreFlow = remember {
        MutableSharedFlow<Long>(
            extraBufferCapacity = 1,
            onBufferOverflow = BufferOverflow.DROP_LATEST
        )
    }
    val coroutineScope = rememberCoroutineScope()
    DisposableEffect(Unit) {
        val job = coroutineScope.launch {
            loadMoreFlow
                .sample(500)
                .collect {
                    curOnLoadMore()
                    lastTriggerTime = it
                }
        }

        onDispose { job.cancel() }
    }

    val canLoadMore = remember(enableLoadMore, loadEnd) { enableLoadMore && !loadEnd }
    val curIsEmpty by rememberUpdatedState(newValue = isEmpty)
    val curIsLoading by rememberUpdatedState(newValue = isLoading)
    val curCanLoadMore by rememberUpdatedState(newValue = canLoadMore)
    val curPreloadCount by rememberUpdatedState(newValue = preloadCount)

    // 处理列表滚动到底部时自动加载更多
    val curLazyListState by rememberUpdatedState(newValue = lazyListState)
    LaunchedEffect(curLazyListState) {
        curLazyListState?.let { state ->
            snapshotFlow {
                // Phase 214: !curIsLoading is part of the
                // observed value on purpose: when a load
                // finishes while the viewport is still
                // inside the preload range, the value flips
                // back to true and the next page chains in.
                // Without it the flow stayed true forever
                // after a no-growth load and nothing ever
                // triggered again.
                val shouldPreload =
                    !curIsEmpty && curCanLoadMore && curPreloadCount > 0 && !curIsLoading
                val isInPreloadRange =
                    state.firstVisibleItemIndex + state.layoutInfo.visibleItemsInfo.size - 1 >= state.layoutInfo.totalItemsCount - curPreloadCount
                shouldPreload && isInPreloadRange && state.layoutInfo.totalItemsCount > 0
            }
                .distinctUntilChanged()
                .collect {
                    if (it && !curIsLoading) {
                        coroutineScope.launch {
                            loadMoreFlow.emit(System.currentTimeMillis())
                        }
                    }
                }
        }
    }

    // Phase 29: no nested-scroll/swipeable interception anymore. It used
    // to eat the edge deltas (killing the lists' overscroll bounce); load
    // more is now purely distance-triggered by the preload snapshotFlow
    // above, and the indicator simply shows while loading / at the end.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(modifier)
    ) {
        content()

        Box(modifier = Modifier.align(Alignment.BottomCenter)) {
            // Phase 83: the "no more" end pill is gone at the
            // user's request; the indicator only shows while
            // a load is actually running.
            if (enableLoadMore && isLoading) {
                indicator(isLoading, loadEnd, false)
            }
        }
    }
}

@Composable
fun DefaultIndicator(
    isLoading: Boolean,
    loadEnd: Boolean,
    willLoad: Boolean,
    loadingText: String = stringResource(id = R.string.text_loading),
    loadEndText: String = stringResource(id = R.string.no_more),
    pullToLoadText: String = stringResource(id = R.string.pull_to_load),
    releaseToLoadText: String = stringResource(id = R.string.release_to_load),
) {
    Surface(
        shadowElevation = 8.dp,
        shape = RoundedCornerShape(100),
        color = ExtendedTheme.colors.loadMoreIndicator,
        contentColor = ExtendedTheme.colors.text
    ) {
        Row(
            modifier = Modifier
                .height(IntrinsicSize.Min)
                .padding(10.dp)
                .animateContentSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    size = 24.dp,
                    strokeWidth = 3.dp,
                    colors = ProgressIndicatorDefaults.progressIndicatorColors(
                        foregroundColor = ExtendedTheme.colors.primary,
                        // Material indicator had a transparent track.
                        backgroundColor = Color.Transparent
                    )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = loadingText, style = MiuixTheme.textStyles.body2, modifier = Modifier.padding(horizontal = 8.dp))
            } else if (loadEnd) {
                Text(text = loadEndText, style = MiuixTheme.textStyles.body2, modifier = Modifier.padding(horizontal = 8.dp))
            } else {
                Text(
                    text = if (willLoad) releaseToLoadText else pullToLoadText,
                    style = MiuixTheme.textStyles.body2,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }
    }
}
