package com.weilan.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.weilan.app.ui.HotBoard
import com.weilan.app.ui.WeilanUiState
import com.weilan.app.ui.WeilanViewModel
import com.weilan.app.ui.components.WeiboPostCard
import com.weilan.app.ui.theme.LocalWeilanColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverScreen(
    state: WeilanUiState,
    viewModel: WeilanViewModel
) {
    val colors = LocalWeilanColors.current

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
                    .padding(horizontal = 16.dp, vertical = 10.dp)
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
                    keyboardActions = KeyboardActions(onSearch = { viewModel.executeSearch() }),
                    modifier = Modifier.weight(1f),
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
                            .clickable { viewModel.updateSearchQuery("") }
                    )
                }
            }
            HorizontalDivider(thickness = 0.7.dp, color = colors.border)
        }

        // Search Results Mode vs Hot Search Mode
        val searchResults = state.searchResults
        if (searchResults != null) {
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
                            text = if (state.isSearching) "正在搜索「${state.searchQuery}」…" else "「${state.searchQuery}」相关微博 (${searchResults.size})",
                            color = colors.textSecondary,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "返回热搜",
                            color = colors.accentText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { viewModel.updateSearchQuery("") }
                        )
                    }
                }
                if (searchResults.isEmpty() && !state.isSearching) {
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
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HotBoard.entries.forEach { board ->
                                val selected = state.discoverBoard == board
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) colors.accent else colors.surface,
                                    border = if (selected) null else BorderStroke(1.dp, colors.border),
                                    modifier = Modifier.clickable { viewModel.selectDiscoverBoard(board) }
                                ) {
                                    Text(
                                        text = board.label,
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
                            shape = RoundedCornerShape(22.dp),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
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
                                            state.discoverBoard.label,
                                            color = colors.textPrimary,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text("下拉刷新", color = colors.textTertiary, fontSize = 11.sp)
                                }

                                Spacer(Modifier.height(8.dp))

                                state.hotList.forEachIndexed { idx, item ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { viewModel.executeSearch(item.title) }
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
                                                                .clip(RoundedCornerShape(6.dp))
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
                        }
                    }
                }
            }
        }
    }
}
