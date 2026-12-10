package com.weilan.app.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.weilan.app.data.ALL_AVAILABLE_HOT_CHANNELS
import com.weilan.app.ui.WeilanUiState
import com.weilan.app.ui.WeilanViewModel
import com.weilan.app.ui.components.WeiboPostCard
import com.weilan.app.ui.theme.LocalWeilanColors
import com.weilan.app.ui.theme.WeilanRadius
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * 热门算法流页面：
 * 单层一体化毛玻璃顶栏（左侧横向可滑频道 + 右侧「+」频道管理与「🔍」全局搜索入口），
 * 零双横线、零缝隙，与首页顶栏等高对齐。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DiscoverScreen(
    state: WeilanUiState,
    viewModel: WeilanViewModel
) {
    val colors = LocalWeilanColors.current
    val listState = rememberLazyListState()
    var showChannelSheet by remember { mutableStateOf(false) }

    val channels = state.customSettings.hotChannels.ifEmpty { listOf("推荐") }
    val posts = state.filteredHotPosts

    // Preload next page near bottom
    LaunchedEffect(listState, posts.size, state.isLoadingMoreHotFeed, state.isRefreshingHotFeed, state.customSettings.preloadFeed) {
        snapshotFlow {
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            val threshold = if (state.customSettings.preloadFeed) 5 else 2
            total > 0 && lastVisible >= total - threshold
        }
            .distinctUntilChanged()
            .collect { nearBottom ->
                if (nearBottom && !state.isLoadingMoreHotFeed && !state.isRefreshingHotFeed) {
                    viewModel.loadMoreHotFeed()
                }
            }
    }

    // Optional scroll-aware Dock hide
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        // Unified Single-Row Frosted Top Bar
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
                    .padding(start = 10.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    channels.forEach { ch ->
                        val selected = state.activeHotChannel == ch
                        Column(
                            modifier = Modifier
                                .clip(WeilanRadius.InnerShape)
                                .clickable { viewModel.selectHotChannel(ch) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = ch,
                                color = if (selected) colors.textPrimary else colors.textTertiary,
                                fontSize = if (selected) 15.5.sp else 13.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                            Spacer(Modifier.height(3.dp))
                            Box(
                                modifier = Modifier
                                    .width(16.dp)
                                    .height(2.5.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) colors.accent else colors.canvas.copy(alpha = 0f))
                            )
                        }
                    }
                }

                // Channel Manager (+)
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colors.surface2)
                        .clickable { showChannelSheet = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "管理频道",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Global Search Icon (🔍)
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
            HorizontalDivider(thickness = 0.7.dp, color = colors.border)
            // 下拉刷新时仅保留圆形旋转 Loading，非手势静默刷新（如切频道）才显示顶部条形进度条
            if (state.isRefreshingHotFeed && !state.isPullRefreshingHotFeed) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(2.dp),
                    color = colors.accent,
                    trackColor = colors.surface2
                )
            }
        }

        // Algorithmic Hot Feed Body
        PullToRefreshBox(
            isRefreshing = state.isPullRefreshingHotFeed,
            onRefresh = { viewModel.refreshHotFeed(silent = false, fromPullGesture = true) },
            modifier = Modifier.fillMaxSize()
        ) {
            if (posts.isEmpty() && state.isRefreshingHotFeed) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            color = colors.accent,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "正在加载「${state.activeHotChannel}」热门微博…",
                            color = colors.textTertiary,
                            fontSize = 12.sp
                        )
                    }
                }
            } else if (posts.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("暂无「${state.activeHotChannel}」热门微博", color = colors.textTertiary, fontSize = 13.sp)
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.accentSoft)
                                .clickable { viewModel.refreshHotFeed(silent = false) }
                                .padding(horizontal = 16.dp, vertical = 7.dp)
                        ) {
                            Text("点击刷新", color = colors.accentText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 112.dp)
                ) {
                    items(posts, key = { "hot_${state.activeHotChannel}_${it.id}" }) { post ->
                        WeiboPostCard(
                            post = post,
                            onPostClick = { viewModel.openDetail(post.id) },
                            onQuoteClick = { post.quote?.let { viewModel.openQuoteDetail(it) } },
                            onAvatarClick = { viewModel.handleAvatarClick(post.authorUid, post.author, post.isLive, post.liveRoomUrl) },
                            onImageClick = { idx -> viewModel.openLightbox(post.id, idx) },
                            onQuoteImageClick = { idx -> viewModel.openLightbox(post.id, idx, isQuoteMedia = true) },
                            onVideoClick = { viewModel.openVideo(post.id) },
                            onExpandText = { viewModel.expandLongText(post.id, isQuote = false) },
                            onExpandQuoteText = { viewModel.expandLongText(post.id, isQuote = true) },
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
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (state.isLoadingMoreHotFeed) {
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
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                color = colors.accent,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text("正在加载更多热门微博…", color = colors.textSecondary, fontSize = 12.sp)
                                        }
                                        LinearProgressIndicator(
                                            modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape),
                                            color = colors.accent,
                                            trackColor = colors.surface2
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = "点击加载更多",
                                    color = colors.textTertiary,
                                    fontSize = 12.sp,
                                    modifier = Modifier.clickable { viewModel.loadMoreHotFeed() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Channel Customization Bottom Sheet (persisted to DataStore)
    if (showChannelSheet) {
        ModalBottomSheet(
            onDismissRequest = { showChannelSheet = false },
            containerColor = colors.surface,
            shape = WeilanRadius.SheetTopShape
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("热门频道管理", color = colors.textPrimary, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                        Text("点击增减你关注的频道，自动本地保存", color = colors.textTertiary, fontSize = 11.5.sp)
                    }
                    Text(
                        text = "完成",
                        color = colors.accentText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { showChannelSheet = false }
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ALL_AVAILABLE_HOT_CHANNELS.forEach { ch ->
                        val enabled = ch in channels
                        val locked = ch == "推荐"
                        Row(
                            modifier = Modifier
                                .clip(WeilanRadius.CardShape)
                                .background(if (enabled) colors.accentSoft else colors.surface2)
                                .clickable(enabled = !locked) {
                                    val next = if (enabled) channels - ch else channels + ch
                                    viewModel.updateHotChannels(next)
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = ch,
                                color = if (enabled) colors.accentText else colors.textSecondary,
                                fontSize = 12.5.sp,
                                fontWeight = if (enabled) FontWeight.SemiBold else FontWeight.Medium
                            )
                            if (enabled) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(14.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = colors.textTertiary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 独立全站搜索与无广告实时热搜页（由首页/热门页右上角搜索图标打开）
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GlobalSearchOverlayScreen(
    state: WeilanUiState,
    viewModel: WeilanViewModel
) {
    val colors = LocalWeilanColors.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var searchFocused by remember { mutableStateOf(false) }

    fun submitSearch(query: String = state.searchQuery) {
        if (query.isBlank()) return
        focusManager.clearFocus()
        keyboardController?.hide()
        viewModel.executeSearch(query)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        // Top Search Bar with Back Arrow
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.glass)
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colors.surface2)
                        .clickable {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            viewModel.closeSearchOverlay()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowBackIosNew,
                        contentDescription = "返回",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(CircleShape)
                        .background(colors.surface2)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Search, "搜索", tint = colors.textTertiary, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(7.dp))
                    BasicTextField(
                        value = state.searchQuery,
                        onValueChange = { viewModel.updateSearchQuery(it) },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = colors.textPrimary,
                            fontSize = 13.5.sp,
                            lineHeight = 18.sp
                        ),
                        cursorBrush = SolidColor(colors.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { submitSearch() }),
                        modifier = Modifier
                            .weight(1f)
                            .onFocusChanged { searchFocused = it.isFocused },
                        decorationBox = { innerTextField ->
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (state.searchQuery.isEmpty()) {
                                    Text(
                                        text = "搜索微博、话题或博主，回车直达…",
                                        color = colors.textTertiary,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )
                    if (state.searchQuery.isNotEmpty()) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "清除",
                            tint = colors.textTertiary,
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .clickable { viewModel.clearSearch() }
                        )
                    }
                }

                if (state.searchQuery.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .height(38.dp)
                            .clip(CircleShape)
                            .background(colors.accent)
                            .clickable { submitSearch() }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("搜索", color = colors.accentOn, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            HorizontalDivider(thickness = 0.7.dp, color = colors.border)
        }

        val searchResults = state.searchResults
        if (searchResults != null || state.isSearching) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 36.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (state.isSearching) "正在搜索「${state.searchQuery}」…"
                            else "「${state.searchQuery}」相关微博 (${searchResults?.size ?: 0})",
                            color = colors.textSecondary,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "返回热搜",
                            color = colors.accentText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                viewModel.clearSearch()
                            }
                        )
                    }
                }
                if (state.isSearching && searchResults.isNullOrEmpty()) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = colors.accent, strokeWidth = 2.5.dp, modifier = Modifier.size(28.dp))
                        }
                    }
                } else if (searchResults.isNullOrEmpty()) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("未找到相关微博", color = colors.textTertiary, fontSize = 13.sp)
                        }
                    }
                } else {
                    items(searchResults, key = { "search_${it.id}" }) { post ->
                        WeiboPostCard(
                            post = post,
                            onPostClick = { viewModel.openDetail(post.id) },
                            onQuoteClick = { post.quote?.let { viewModel.openQuoteDetail(it) } },
                            onAvatarClick = { viewModel.handleAvatarClick(post.authorUid, post.author, post.isLive, post.liveRoomUrl) },
                            onImageClick = { idx -> viewModel.openLightbox(post.id, idx) },
                            onQuoteImageClick = { idx -> viewModel.openLightbox(post.id, idx, isQuoteMedia = true) },
                            onVideoClick = { viewModel.openVideo(post.id) },
                            onExpandText = { viewModel.expandLongText(post.id, isQuote = false) },
                            onExpandQuoteText = { viewModel.expandLongText(post.id, isQuote = true) },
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
            }
        } else {
            PullToRefreshBox(
                isRefreshing = state.isRefreshingHot,
                onRefresh = { viewModel.refreshHotSearch(silent = false) },
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (state.searchHistory.isNotEmpty()) {
                        item {
                            Surface(
                                shape = WeilanRadius.CardShape,
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Rounded.History, null, tint = colors.textTertiary, modifier = Modifier.size(15.dp))
                                            Text("搜索历史", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                        Row(
                                            modifier = Modifier
                                                .clip(WeilanRadius.TagShape)
                                                .clickable { viewModel.clearSearchHistory() }
                                                .padding(horizontal = 6.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(Icons.Outlined.DeleteOutline, "清空历史", tint = colors.textTertiary, modifier = Modifier.size(14.dp))
                                            Text("清空", color = colors.textTertiary, fontSize = 11.5.sp)
                                        }
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        state.searchHistory.forEach { kw ->
                                            Row(
                                                modifier = Modifier
                                                    .clip(WeilanRadius.TagShape)
                                                    .background(colors.surface2)
                                                    .clickable { submitSearch(kw) }
                                                    .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = kw,
                                                    color = colors.textPrimary,
                                                    fontSize = 12.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.widthIn(max = 180.dp)
                                                )
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "删除历史",
                                                    tint = colors.textTertiary,
                                                    modifier = Modifier
                                                        .size(14.dp)
                                                        .clip(CircleShape)
                                                        .clickable { viewModel.removeSearchHistoryItem(kw) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Ad-Free Hot Search Board (respects hideHotSearchBoard setting)
                    if (!state.customSettings.hideHotSearchBoard) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                state.hotBoardTabs.forEach { board ->
                                    val selected = state.activeHotBoard.containerId == board.containerId
                                    Surface(
                                        shape = WeilanRadius.CardShape,
                                        color = if (selected) colors.accent else colors.surface,
                                        border = if (selected) null else BorderStroke(1.dp, colors.border),
                                        modifier = Modifier.clickable { viewModel.selectHotBoardTab(board) }
                                    ) {
                                        Text(
                                            text = board.title,
                                            color = if (selected) colors.accentOn else colors.textSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Surface(
                                shape = WeilanRadius.CardShape,
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.accent)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = "实时热搜 · ${state.activeHotBoard.title}",
                                                color = colors.textPrimary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text("极简无广告榜", color = colors.textTertiary, fontSize = 11.sp)
                                    }
                                    Spacer(Modifier.height(10.dp))

                                    val showSkeleton = state.hotList.isEmpty() && state.isRefreshingHot
                                    Crossfade(
                                        targetState = showSkeleton,
                                        animationSpec = tween(durationMillis = 220),
                                        label = "hotListCrossfade"
                                    ) { isSkeleton ->
                                        if (isSkeleton) {
                                            HotSearchSkeletonList()
                                        } else if (state.hotList.isEmpty()) {
                                            Box(
                                                modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("下拉刷新获取实时热搜", color = colors.textTertiary, fontSize = 12.5.sp)
                                            }
                                        } else {
                                            Column {
                                                state.hotList.forEachIndexed { idx, item ->
                                                    if (idx > 0) HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clickable { submitSearch(item.title) }
                                                            .padding(vertical = 10.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = "${item.rank}",
                                                            color = if (item.rank <= 3) colors.accent else colors.textTertiary,
                                                            fontSize = 14.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.width(26.dp)
                                                        )
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                                Text(
                                                                    text = item.title,
                                                                    color = colors.textPrimary,
                                                                    fontSize = 13.5.sp,
                                                                    fontWeight = FontWeight.Medium,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                    modifier = Modifier.weight(1f, fill = false)
                                                                )
                                                                if (item.tag.isNotEmpty()) {
                                                                    Spacer(Modifier.width(6.dp))
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .clip(WeilanRadius.MicroShape)
                                                                            .background(colors.accentSoft)
                                                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                                                    ) {
                                                                        Text(
                                                                            text = item.tag,
                                                                            color = colors.accentText,
                                                                            fontSize = 10.sp,
                                                                            fontWeight = FontWeight.SemiBold
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                            Spacer(Modifier.height(5.dp))
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                            ) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .weight(1f)
                                                                        .height(4.dp)
                                                                        .clip(CircleShape)
                                                                        .background(colors.surface2)
                                                                ) {
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .fillMaxWidth(item.percent)
                                                                            .height(4.dp)
                                                                            .clip(CircleShape)
                                                                            .background(
                                                                                if (item.rank <= 3) colors.accent
                                                                                else colors.textTertiary.copy(alpha = 0.4f)
                                                                            )
                                                                    )
                                                                }
                                                                if (item.heat.isNotBlank()) {
                                                                    Text(item.heat, color = colors.textTertiary, fontSize = 10.5.sp)
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HotSearchSkeletonList() {
    val colors = LocalWeilanColors.current
    val transition = rememberInfiniteTransition(label = "hotSearchShimmer")
    val shimmerX by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerOffset"
    )
    val shimmerBrush = Brush.linearGradient(
        colors = listOf(colors.surface2, colors.surface2.copy(alpha = 0.45f), colors.surface2),
        start = Offset(shimmerX, 0f),
        end = Offset(shimmerX + 260f, 80f)
    )
    val titleFractions = listOf(0.84f, 0.72f, 0.90f, 0.66f, 0.78f, 0.70f, 0.86f, 0.62f)
    val heatFractions = listOf(0.92f, 0.78f, 0.70f, 0.60f, 0.52f, 0.44f, 0.36f, 0.30f)

    Column {
        titleFractions.forEachIndexed { idx, titleFraction ->
            if (idx > 0) HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(width = 16.dp, height = 14.dp).clip(WeilanRadius.MicroShape).background(shimmerBrush))
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Box(modifier = Modifier.fillMaxWidth(titleFraction).height(14.dp).clip(WeilanRadius.MicroShape).background(shimmerBrush))
                    Spacer(Modifier.height(7.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.weight(1f).height(4.dp).clip(CircleShape).background(colors.surface2)) {
                            Box(modifier = Modifier.fillMaxWidth(heatFractions[idx]).height(4.dp).clip(CircleShape).background(shimmerBrush))
                        }
                        Box(modifier = Modifier.size(width = 36.dp, height = 10.dp).clip(WeilanRadius.MicroShape).background(shimmerBrush))
                    }
                }
            }
        }
    }
}
