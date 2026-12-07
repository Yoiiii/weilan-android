package com.weilan.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.weilan.app.data.WeiboPost
import com.weilan.app.ui.MainTab
import com.weilan.app.ui.WeilanUiState
import com.weilan.app.ui.WeilanViewModel
import com.weilan.app.ui.components.GradientAvatar
import com.weilan.app.ui.components.MediaArtTile
import com.weilan.app.ui.components.UserBadgesRow
import com.weilan.app.ui.components.WeiboNetworkImage
import com.weilan.app.ui.components.WeiboPostCard
import com.weilan.app.ui.theme.LocalWeilanColors
import com.weilan.app.ui.theme.WeilanRadius

private enum class UserProfileTab(val label: String) {
    ABOUT("关于"),
    POSTS("微博"),
    ALBUM("相册"),
    FEATURED("精选"),
    VIDEOS("视频"),
    SUPER_TOPICS("超话")
}

private val SUPER_TOPIC_REGEX = Regex("#([^#]+)#")

@Composable
fun UserProfileScreen(
    state: WeilanUiState,
    viewModel: WeilanViewModel
) {
    val colors = LocalWeilanColors.current
    val detail = state.activeUserProfile
    val posts = state.activeUserPosts
    var selectedTab by remember(detail?.uid) { mutableStateOf(UserProfileTab.POSTS) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        // Glass Top Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.glass)
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colors.surface2)
                        .clickable { viewModel.closeUserProfile() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回", tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = detail?.screenName ?: "用户主页",
                    color = colors.textPrimary,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            HorizontalDivider(thickness = 0.7.dp, color = colors.border)
        }

        if (state.isLoadingUserProfile && detail == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = colors.accent, strokeWidth = 2.5.dp, modifier = Modifier.size(28.dp))
            }
            return
        }

        val user = detail ?: return

        val albumItems = remember(posts) {
            posts.flatMap { p -> p.mediaArts.mapIndexed { idx, art -> Triple(p, idx, art) } }
        }
        val featuredPosts = remember(posts) {
            posts.sortedByDescending { it.likes + it.commentsCount * 2 }
        }
        val videoPosts = remember(posts) {
            posts.filter { it.videoMeta != null }
        }
        val superTopics = remember(posts) {
            posts.flatMap { p -> SUPER_TOPIC_REGEX.findAll(p.text).map { it.groupValues[1] }.toList() }
                .distinct()
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 40.dp)
        ) {
            // Hero Header Card
            item {
                Column(modifier = Modifier.fillMaxWidth().background(colors.surface)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(116.dp)
                            .background(Brush.linearGradient(listOf(colors.accent, Color(0xFF1E1B4B))))
                            .let { mod ->
                                if (!user.coverUrl.isNullOrBlank()) {
                                    mod.clickable {
                                        viewModel.openStandaloneImage(user.coverUrl, user.screenName, "主页背景图")
                                    }
                                } else mod
                            }
                    ) {
                        if (!user.coverUrl.isNullOrBlank()) {
                            WeiboNetworkImage(
                                url = user.coverUrl,
                                contentDescription = "主页背景",
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset(y = (-28).dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(WeilanRadius.PillShape)
                                    .background(colors.surface)
                                    .clickable {
                                        if (user.isLive && !user.liveRoomUrl.isNullOrBlank()) {
                                            viewModel.openLiveRoom(user.screenName, user.liveRoomUrl)
                                        } else if (!user.avatarUrl.isNullOrBlank()) {
                                            viewModel.openStandaloneImage(user.avatarUrl, user.screenName, "高清头像")
                                        }
                                    }
                                    .padding(3.dp)
                            ) {
                                GradientAvatar(
                                    char = user.screenName.firstOrNull()?.toString() ?: "微",
                                    startColor = Color(0xFF4F46E5),
                                    endColor = Color(0xFF06B6D4),
                                    size = 64.dp,
                                    avatarUrl = user.avatarUrl,
                                    isLive = user.isLive
                                )
                            }

                            // Follow + DM Buttons
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(colors.surface2)
                                        .clickable { viewModel.startChatWithUser(user) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Outlined.Email, "私信", tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                                }

                                Row(
                                    modifier = Modifier
                                        .height(36.dp)
                                        .clip(CircleShape)
                                        .background(if (user.following) colors.surface2 else colors.accent)
                                        .clickable { viewModel.toggleFollowActiveUser() }
                                        .padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (user.following) Icons.Rounded.Check else Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = if (user.following) colors.textPrimary else colors.accentOn,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (user.following) "已关注" else "关注",
                                        color = if (user.following) colors.textPrimary else colors.accentOn,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.offset(y = (-16).dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(user.screenName, color = colors.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                UserBadgesRow(user.verifiedBadge, user.vipLevel, user.isSvip)
                            }
                            if (user.verifiedReason.isNotBlank()) {
                                Text("认证：${user.verifiedReason}", color = colors.accentText, fontSize = 11.5.sp)
                            }
                            if (user.description.isNotBlank()) {
                                Text(user.description, color = colors.textSecondary, fontSize = 12.5.sp, lineHeight = 18.sp)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                            Text("${user.followCount} 关注", color = colors.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            Text("${user.followersCount} 粉丝", color = colors.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            Text("${user.statusesCount} 微博", color = colors.textSecondary, fontSize = 12.5.sp)
                        }
                    }

                    // 6-Tab Strip: 关于 / 微博 / 相册 / 精选 / 视频 / 超话
                    HorizontalDivider(thickness = 0.6.dp, color = colors.divider)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        UserProfileTab.entries.forEach { tab ->
                            val active = selectedTab == tab
                            val pillBg by animateColorAsState(
                                targetValue = if (active) colors.accentSoft else Color.Transparent,
                                label = "tabBg"
                            )
                            val pillText by animateColorAsState(
                                targetValue = if (active) colors.accentText else colors.textSecondary,
                                label = "tabText"
                            )
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(pillBg)
                                    .clickable { selectedTab = tab }
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = tab.label,
                                    color = pillText,
                                    fontSize = 13.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                                )
                            }
                        }
                    }
                    HorizontalDivider(thickness = 0.7.dp, color = colors.border)
                }
            }

            // Tab Content
            when (selectedTab) {
                UserProfileTab.ABOUT -> {
                    item {
                        Surface(
                            shape = WeilanRadius.CardShape,
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = WeilanRadius.CardHorizontalMargin, vertical = 10.dp)
                        ) {
                            Column(modifier = Modifier.padding(WeilanRadius.CardInnerPadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                AboutRow("微博 UID", user.uid)
                                AboutRow("性别", user.gender)
                                AboutRow("所在地", user.location)
                                AboutRow("认证信息", user.verifiedReason.ifBlank { "暂无认证" })
                                AboutRow("个人简介", user.description.ifBlank { "这个人很懒，什么都没写" })
                            }
                        }
                    }
                }

                UserProfileTab.POSTS -> {
                    userPostsItems(posts, viewModel, "该用户暂无可见微博")
                }

                UserProfileTab.ALBUM -> {
                    if (albumItems.isEmpty()) {
                        item { EmptyTabHint("该用户暂无公开相册图片") }
                    } else {
                        val rows = albumItems.chunked(3)
                        items(rows) { row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                row.forEach { (post, idx, art) ->
                                    MediaArtTile(
                                        art = art,
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(WeilanRadius.MicroShape)
                                            .border(WeilanRadius.MediaStrokeWidth, colors.mediaStroke, WeilanRadius.MicroShape),
                                        onClick = { viewModel.openLightbox(post.id, idx) }
                                    )
                                }
                                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }

                UserProfileTab.FEATURED -> {
                    userPostsItems(featuredPosts, viewModel, "暂无精选微博")
                }

                UserProfileTab.VIDEOS -> {
                    userPostsItems(videoPosts, viewModel, "该用户暂无视频微博")
                }

                UserProfileTab.SUPER_TOPICS -> {
                    if (superTopics.isEmpty()) {
                        item { EmptyTabHint("近期微博暂未关联超话或话题") }
                    } else {
                        items(superTopics) { topic ->
                            Surface(
                                shape = WeilanRadius.CardShape,
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = WeilanRadius.CardHorizontalMargin, vertical = 4.dp)
                                    .clickable {
                                        viewModel.closeUserProfile()
                                        viewModel.selectTab(MainTab.DISCOVER)
                                        viewModel.executeSearch(topic)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("#$topic#", color = colors.accentText, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                    Text("查看超话 →", color = colors.textTertiary, fontSize = 11.5.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.userPostsItems(
    posts: List<WeiboPost>,
    viewModel: WeilanViewModel,
    emptyText: String
) {
    if (posts.isEmpty()) {
        item { EmptyTabHint(emptyText) }
    } else {
        item { Spacer(Modifier.height(6.dp)) }
        items(posts, key = { it.id }) { post ->
            WeiboPostCard(
                post = post,
                onPostClick = { viewModel.openDetail(post.id) },
                onQuoteClick = { post.quote?.let { viewModel.openQuoteDetail(it) } },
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

@Composable
private fun AboutRow(label: String, value: String) {
    val colors = LocalWeilanColors.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, color = colors.textTertiary, fontSize = 11.5.sp)
        Text(value, color = colors.textPrimary, fontSize = 13.5.sp, lineHeight = 20.sp)
    }
}

@Composable
private fun EmptyTabHint(text: String) {
    val colors = LocalWeilanColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = colors.textTertiary, fontSize = 13.sp)
    }
}
