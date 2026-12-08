package com.weilan.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.SentimentSatisfiedAlt
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.weilan.app.ui.WeilanUiState
import com.weilan.app.ui.WeilanViewModel
import com.weilan.app.ui.components.GradientAvatar
import com.weilan.app.ui.theme.LocalWeilanColors
import com.weilan.app.ui.theme.WeilanRadius

enum class WeiboVisibility(val label: String, val apiValue: Int) {
    PUBLIC("公开", 0),
    FOLLOWERS("粉丝可见", 6),
    FRIENDS("好友圈", 2),
    SELF_ONLY("仅自己可见", 1)
}

private val WEIBO_EMOJIS = listOf(
    "🙂", "🤭", "🥹", "🐶", "🌹",
    "❤️", "👍", "🤔", "😭", "😄",
    "😎", "👏", "🍉", "😂", "🤗",
    "👌", "🐕", "🐱", "🥰", "🤷"
)

private val TAIL_PRESETS = listOf("默认尾巴", "Weilan Android", "Xiaomi 15 Ultra", "Pixel 10 Pro", "iPhone 16 Pro")

@Composable
fun ComposeScreen(
    state: WeilanUiState,
    viewModel: WeilanViewModel,
    onClose: () -> Unit
) {
    val colors = LocalWeilanColors.current
    var text by remember(state.composeDraftText) { mutableStateOf(state.composeDraftText) }
    var selectedImages by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var visibility by remember { mutableStateOf(WeiboVisibility.PUBLIC) }
    var watermarkEnabled by remember { mutableStateOf(true) }
    var selectedTail by remember { mutableStateOf(TAIL_PRESETS[0]) }
    var locationText by remember { mutableStateOf("") }
    var showEmojiPanel by remember { mutableStateOf(false) }

    var showAccountMenu by remember { mutableStateOf(false) }
    var showVisibilityMenu by remember { mutableStateOf(false) }
    var showTailMenu by remember { mutableStateOf(false) }
    var showLocationDialog by remember { mutableStateOf(false) }
    var showReviewDialog by remember { mutableStateOf(false) }
    var showMentionDialog by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 9)
    ) { uris ->
        if (uris.isNotEmpty()) {
            selectedImages = (selectedImages + uris).distinct().take(9)
        }
    }

    val accountName = state.session.screenName.ifBlank { "未登录账号" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .imePadding()
    ) {
        // Top Bar: Close | Account Switcher | Publish
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colors.surface2)
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, "取消", tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                }

                if (text.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.surface2)
                            .clickable {
                                viewModel.saveDraft(text)
                                onClose()
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("存草稿", color = colors.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                    }
                }

                // Account Switcher Pill + Real Dropdown Menu
                Box {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.surface2)
                            .clickable { showAccountMenu = true }
                            .padding(start = 5.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GradientAvatar(
                            char = accountName.firstOrNull()?.toString() ?: "微",
                            startColor = Color(0xFF6366F1),
                            endColor = Color(0xFFEC4899),
                            size = 24.dp,
                            avatarUrl = state.session.avatarUrl.ifBlank { null }
                        )
                        Text(
                            text = accountName,
                            color = colors.textPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(Icons.Rounded.KeyboardArrowDown, "切换账号", tint = colors.textTertiary, modifier = Modifier.size(16.dp))
                    }

                    DropdownMenu(
                        expanded = showAccountMenu,
                        onDismissRequest = { showAccountMenu = false },
                        containerColor = colors.surface,
                        shape = WeilanRadius.SheetShape
                    ) {
                        state.savedAccounts.forEach { acc ->
                            val isCurrent = acc.uid == state.session.uid && acc.uid.isNotBlank()
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        GradientAvatar(
                                            char = acc.screenName.firstOrNull()?.toString() ?: "微",
                                            startColor = Color(0xFF6366F1),
                                            endColor = Color(0xFFEC4899),
                                            size = 24.dp,
                                            avatarUrl = acc.avatarUrl.ifBlank { null }
                                        )
                                        Text(
                                            text = acc.screenName.ifBlank { acc.uid },
                                            color = if (isCurrent) colors.accentText else colors.textPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                        if (isCurrent) {
                                            Text("当前", color = colors.accentText, fontSize = 10.5.sp)
                                        }
                                    }
                                },
                                onClick = {
                                    showAccountMenu = false
                                    if (!isCurrent) viewModel.switchAccount(acc)
                                }
                            )
                        }
                        HorizontalDivider(thickness = 0.6.dp, color = colors.divider)
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "+ 登录新账号",
                                    color = colors.accentText,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            onClick = {
                                showAccountMenu = false
                                viewModel.openAddAccountLogin()
                            }
                        )
                    }
                }

                // Publish Button
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (text.isNotBlank() || selectedImages.isNotEmpty()) colors.accent else colors.surface2)
                        .clickable(enabled = !state.isPublishing && (text.isNotBlank() || selectedImages.isNotEmpty())) {
                            val finalBody = buildString {
                                append(text.trim())
                                if (locationText.isNotBlank()) {
                                    if (isNotEmpty()) append("\n")
                                    append("📍$locationText")
                                }
                            }
                            viewModel.publishPostWithMedia(
                                text = finalBody,
                                imageUris = selectedImages,
                                visible = visibility.apiValue
                            )
                        }
                        .padding(horizontal = 16.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (state.isPublishing) {
                        CircularProgressIndicator(
                            color = colors.accentOn,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(15.dp)
                        )
                    } else {
                        Text(
                            text = "发布",
                            color = if (text.isNotBlank() || selectedImages.isNotEmpty()) colors.accentOn else colors.textTertiary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 0.7.dp, color = colors.border)
        }

        // Scrollable Body: Editor + 9-Photo Grid
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BasicTextField(
                value = text,
                onValueChange = { text = it },
                textStyle = TextStyle(color = colors.textPrimary, fontSize = 15.sp, lineHeight = 23.sp),
                cursorBrush = SolidColor(colors.accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                decorationBox = { innerTextField ->
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopStart) {
                        if (text.isEmpty()) {
                            Text(
                                text = "分享此刻的想法、影像或灵感…",
                                color = colors.textTertiary,
                                fontSize = 15.sp,
                                lineHeight = 23.sp
                            )
                        }
                        innerTextField()
                    }
                }
            )

            // Selected Photos 3xN Grid
            if (selectedImages.isNotEmpty()) {
                val rows = selectedImages.chunked(3)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    rows.forEach { rowUris ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowUris.forEach { uri ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(WeilanRadius.MicroShape)
                                        .border(WeilanRadius.MediaStrokeWidth, colors.mediaStroke, WeilanRadius.MicroShape)
                                        .background(colors.surface2)
                                ) {
                                    AsyncImage(
                                        model = uri,
                                        contentDescription = "已选图片",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(Color(0x99000000))
                                            .clickable { selectedImages = selectedImages - uri },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Close, "移除", tint = Color.White, modifier = Modifier.size(13.dp))
                                    }
                                }
                            }
                            if (rowUris.size < 3 && selectedImages.size < 9 && rowUris == rows.last()) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(WeilanRadius.MicroShape)
                                        .background(colors.surface2)
                                        .clickable {
                                            photoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Add, "添加图片", tint = colors.textTertiary, modifier = Modifier.size(26.dp))
                                }
                                repeat(3 - rowUris.size - 1) { Spacer(Modifier.weight(1f)) }
                            } else {
                                repeat(3 - rowUris.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }

        // Metadata Pills Strip (公开 / 位置签到 / 点评 / 图片水印 / 微博尾巴)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Visibility
            Box {
                ComposeOptionPill(
                    icon = Icons.Rounded.Public,
                    label = visibility.label,
                    highlighted = visibility != WeiboVisibility.PUBLIC,
                    onClick = { showVisibilityMenu = true }
                )
                DropdownMenu(
                    expanded = showVisibilityMenu,
                    onDismissRequest = { showVisibilityMenu = false },
                    containerColor = colors.surface,
                    shape = WeilanRadius.SheetShape
                ) {
                    WeiboVisibility.entries.forEach { v ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    v.label,
                                    color = if (visibility == v) colors.accentText else colors.textPrimary,
                                    fontSize = 13.sp
                                )
                            },
                            onClick = {
                                visibility = v
                                showVisibilityMenu = false
                            }
                        )
                    }
                }
            }

            // Location / Check-in
            ComposeOptionPill(
                icon = Icons.Rounded.LocationOn,
                label = if (locationText.isNotBlank()) locationText else "显示位置 / 签到",
                highlighted = locationText.isNotBlank(),
                onClick = { showLocationDialog = true }
            )

            // Review / 点评
            ComposeOptionPill(
                icon = Icons.Rounded.RateReview,
                label = "点评",
                highlighted = false,
                onClick = { showReviewDialog = true }
            )

            // Watermark toggle
            ComposeOptionPill(
                icon = Icons.Rounded.WaterDrop,
                label = if (watermarkEnabled) "图片水印: 开" else "图片水印: 关",
                highlighted = watermarkEnabled,
                onClick = { watermarkEnabled = !watermarkEnabled }
            )

            // Weibo Tail
            Box {
                ComposeOptionPill(
                    icon = Icons.Rounded.Smartphone,
                    label = selectedTail,
                    highlighted = selectedTail != TAIL_PRESETS[0],
                    onClick = { showTailMenu = true }
                )
                DropdownMenu(
                    expanded = showTailMenu,
                    onDismissRequest = { showTailMenu = false },
                    containerColor = colors.surface,
                    shape = WeilanRadius.SheetShape
                ) {
                    TAIL_PRESETS.forEach { tail ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    tail,
                                    color = if (selectedTail == tail) colors.accentText else colors.textPrimary,
                                    fontSize = 13.sp
                                )
                            },
                            onClick = {
                                selectedTail = tail
                                showTailMenu = false
                            }
                        )
                    }
                }
            }
        }

        // Bottom Toolbar: 图片 / @ / # / 表情 + Character Counter
        Surface(
            color = colors.surface,
            border = BorderStroke(0.7.dp, colors.border)
        ) {
            Column(modifier = Modifier.navigationBarsPadding()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = "图片",
                            tint = if (selectedImages.isNotEmpty()) colors.accent else colors.textSecondary,
                            modifier = Modifier
                                .size(22.dp)
                                .clickable {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                        )
                        Icon(
                            imageVector = Icons.Rounded.AlternateEmail,
                            contentDescription = "@好友",
                            tint = colors.textSecondary,
                            modifier = Modifier
                                .size(22.dp)
                                .clickable { showMentionDialog = true }
                        )
                        Icon(
                            imageVector = Icons.Rounded.Tag,
                            contentDescription = "话题",
                            tint = colors.textSecondary,
                            modifier = Modifier
                                .size(22.dp)
                                .clickable { text += "#话题# " }
                        )
                        Icon(
                            imageVector = Icons.Rounded.SentimentSatisfiedAlt,
                            contentDescription = "表情",
                            tint = if (showEmojiPanel) colors.accent else colors.textSecondary,
                            modifier = Modifier
                                .size(22.dp)
                                .clickable { showEmojiPanel = !showEmojiPanel }
                        )
                    }
                    Text("${text.length} / 2000", color = colors.textTertiary, fontSize = 11.5.sp)
                }

                // Inline Weibo Emoji Panel
                if (showEmojiPanel) {
                    HorizontalDivider(thickness = 0.6.dp, color = colors.divider)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WEIBO_EMOJIS.chunked(5).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                row.forEach { emoji ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(WeilanRadius.TagShape)
                                            .background(colors.surface2)
                                            .clickable { text += emoji }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(emoji, fontSize = 20.sp, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Location / Check-in Dialog
    if (showLocationDialog) {
        var locInput by remember { mutableStateOf(locationText) }
        AlertDialog(
            onDismissRequest = { showLocationDialog = false },
            shape = WeilanRadius.SheetShape,
            containerColor = colors.surface,
            title = { Text("显示位置 / 签到", color = colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BasicTextField(
                        value = locInput,
                        onValueChange = { locInput = it },
                        singleLine = true,
                        textStyle = TextStyle(color = colors.textPrimary, fontSize = 13.5.sp, lineHeight = 18.sp),
                        cursorBrush = SolidColor(colors.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .clip(WeilanRadius.InnerShape)
                            .background(colors.surface2)
                            .padding(horizontal = 12.dp),
                        decorationBox = { inner ->
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                                if (locInput.isEmpty()) Text("输入地点名称（留空则不显示）", color = colors.textTertiary, fontSize = 13.sp)
                                inner()
                            }
                        }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("上海市", "北京市", "深圳市", "杭州市").forEach { city ->
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(colors.surface2)
                                    .clickable { locInput = city }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(city, color = colors.textSecondary, fontSize = 11.5.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    locationText = locInput.trim()
                    showLocationDialog = false
                }) { Text("确定", color = colors.accentText, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = {
                    locationText = ""
                    showLocationDialog = false
                }) { Text("清除位置", color = colors.textSecondary) }
            }
        )
    }

    // Review / 点评 Dialog
    if (showReviewDialog) {
        var subject by remember { mutableStateOf("") }
        var stars by remember { mutableIntStateOf(5) }
        AlertDialog(
            onDismissRequest = { showReviewDialog = false },
            shape = WeilanRadius.SheetShape,
            containerColor = colors.surface,
            title = { Text("添加点评", color = colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    BasicTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        singleLine = true,
                        textStyle = TextStyle(color = colors.textPrimary, fontSize = 13.5.sp, lineHeight = 18.sp),
                        cursorBrush = SolidColor(colors.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .clip(WeilanRadius.InnerShape)
                            .background(colors.surface2)
                            .padding(horizontal = 12.dp),
                        decorationBox = { inner ->
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                                if (subject.isEmpty()) Text("电影 / 书籍 / 餐厅 / 数码产品名…", color = colors.textTertiary, fontSize = 13.sp)
                                inner()
                            }
                        }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("评分：", color = colors.textSecondary, fontSize = 12.5.sp)
                        (1..5).forEach { s ->
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = if (s <= stars) Color(0xFFF59E0B) else colors.textTertiary,
                                modifier = Modifier
                                    .size(24.dp)
                                    .clickable { stars = s }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (subject.isNotBlank()) {
                        val starStr = "★".repeat(stars) + "☆".repeat(5 - stars)
                        text += "#点评# 「${subject.trim()}」$starStr "
                    }
                    showReviewDialog = false
                }) { Text("插入点评", color = colors.accentText, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showReviewDialog = false }) { Text("取消", color = colors.textSecondary) }
            }
        )
    }

    // @Mention Dialog
    if (showMentionDialog) {
        var mentionInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showMentionDialog = false },
            shape = WeilanRadius.SheetShape,
            containerColor = colors.surface,
            title = { Text("@ 提及好友", color = colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                BasicTextField(
                    value = mentionInput,
                    onValueChange = { mentionInput = it },
                    singleLine = true,
                    textStyle = TextStyle(color = colors.textPrimary, fontSize = 13.5.sp, lineHeight = 18.sp),
                    cursorBrush = SolidColor(colors.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .clip(WeilanRadius.InnerShape)
                        .background(colors.surface2)
                        .padding(horizontal = 12.dp),
                    decorationBox = { inner ->
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                            if (mentionInput.isEmpty()) Text("输入对方微博昵称…", color = colors.textTertiary, fontSize = 13.sp)
                            inner()
                        }
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (mentionInput.isNotBlank()) {
                        text += "@${mentionInput.trim().removePrefix("@")} "
                    }
                    showMentionDialog = false
                }) { Text("插入 @", color = colors.accentText, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showMentionDialog = false }) { Text("取消", color = colors.textSecondary) }
            }
        )
    }
}

@Composable
private fun ComposeOptionPill(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalWeilanColors.current
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (highlighted) colors.accentSoft else colors.surface2)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (highlighted) colors.accentText else colors.textSecondary,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            color = if (highlighted) colors.accentText else colors.textSecondary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}
