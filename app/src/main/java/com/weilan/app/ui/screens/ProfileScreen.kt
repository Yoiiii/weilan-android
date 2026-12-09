package com.weilan.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Drafts
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.vector.ImageVector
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.weilan.app.BuildConfig
import com.weilan.app.ui.ProfileSubPage
import com.weilan.app.ui.WeilanUiState
import com.weilan.app.ui.WeilanViewModel
import com.weilan.app.ui.components.GradientAvatar
import com.weilan.app.ui.components.WeiboNetworkImage
import com.weilan.app.ui.theme.FeedLayoutStyle
import com.weilan.app.ui.theme.FontScalePreset
import com.weilan.app.ui.theme.LocalWeilanColors
import com.weilan.app.ui.theme.LocalWeilanPrefs
import com.weilan.app.ui.theme.WeilanAccent
import com.weilan.app.ui.theme.WeilanRadius

@Composable
fun ProfileScreen(
    state: WeilanUiState,
    viewModel: WeilanViewModel
) {
    val colors = LocalWeilanColors.current
    val prefs = LocalWeilanPrefs.current
    val context = LocalContext.current
    var showKeywordsDialog by remember { mutableStateOf(false) }
    var showAccountManager by remember { mutableStateOf(false) }

    val session = state.session
    val displayName = if (state.isLoggedIn) session.screenName.ifBlank { "微博用户" } else "未登录账号"
    val handleLine = if (state.isLoggedIn) "UID ${session.uid} · 已同步微博账号" else "点击右侧按钮登录你的微博账号"
    val bioText = if (state.isLoggedIn) {
        session.description.ifBlank { "已接入微博真实关注流、消息与实时热搜。" }
    } else {
        "登录后可查看你的关注列表、粉丝列表、本人微博、消息通知与私信。"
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
                    .height(56.dp)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("个人主页", color = colors.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.surface2)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text("V${BuildConfig.VERSION_NAME}", color = colors.textTertiary, fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
                    }
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colors.surface2)
                        .clickable { viewModel.openSettingsPage("main") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "设置中心",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            HorizontalDivider(thickness = 0.7.dp, color = colors.border)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 116.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Profile Hero Card
            item {
                Surface(
                    shape = WeilanRadius.CardShape,
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                                .background(Brush.linearGradient(listOf(colors.accent, Color(0xFF1E1B4B))))
                                .let { mod ->
                                    if (state.isLoggedIn && session.coverUrl.isNotBlank()) {
                                        mod.clickable {
                                            viewModel.openStandaloneImage(session.coverUrl, displayName, "主页背景图")
                                        }
                                    } else mod
                                }
                        ) {
                            if (state.isLoggedIn && session.coverUrl.isNotBlank()) {
                                WeiboNetworkImage(
                                    url = session.coverUrl,
                                    contentDescription = "个人背景图",
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .padding(bottom = 16.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .offset(y = (-26).dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Surface(
                                    shape = WeilanRadius.PillShape,
                                    color = colors.surface,
                                    modifier = Modifier.let { mod ->
                                        if (state.isLoggedIn && session.avatarUrl.isNotBlank()) {
                                            mod.clickable {
                                                viewModel.openStandaloneImage(session.avatarUrl, displayName, "高清头像")
                                            }
                                        } else mod
                                    }
                                ) {
                                    Box(modifier = Modifier.padding(4.dp)) {
                                        GradientAvatar(
                                            char = displayName.firstOrNull()?.toString() ?: "澜",
                                            startColor = Color(0xFF6366F1),
                                            endColor = Color(0xFFEC4899),
                                            size = 60.dp,
                                            avatarUrl = if (state.isLoggedIn) session.avatarUrl.ifBlank { null } else null
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (state.isLoggedIn) colors.surface2 else colors.accent)
                                        .clickable {
                                            if (state.isLoggedIn) showAccountManager = true else viewModel.openLoginScreen()
                                        }
                                        .padding(horizontal = 14.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = if (state.isLoggedIn) "账号管理" else "登录微博账号",
                                        color = if (state.isLoggedIn) colors.textPrimary else colors.accentOn,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Column(modifier = Modifier.offset(y = (-14).dp)) {
                                Text(displayName, color = colors.textPrimary, fontSize = 16.5.sp, fontWeight = FontWeight.Bold)
                                Text(handleLine, color = colors.textTertiary, fontSize = 12.sp)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    bioText,
                                    color = colors.textSecondary,
                                    fontSize = 12.5.sp,
                                    lineHeight = 19.sp
                                )
                            }

                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            Spacer(Modifier.height(12.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                StatColumn(if (state.isLoggedIn) "${session.followCount}" else "--", "关注") {
                                    viewModel.openProfileSubPage(ProfileSubPage.FOLLOWING)
                                }
                                StatColumn(if (state.isLoggedIn) "${session.followersCount}" else "--", "粉丝") {
                                    viewModel.openProfileSubPage(ProfileSubPage.FOLLOWERS)
                                }
                                StatColumn(if (state.isLoggedIn) "${session.statusesCount}" else "--", "微博") {
                                    viewModel.openProfileSubPage(ProfileSubPage.MY_POSTS)
                                }
                            }
                        }
                    }
                }
            }

            // 4×2 Quick Feature Hub Card (我的常用)
            item {
                data class HubEntry(
                    val label: String,
                    val color: Color,
                    val icon: ImageVector,
                    val badge: String? = null,
                    val onClick: () -> Unit
                )
                val hubItems = listOf(
                    HubEntry("评论和赞", Color(0xFF0EA5E9), Icons.Rounded.ChatBubbleOutline) { viewModel.openSettingsPage("hub:myActivity") },
                    HubEntry("收藏", Color(0xFFF59E0B), Icons.Rounded.Bookmark) { viewModel.openSettingsPage("hub:favorites") },
                    HubEntry("我的关注", Color(0xFF10B981), Icons.Rounded.Group) { viewModel.openProfileSubPage(ProfileSubPage.FOLLOWING) },
                    HubEntry("超话社区", Color(0xFF8B5CF6), Icons.Rounded.Explore) { viewModel.openSettingsPage("hub:supertopic") },
                    HubEntry("附近微博", Color(0xFFF43F5E), Icons.Rounded.LocationOn) { viewModel.openSettingsPage("hub:nearby") },
                    HubEntry("浏览历史", Color(0xFF6366F1), Icons.Rounded.History) { viewModel.openSettingsPage("hub:history") },
                    HubEntry("扫一扫", Color(0xFF14B8A6), Icons.Rounded.QrCodeScanner) { viewModel.openSettingsPage("hub:scan") },
                    HubEntry(
                        label = "草稿箱",
                        color = Color(0xFFEC4899),
                        icon = Icons.Rounded.Drafts,
                        badge = if (state.drafts.isNotEmpty()) "${state.drafts.size}" else null
                    ) { viewModel.openSettingsPage("hub:drafts") }
                )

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
                        Text("我的常用", color = colors.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                        hubItems.chunked(4).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                row.forEach { item ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(WeilanRadius.InnerShape)
                                            .background(colors.surface2)
                                            .clickable(onClick = item.onClick)
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .background(item.color.copy(alpha = 0.14f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = item.icon,
                                                    contentDescription = item.label,
                                                    tint = item.color,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                            Text(
                                                text = item.label,
                                                color = colors.textPrimary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        }
                                        if (item.badge != null) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(top = 5.dp, end = 6.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.accent)
                                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                                            ) {
                                                Text(
                                                    text = item.badge,
                                                    color = colors.accentOn,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold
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

            // Theme Style + Night Mode Switch + Post Style Shortcut Card
            item {
                Surface(
                    shape = WeilanRadius.CardShape,
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("主题风格", color = colors.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                Text(prefs.accent.displayName, color = colors.accentText, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                            }
                            WeilanAccent.entries.chunked(4).forEach { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    row.forEach { accent ->
                                        val selected = prefs.accent == accent
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(WeilanRadius.InnerShape)
                                                .background(if (selected) colors.accentSoft else colors.surface2)
                                                .clickable { viewModel.setAccent(accent) }
                                                .padding(vertical = 9.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .let {
                                                        if (selected) {
                                                            it.border(1.8.dp, accent.swatch, CircleShape)
                                                                .background(colors.surface)
                                                                .padding(3.dp)
                                                        } else {
                                                            it.padding(2.dp)
                                                        }
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .clip(CircleShape)
                                                        .background(accent.swatch),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (selected) {
                                                        Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(13.dp))
                                                    }
                                                }
                                            }
                                            Text(
                                                text = accent.shortName,
                                                color = if (selected) colors.accentText else colors.textSecondary,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(thickness = 0.6.dp, color = colors.divider)

                        // Quick Night Mode Switch (OLED Dark / Porcelain Light)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.setDarkTheme(!prefs.isDark) },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("夜间模式（OLED 纯黑）", color = colors.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                Text("一键切换深色 / 瓷白浅色", color = colors.textTertiary, fontSize = 11.sp)
                            }
                            Switch(
                                checked = prefs.isDark,
                                onCheckedChange = { viewModel.setDarkTheme(it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = colors.accent,
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = colors.surface2
                                )
                            )
                        }

                        HorizontalDivider(thickness = 0.6.dp, color = colors.divider)

                        // Post Style & Typography Shortcut
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.openSettingsPage("appearance") }
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("微博样式与排版", color = colors.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                Text("字号 / 行距 / 卡片流或极简分割线实时预览", color = colors.textTertiary, fontSize = 11.sp)
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = colors.textTertiary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        HorizontalDivider(thickness = 0.6.dp, color = colors.divider)

                        // Dock Style Shortcut
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.openSettingsPage("dockStyle") }
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Dock 栏样式", color = colors.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                Text("线性/扁平图标 · 磨砂/液态玻璃折射实时预览", color = colors.textTertiary, fontSize = 11.sp)
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = colors.textTertiary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showKeywordsDialog) {
        BlockedKeywordsDialog(
            keywords = state.blockedKeywords,
            onAdd = { viewModel.addBlockedKeyword(it) },
            onRemove = { viewModel.removeBlockedKeyword(it) },
            onDismiss = { showKeywordsDialog = false }
        )
    }

    if (showAccountManager) {
        AccountManagerSheet(
            currentUid = state.session.uid,
            accounts = state.savedAccounts,
            onSwitch = { acc ->
                showAccountManager = false
                viewModel.switchAccount(acc)
            },
            onLogoutAccount = { uid ->
                viewModel.logoutAccount(uid)
                if (state.savedAccounts.size <= 1) showAccountManager = false
            },
            onAddAccount = {
                showAccountManager = false
                viewModel.openAddAccountLogin()
            },
            onDismiss = { showAccountManager = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountManagerSheet(
    currentUid: String,
    accounts: List<com.weilan.app.data.StoredSession>,
    onSwitch: (com.weilan.app.data.StoredSession) -> Unit,
    onLogoutAccount: (String) -> Unit,
    onAddAccount: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalWeilanColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        shape = WeilanRadius.SheetTopShape
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "账号管理",
                color = colors.textPrimary,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold
            )

            if (accounts.isEmpty()) {
                Text(
                    text = "当前暂无已登录的微博账号",
                    color = colors.textTertiary,
                    fontSize = 12.5.sp,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                accounts.forEach { acc ->
                    val isCurrent = acc.uid == currentUid && currentUid.isNotBlank()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(WeilanRadius.InnerShape)
                            .background(if (isCurrent) colors.accentSoft else colors.surface2)
                            .clickable { if (!isCurrent) onSwitch(acc) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            GradientAvatar(
                                char = acc.screenName.firstOrNull()?.toString() ?: "微",
                                startColor = Color(0xFF6366F1),
                                endColor = Color(0xFFEC4899),
                                size = 36.dp,
                                avatarUrl = acc.avatarUrl.ifBlank { null }
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = acc.screenName.ifBlank { "微博用户" },
                                        color = colors.textPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (isCurrent) {
                                        Box(
                                            modifier = Modifier
                                                .clip(WeilanRadius.MicroShape)
                                                .background(colors.accent)
                                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                        ) {
                                            Text("当前使用", color = colors.accentOn, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                                Text(
                                    text = "UID ${acc.uid}",
                                    color = colors.textTertiary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(WeilanRadius.InnerShape)
                                .background(colors.surface)
                                .clickable { onLogoutAccount(acc.uid) }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text("登出", color = colors.accentText, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .clip(WeilanRadius.PillShape)
                    .background(colors.accent)
                    .clickable(onClick = onAddAccount)
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("+ 登录新账号", color = colors.accentOn, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun BlockedKeywordsDialog(
    keywords: Set<String>,
    onAdd: (String) -> Unit,
    onRemove: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalWeilanColors.current
    var newKeyword by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = WeilanRadius.SheetShape,
        containerColor = colors.surface,
        title = {
            Text("信息流屏蔽词管理", color = colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("包含以下关键词的微博将自动从首页隐藏：", color = colors.textSecondary, fontSize = 12.sp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BasicTextField(
                        value = newKeyword,
                        onValueChange = { newKeyword = it },
                        singleLine = true,
                        textStyle = TextStyle(color = colors.textPrimary, fontSize = 13.sp, lineHeight = 18.sp),
                        cursorBrush = SolidColor(colors.accent),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(WeilanRadius.InnerShape)
                            .background(colors.surface2)
                            .padding(horizontal = 12.dp),
                        decorationBox = { innerTextField ->
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (newKeyword.isEmpty()) {
                                    Text("输入要屏蔽的词…", color = colors.textTertiary, fontSize = 13.sp, lineHeight = 18.sp, maxLines = 1)
                                }
                                innerTextField()
                            }
                        }
                    )
                    Box(
                        modifier = Modifier
                            .clip(WeilanRadius.InnerShape)
                            .background(colors.accent)
                            .clickable {
                                if (newKeyword.isNotBlank()) {
                                    onAdd(newKeyword)
                                    newKeyword = ""
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text("添加", color = colors.accentOn, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    keywords.forEach { kw ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(WeilanRadius.InnerShape)
                                .background(colors.surface2)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(kw, color = colors.textPrimary, fontSize = 12.5.sp)
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "删除",
                                tint = colors.textTertiary,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { onRemove(kw) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("完成", color = colors.accentText, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
private fun StatColumn(value: String, label: String, onClick: () -> Unit) {
    val colors = LocalWeilanColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(WeilanRadius.InnerShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Text(value, color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Text(label, color = colors.textTertiary, fontSize = 11.sp)
    }
}

@Composable
private fun SegmentedChoice(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalWeilanColors.current
    Surface(
        modifier = modifier
            .clip(WeilanRadius.TagShape)
            .clickable(onClick = onClick),
        shape = WeilanRadius.TagShape,
        color = if (selected) colors.surface else Color.Transparent
    ) {
        Box(
            modifier = Modifier.padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                color = if (selected) colors.textPrimary else colors.textSecondary,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun PreferenceRow(title: String, value: String, onClick: () -> Unit) {
    val colors = LocalWeilanColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Text(value, color = colors.textTertiary, fontSize = 12.sp)
    }
}
