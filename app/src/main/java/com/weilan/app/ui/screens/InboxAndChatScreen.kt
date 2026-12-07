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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.weilan.app.data.ChatThread
import com.weilan.app.ui.WeilanUiState
import com.weilan.app.ui.WeilanViewModel
import com.weilan.app.ui.components.GradientAvatar
import com.weilan.app.ui.components.UserBadgesRow
import com.weilan.app.ui.theme.LocalWeilanColors
import com.weilan.app.ui.theme.WeilanRadius

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InboxScreen(
    state: WeilanUiState,
    viewModel: WeilanViewModel
) {
    val colors = LocalWeilanColors.current
    val filters = listOf("全部", "私信", "@我", "评论", "赞")
    val showChats = state.inboxFilter == "全部" || state.inboxFilter == "私信"
    val filteredNotifs = when (state.inboxFilter) {
        "私信" -> emptyList()
        "全部" -> state.notifications
        else -> state.notifications.filter { it.type == state.inboxFilter }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        // Top Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.glass)
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("消息与私信", color = colors.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colors.surface2)
                        .clickable { viewModel.markAllRead() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DoneAll,
                        contentDescription = "全部已读",
                        tint = colors.accentText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            HorizontalDivider(thickness = 0.7.dp, color = colors.border)
        }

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
                    Text("登录后查看真实消息与私信", color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text("支持同步 @我、评论、赞以及私信对话列表", color = colors.textTertiary, fontSize = 12.5.sp)
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.accent)
                            .clickable { viewModel.openLoginScreen() }
                            .padding(horizontal = 20.dp, vertical = 9.dp)
                    ) {
                        Text("登录微博账号", color = colors.accentOn, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            return
        }

        PullToRefreshBox(
            isRefreshing = state.isRefreshingInbox,
            onRefresh = { viewModel.refreshInbox() },
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        filters.forEach { f ->
                            val selected = state.inboxFilter == f
                            Surface(
                                shape = WeilanRadius.CardShape,
                                color = if (selected) colors.accent else colors.surface,
                                border = if (selected) null else BorderStroke(1.dp, colors.border),
                                modifier = Modifier.clickable { viewModel.selectInboxFilter(f) }
                            ) {
                                Text(
                                    text = f,
                                    color = if (selected) colors.accentOn else colors.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                if (showChats && state.chats.isNotEmpty()) {
                    item {
                        Text("私信会话", color = colors.textTertiary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 4.dp, top = 4.dp))
                    }
                    items(state.chats, key = { it.id }) { chat ->
                        val lastMsg = chat.messages.lastOrNull()?.text ?: ""
                        Surface(
                            shape = WeilanRadius.CardShape,
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.openChat(chat.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GradientAvatar(
                                    char = chat.avatarChar,
                                    startColor = chat.avatarStart,
                                    endColor = chat.avatarEnd,
                                    size = 42.dp,
                                    avatarUrl = chat.avatarUrl,
                                    isLive = chat.isLive
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = chat.user,
                                                color = colors.textPrimary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            UserBadgesRow(chat.verifiedBadge, chat.vipLevel, chat.isSvip)
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Text(chat.lastTime, color = colors.textTertiary, fontSize = 11.sp)
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = lastMsg,
                                            color = colors.textSecondary,
                                            fontSize = 12.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (chat.unread > 0) {
                                            Spacer(Modifier.width(8.dp))
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(colors.accent)
                                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                                            ) {
                                                Text("${chat.unread}", color = colors.accentOn, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (filteredNotifs.isNotEmpty()) {
                    item {
                        Text("互动通知", color = colors.textTertiary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 4.dp, top = 4.dp))
                    }
                    items(filteredNotifs, key = { it.id }) { item ->
                        Surface(
                            shape = WeilanRadius.CardShape,
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                                Box {
                                    GradientAvatar(
                                        char = item.avatarChar,
                                        startColor = item.avatarStart,
                                        endColor = item.avatarEnd,
                                        size = 38.dp,
                                        avatarUrl = item.avatarUrl,
                                        isLive = item.isLive
                                    )
                                    if (item.unread) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(colors.accent)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = item.user,
                                                color = colors.textPrimary,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            UserBadgesRow(item.verifiedBadge, item.vipLevel, item.isSvip)
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Text(item.time, color = colors.textTertiary, fontSize = 10.5.sp)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(item.text, color = colors.textSecondary, fontSize = 12.5.sp, lineHeight = 18.sp)
                                }
                            }
                        }
                    }
                }

                if ((!showChats || state.chats.isEmpty()) && filteredNotifs.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("暂无相关消息，下拉可刷新", color = colors.textTertiary, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatDetailScreen(
    chat: ChatThread,
    onBack: () -> Unit,
    onSend: (String) -> Unit
) {
    val colors = LocalWeilanColors.current
    var inputText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .imePadding()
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
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回", tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(10.dp))
                GradientAvatar(
                    char = chat.avatarChar,
                    startColor = chat.avatarStart,
                    endColor = chat.avatarEnd,
                    size = 34.dp,
                    avatarUrl = chat.avatarUrl,
                    isLive = chat.isLive
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(chat.user, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        UserBadgesRow(chat.verifiedBadge, chat.vipLevel, chat.isSvip)
                    }
                    Text(chat.status, color = colors.textTertiary, fontSize = 10.5.sp)
                }
            }
            HorizontalDivider(thickness = 0.7.dp, color = colors.border)
        }

        // Messages
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val firstTime = chat.messages.firstOrNull()?.time.orEmpty()
            if (firstTime.isNotBlank()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(firstTime, color = colors.textTertiary, fontSize = 10.5.sp)
                    }
                }
            }
            itemsIndexed(chat.messages, key = { _, m -> m.id }) { idx, msg ->
                val prevSame = idx > 0 && chat.messages[idx - 1].fromMe == msg.fromMe
                val bubbleShape = if (msg.fromMe) {
                    RoundedCornerShape(
                        topStart = WeilanRadius.Card,
                        topEnd = if (prevSame) WeilanRadius.Micro else WeilanRadius.Card,
                        bottomStart = WeilanRadius.Card,
                        bottomEnd = WeilanRadius.Micro
                    )
                } else {
                    RoundedCornerShape(
                        topStart = if (prevSame) WeilanRadius.Micro else WeilanRadius.Card,
                        topEnd = WeilanRadius.Card,
                        bottomStart = WeilanRadius.Micro,
                        bottomEnd = WeilanRadius.Card
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (msg.fromMe) Alignment.End else Alignment.Start
                ) {
                    Surface(
                        shape = bubbleShape,
                        color = if (msg.fromMe) colors.accent else colors.surface,
                        border = if (msg.fromMe) null else BorderStroke(1.dp, colors.border),
                        modifier = Modifier.widthIn(max = 280.dp)
                    ) {
                        Text(
                            text = msg.text,
                            color = if (msg.fromMe) colors.accentOn else colors.textPrimary,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = msg.time + if (msg.fromMe && msg.read) " · 已读" else "",
                        color = colors.textTertiary,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }

        // Composer Bar
        Surface(
            color = colors.surface,
            border = BorderStroke(0.7.dp, colors.border)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BasicTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    singleLine = true,
                    textStyle = TextStyle(color = colors.textPrimary, fontSize = 13.sp, lineHeight = 18.sp),
                    cursorBrush = SolidColor(colors.accent),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(CircleShape)
                        .background(colors.surface2)
                        .padding(horizontal = 14.dp),
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (inputText.isEmpty()) {
                                Text(
                                    text = "发送私信给 ${chat.user}…",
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
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.accent)
                        .clickable {
                            if (inputText.isNotBlank()) {
                                onSend(inputText)
                                inputText = ""
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    Text("发送", color = colors.accentOn, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
