package com.weilan.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.weilan.app.ui.FeedFilter
import com.weilan.app.ui.FeedSegment
import com.weilan.app.ui.WeilanUiState
import com.weilan.app.ui.WeilanViewModel
import com.weilan.app.ui.components.WeiboPostCard
import com.weilan.app.ui.theme.LocalWeilanColors
import com.weilan.app.ui.theme.WeilanRadius
import kotlinx.coroutines.flow.distinctUntilChanged

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: WeilanUiState,
    viewModel: WeilanViewModel
) {
    val colors = LocalWeilanColors.current
    var filterMenuExpanded by remember { mutableStateOf(false) }
    val isFiltered = state.feedFilter != FeedFilter.ALL
    val listState = rememberLazyListState()

    LaunchedEffect(state.homeScrollToTopSignal) {
        if (state.homeScrollToTopSignal > 0) {
            listState.scrollToItem(0)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        // Glass-tinted Top Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.glass)
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Segmented Pill Switcher
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.surface2)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    FeedSegment.entries.forEach { seg ->
                        val selected = state.feedSegment == seg
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (selected) colors.surface else colors.surface2)
                                .clickable { viewModel.selectFeedSegment(seg) }
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = seg.label,
                                color = if (selected) colors.textPrimary else colors.textSecondary,
                                fontSize = 12.5.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            )
                        }
                    }
                }

                // Top-Right Actions: Filter + Global Search
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(if (isFiltered) colors.accentSoft else colors.surface2)
                                .clickable { filterMenuExpanded = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FilterList,
                                contentDescription = "信息流筛选",
                                tint = if (isFiltered) colors.accent else colors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            if (isFiltered) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(colors.accent)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = filterMenuExpanded,
                            onDismissRequest = { filterMenuExpanded = false },
                            containerColor = colors.surface,
                            shape = WeilanRadius.SheetShape
                        ) {
                            FeedFilter.entries.forEach { filter ->
                                val active = state.feedFilter == filter
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                text = filter.label,
                                                color = if (active) colors.accentText else colors.textPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = filter.desc,
                                                color = colors.textTertiary,
                                                fontSize = 10.5.sp
                                            )
                                        }
                                    },
                                    trailingIcon = if (active) {
                                        {
                                            Icon(
                                                Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = colors.accent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    onClick = {
                                        viewModel.selectFeedFilter(filter)
                                        filterMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(colors.surface2)
                            .clickable { viewModel.openSearchOverlay() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "搜索与热搜榜",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 0.7.dp, color = colors.border)
            // 仅在非下拉手势触发的静默刷新（如冷启动同步、双击底栏刷新）时显示顶部条形进度条
            if (state.isRefreshingFeed && !state.isPullRefreshingFeed && state.isLoggedIn) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp),
                    color = colors.accent,
                    trackColor = colors.surface2
                )
            }
        }

        // Feed List with Pull-to-Refresh
        if (!state.isLoggedIn) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("欢迎使用微澜", color = colors.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("登录你的微博账号即可同步真实关注时间线", color = colors.textTertiary, fontSize = 13.sp)
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.accent)
                            .clickable { viewModel.openLoginScreen() }
                            .padding(horizontal = 22.dp, vertical = 10.dp)
                    ) {
                        Text("登录微博账号", color = colors.accentOn, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            return
        }

        val posts = state.filteredPosts

        // Restore exact scroll anchor (postId + pixel offset) after cold start / process kill
        LaunchedEffect(posts, state.pendingRestoreAnchor) {
            val anchor = state.pendingRestoreAnchor ?: return@LaunchedEffect
            if (posts.isEmpty()) return@LaunchedEffect
            val targetIdx = posts.indexOfFirst { it.id == anchor.first }
            if (targetIdx >= 0) {
                listState.scrollToItem(targetIdx, anchor.second.coerceAtLeast(0))
            }
            viewModel.consumePendingRestoreAnchor()
        }

        // Persist current reading anchor whenever scrolling settles or leaving screen
        LaunchedEffect(listState, posts) {
            snapshotFlow { listState.isScrollInProgress }
                .distinctUntilChanged()
                .collect { inProgress ->
                    if (!inProgress && posts.isNotEmpty() && state.pendingRestoreAnchor == null) {
                        val idx = listState.firstVisibleItemIndex.coerceIn(0, posts.lastIndex)
                        val anchorPost = posts[idx]
                        viewModel.saveHomeScrollAnchor(anchorPost.id, listState.firstVisibleItemScrollOffset)
                    }
                }
        }
        DisposableEffect(posts) {
            onDispose {
                if (posts.isNotEmpty() && state.pendingRestoreAnchor == null) {
                    val idx = listState.firstVisibleItemIndex.coerceIn(0, posts.lastIndex)
                    viewModel.saveHomeScrollAnchor(posts[idx].id, listState.firstVisibleItemScrollOffset)
                }
            }
        }

        LaunchedEffect(
            listState,
            posts.size,
            state.nextMaxId,
            state.isLoadingMore,
            state.isRefreshingFeed,
            state.loadMoreFailed,
            state.customSettings.preloadFeed
        ) {
            snapshotFlow {
                val info = listState.layoutInfo
                val total = info.totalItemsCount
                val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: -1
                val threshold = if (state.customSettings.preloadFeed) 5 else 2
                total > 0 && lastVisible >= total - threshold
            }
                .distinctUntilChanged()
                .collect { nearBottom ->
                    if (nearBottom &&
                        posts.isNotEmpty() &&
                        !state.nextMaxId.isNullOrBlank() &&
                        !state.isLoadingMore &&
                        !state.isRefreshingFeed &&
                        !state.loadMoreFailed
                    ) {
                        viewModel.loadMoreTimeline()
                    }
                }
        }

        // Scroll-aware Dock auto-hide
        LaunchedEffect(listState, state.customSettings.hideDockOnScroll) {
            if (!state.customSettings.hideDockOnScroll) {
                viewModel.setDockHiddenByScroll(false)
                return@LaunchedEffect
            }
            var prevIndex = 0
            var prevOffset = 0
            snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
                .collect { (idx, off) ->
                    val scrollingDown = idx > prevIndex || (idx == prevIndex && off > prevOffset + 24)
                    val scrollingUp = idx < prevIndex || (idx == prevIndex && off < prevOffset - 24)
                    if (scrollingDown && idx >= 1) viewModel.setDockHiddenByScroll(true)
                    else if (scrollingUp || idx == 0) viewModel.setDockHiddenByScroll(false)
                    prevIndex = idx
                    prevOffset = off
                }
        }

        PullToRefreshBox(
            isRefreshing = state.isPullRefreshingFeed,
            onRefresh = { viewModel.refreshTimeline(fromPullGesture = true) },
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 112.dp)
            ) {
                if (posts.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (state.isRefreshingFeed) "正在加载关注时间线…" else "当前筛选或屏蔽条件下暂无微博，下拉可刷新",
                                color = colors.textTertiary,
                                fontSize = 13.sp
                            )
                        }
                    }
                } else {
                    items(posts, key = { it.id }) { post ->
                        if (state.lastReadDividerBeforePostId != null && post.id == state.lastReadDividerBeforePostId) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.selectTab(com.weilan.app.ui.MainTab.HOME)
                                    }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                HorizontalDivider(
                                    modifier = Modifier.weight(1f),
                                    thickness = 0.7.dp,
                                    color = colors.divider
                                )
                                Text(
                                    text = "上次看到这里 · 点击刷新",
                                    color = colors.textTertiary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                )
                                HorizontalDivider(
                                    modifier = Modifier.weight(1f),
                                    thickness = 0.7.dp,
                                    color = colors.divider
                                )
                            }
                        }
                        WeiboPostCard(
                            post = post,
                            onPostClick = { viewModel.openDetail(post.id) },
                            onQuoteClick = { post.quote?.let { viewModel.openQuoteDetail(it) } },
                            onAvatarClick = { viewModel.handleAvatarClick(post.authorUid, post.author, post.isLive, post.liveRoomUrl) },
                            onExpandText = { viewModel.expandLongText(post.id, isQuote = false) },
                            onExpandQuoteText = { viewModel.expandLongText(post.id, isQuote = true) },
                            onImageClick = { idx -> viewModel.openLightbox(post.id, idx) },
                            onQuoteImageClick = { idx -> viewModel.openLightbox(post.id, idx, isQuoteMedia = true) },
                            onVideoClick = { viewModel.openVideo(post.id) },
                            onLikeClick = { viewModel.toggleLike(post.id) },
                            onRepostClick = {
                                if (state.customSettings.enableFastRepost) viewModel.submitRepost(post.id, "")
                                else viewModel.repost(post.id)
                            },
                            onBookmarkClick = { viewModel.toggleBookmark(post.id) },
                            onMoreClick = { viewModel.openPostMenu(post.id) },
                            requireLongPressLike = state.customSettings.longPressLike,
                            onLongPressHint = { viewModel.showToast("已开启防误触：请长按点赞") }
                        )
                    }
                }

                if (posts.isNotEmpty()) {
                    item(key = "load-more-footer") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                state.isLoadingMore -> {
                                    Surface(
                                        shape = WeilanRadius.CardShape,
                                        color = colors.surface,
                                        border = BorderStroke(1.dp, colors.border),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = WeilanRadius.CardHorizontalMargin)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(15.dp),
                                                    strokeWidth = 2.dp,
                                                    color = colors.accent
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = "正在加载更多微博…",
                                                    color = colors.textSecondary,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                            LinearProgressIndicator(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(3.dp)
                                                    .clip(CircleShape),
                                                color = colors.accent,
                                                trackColor = colors.surface2
                                            )
                                        }
                                    }
                                }
                                state.loadMoreFailed && !state.nextMaxId.isNullOrBlank() -> {
                                    Surface(
                                        shape = WeilanRadius.InnerShape,
                                        color = colors.surface,
                                        border = BorderStroke(1.dp, colors.border),
                                        modifier = Modifier.clickable { viewModel.loadMoreTimeline() }
                                    ) {
                                        Text(
                                            text = "加载失败，点击重试",
                                            color = colors.accentText,
                                            fontSize = 12.sp,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                                !state.nextMaxId.isNullOrBlank() -> {
                                    Text(
                                        text = "继续滑动自动加载更多…",
                                        color = colors.textTertiary,
                                        fontSize = 11.5.sp
                                    )
                                }
                                else -> {
                                    Text(
                                        text = "— 已加载全部微博 —",
                                        color = colors.textTertiary,
                                        fontSize = 11.5.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
