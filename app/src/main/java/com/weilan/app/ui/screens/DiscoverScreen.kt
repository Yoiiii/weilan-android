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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.weilan.app.ui.WeilanUiState
import com.weilan.app.ui.WeilanViewModel
import com.weilan.app.ui.components.WeiboPostCard
import com.weilan.app.ui.theme.LocalWeilanColors
import com.weilan.app.ui.theme.WeilanRadius

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DiscoverScreen(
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

    LaunchedEffect(state.searchQuery, state.searchResults, state.isSearching) {
        if (state.searchQuery.isEmpty() && state.searchResults == null && !state.isSearching && !searchFocused) {
            keyboardController?.hide()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        // Real Search Bar Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.glass)
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(CircleShape)
                        .background(colors.surface2)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Search, "搜索", tint = colors.textTertiary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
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
                                        text = "搜索微博、话题或关键词，回车直达…",
                                        color = colors.textTertiary,
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp,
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
                            .height(42.dp)
                            .clip(CircleShape)
                            .background(colors.accent)
                            .clickable { submitSearch() }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "搜索",
                            color = colors.accentOn,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 0.7.dp, color = colors.border)
        }

        // Search Results Mode vs Search History + Hot Search Mode
        val searchResults = state.searchResults
        if (searchResults != null || state.isSearching) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 112.dp)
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
                            text = if (state.isSearching) {
                                "正在搜索「${state.searchQuery}」…"
                            } else {
                                "「${state.searchQuery}」相关微博 (${searchResults?.size ?: 0})"
                            },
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = colors.accent,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                } else if (searchResults.isNullOrEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("未找到相关微博，请尝试其他关键词", color = colors.textTertiary, fontSize = 13.sp)
                        }
                    }
                } else {
                    items(searchResults, key = { it.id }) { post ->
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
                            onRepostClick = { viewModel.repost(post.id) },
                            onBookmarkClick = { viewModel.toggleBookmark(post.id) },
                            onMoreClick = { viewModel.openPostMenu(post.id) }
                        )
                    }
                }
            }
        } else {
            PullToRefreshBox(
                isRefreshing = state.isRefreshingHot,
                onRefresh = { viewModel.refreshHotSearch() },
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Search History Section (shown whenever history exists or search box is focused)
                    if (state.searchHistory.isNotEmpty() || searchFocused) {
                        item(key = "search-history") {
                            Surface(
                                shape = WeilanRadius.CardShape,
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(WeilanRadius.CardInnerPadding),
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
                                            Icon(
                                                imageVector = Icons.Rounded.History,
                                                contentDescription = null,
                                                tint = colors.accentText,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "搜索历史",
                                                color = colors.textPrimary,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        if (state.searchHistory.isNotEmpty()) {
                                            Row(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .clickable { viewModel.clearSearchHistory() }
                                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.DeleteOutline,
                                                    contentDescription = "清空搜索历史",
                                                    tint = colors.textTertiary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = "清空",
                                                    color = colors.textTertiary,
                                                    fontSize = 11.5.sp
                                                )
                                            }
                                        }
                                    }

                                    if (state.searchHistory.isEmpty()) {
                                        Text(
                                            text = "暂无搜索历史，输入关键词或点击下方热搜即可记录",
                                            color = colors.textTertiary,
                                            fontSize = 12.sp
                                        )
                                    } else {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            state.searchHistory.forEach { keyword ->
                                                Row(
                                                    modifier = Modifier
                                                        .clip(WeilanRadius.TagShape)
                                                        .background(colors.surface2)
                                                        .clickable { submitSearch(keyword) }
                                                        .padding(start = 10.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Text(
                                                        text = keyword,
                                                        color = colors.textPrimary,
                                                        fontSize = 12.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.widthIn(max = 200.dp)
                                                    )
                                                    Icon(
                                                        imageVector = Icons.Rounded.Close,
                                                        contentDescription = "删除此条历史",
                                                        tint = colors.textTertiary,
                                                        modifier = Modifier
                                                            .size(14.dp)
                                                            .clip(CircleShape)
                                                            .clickable { viewModel.removeSearchHistoryItem(keyword) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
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
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Editorial Hot Search Card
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
                                            state.activeHotBoard.title,
                                            color = colors.textPrimary,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text("下拉刷新", color = colors.textTertiary, fontSize = 11.sp)
                                }

                                Spacer(Modifier.height(8.dp))

                                val hotDisplayMode = when {
                                    state.isRefreshingHot -> 0 // skeleton
                                    state.hotList.isNotEmpty() -> 1 // content
                                    else -> 2 // empty / retry
                                }

                                Crossfade(
                                    targetState = hotDisplayMode,
                                    animationSpec = tween(220),
                                    label = "hotSearchCrossfade"
                                ) { mode ->
                                    when (mode) {
                                        0 -> HotSearchSkeletonList()
                                        1 -> Column {
                                            state.hotList.forEachIndexed { idx, item ->
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable { submitSearch(item.title) }
                                                        .padding(vertical = 6.dp)
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Text(
                                                            text = "${item.rank}",
                                                            color = if (item.rank <= 3) colors.accent else colors.textTertiary,
                                                            fontSize = 14.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.width(24.dp)
                                                        )
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                                Text(
                                                                    text = item.title,
                                                                    color = colors.textPrimary,
                                                                    fontSize = 13.5.sp,
                                                                    lineHeight = 16.sp,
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
                                                                            .padding(horizontal = 5.dp, vertical = 0.5.dp)
                                                                    ) {
                                                                        Text(item.tag, color = colors.accentText, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
                                                                    }
                                                                }
                                                            }
                                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .weight(1f)
                                                                        .height(3.5.dp)
                                                                        .clip(CircleShape)
                                                                        .background(colors.surface2)
                                                                ) {
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .fillMaxWidth(item.percent)
                                                                            .height(3.5.dp)
                                                                            .clip(CircleShape)
                                                                            .background(if (item.rank <= 3) colors.accent else colors.textTertiary.copy(alpha = 0.4f))
                                                                    )
                                                                }
                                                                Spacer(Modifier.width(8.dp))
                                                                Text(item.heat, color = colors.textTertiary, fontSize = 10.sp, lineHeight = 12.sp)
                                                            }
                                                        }
                                                    }
                                                }
                                                if (idx < state.hotList.lastIndex) {
                                                    HorizontalDivider(thickness = 0.6.dp, color = colors.divider)
                                                }
                                            }
                                        }
                                        else -> Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { viewModel.refreshHotSearch() }
                                                .padding(vertical = 32.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "暂未获取到榜单数据，点击重试",
                                                color = colors.textTertiary,
                                                fontSize = 12.5.sp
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
    }
}

@Composable
private fun HotSearchSkeletonList() {
    val colors = LocalWeilanColors.current
    val transition = rememberInfiniteTransition(label = "hotSkeletonShimmer")
    val shift by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1150, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerShift"
    )
    val shimmerBrush = Brush.linearGradient(
        colors = listOf(
            colors.surface2,
            colors.surface2.copy(alpha = 0.42f),
            colors.surface2
        ),
        start = Offset(shift, 0f),
        end = Offset(shift + 320f, 80f)
    )
    val titleFractions = listOf(0.76f, 0.62f, 0.84f, 0.56f, 0.72f, 0.66f, 0.80f, 0.58f, 0.74f, 0.64f)

    Column {
        titleFractions.forEachIndexed { idx, frac ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(16.dp)
                        .height(14.dp)
                        .clip(WeilanRadius.MicroShape)
                        .background(shimmerBrush)
                )
                Spacer(Modifier.width(8.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(frac)
                            .height(14.dp)
                            .clip(WeilanRadius.MicroShape)
                            .background(shimmerBrush)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.5.dp)
                                .clip(CircleShape)
                                .background(shimmerBrush)
                        )
                        Spacer(Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(10.dp)
                                .clip(WeilanRadius.MicroShape)
                                .background(shimmerBrush)
                        )
                    }
                }
            }
            if (idx < titleFractions.lastIndex) {
                HorizontalDivider(thickness = 0.6.dp, color = colors.divider)
            }
        }
    }
}
