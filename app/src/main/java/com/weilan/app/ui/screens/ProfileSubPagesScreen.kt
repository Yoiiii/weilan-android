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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.weilan.app.ui.ProfileSubPage
import com.weilan.app.ui.WeilanUiState
import com.weilan.app.ui.WeilanViewModel
import com.weilan.app.ui.components.GradientAvatar
import com.weilan.app.ui.components.UserBadgesRow
import com.weilan.app.ui.components.WeiboPostCard
import com.weilan.app.ui.theme.LocalWeilanColors
import com.weilan.app.ui.theme.WeilanRadius

@Composable
fun ProfileSubPageScreen(
    page: ProfileSubPage,
    state: WeilanUiState,
    viewModel: WeilanViewModel
) {
    val colors = LocalWeilanColors.current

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
                        .clickable { viewModel.closeProfileSubPage() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回", tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(12.dp))
                Text(page.title, color = colors.textPrimary, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
            }
            HorizontalDivider(thickness = 0.7.dp, color = colors.border)
        }

        if (state.isLoadingProfileSubPage) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = colors.accent, strokeWidth = 2.5.dp, modifier = Modifier.size(28.dp))
            }
        } else if (page == ProfileSubPage.MY_POSTS) {
            if (state.myPosts.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("暂无本人微博记录", color = colors.textTertiary, fontSize = 13.sp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 36.dp)
                ) {
                    items(state.myPosts, key = { it.id }) { post ->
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
            if (state.profileUsers.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("列表为空或暂不可见", color = colors.textTertiary, fontSize = 13.sp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(state.profileUsers, key = { it.uid }) { user ->
                        Surface(
                            shape = WeilanRadius.CardShape,
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.openUserProfile(user.uid) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GradientAvatar(
                                    char = user.screenName.firstOrNull()?.toString() ?: "微",
                                    startColor = Color(0xFF4F46E5),
                                    endColor = Color(0xFF06B6D4),
                                    size = 42.dp,
                                    avatarUrl = user.avatarUrl,
                                    isLive = user.isLive
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = user.screenName,
                                            color = colors.textPrimary,
                                            fontSize = 13.5.sp,
                                            lineHeight = 16.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        UserBadgesRow(user.verifiedBadge, user.vipLevel, user.isSvip)
                                    }
                                    if (user.description.isNotBlank()) {
                                        Text(
                                            text = user.description,
                                            color = colors.textSecondary,
                                            fontSize = 11.5.sp,
                                            lineHeight = 14.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = user.followersText,
                                        color = colors.textTertiary,
                                        fontSize = 10.5.sp,
                                        lineHeight = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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
