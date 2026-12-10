package com.weilan.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.weilan.app.ui.theme.FeedLayoutStyle
import com.weilan.app.ui.theme.FontScalePreset
import com.weilan.app.ui.theme.WeilanAccent
import com.weilan.app.ui.theme.WeilanPrefs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.weilanDataStore: DataStore<Preferences> by preferencesDataStore(name = "weilan_prefs")

@Serializable
data class StoredSession(
    val cookie: String = "",
    val xsrfToken: String = "",
    val uid: String = "",
    val screenName: String = "",
    val avatarUrl: String = "",
    val coverUrl: String = "",
    val description: String = "",
    val followCount: Int = 0,
    val followersCount: Int = 0,
    val statusesCount: Int = 0
) {
    val isLoggedIn: Boolean get() = cookie.isNotBlank() && cookie.contains("SUB=")
}

@Serializable
data class CustomAppSettings(
    // 外观与样式
    val postFontSizeSp: Float = 14.5f,
    val postLineHeightExtraSp: Float = 4f,
    val avatarShapeSquare: Boolean = false,
    val showActionButtons: Boolean = true,
    val showBookmarkButton: Boolean = true,
    val nameFollowAccent: Boolean = false,
    val leftIndentBody: Boolean = false,
    val nightFollowSystem: Boolean = false,
    val autoNightSchedule: Boolean = false,
    val dimImageInDark: Boolean = false,
    // 阅读与交互
    val preloadFeed: Boolean = true,
    val hideDockOnScroll: Boolean = false,
    val doubleTapHomeRefresh: Boolean = true,
    val launchAutoRefresh: Boolean = true,
    val longPressLike: Boolean = false,
    val enableFastRepost: Boolean = true,
    val fabAction: String = "发微博", // 发微博 | 刷新时间线 | 回到顶部 | 隐藏按钮
    val fabOnLeft: Boolean = false,
    val showSubCommentsPreview: Boolean = true,
    val subCommentByTime: Boolean = false,
    val tapDragImageBack: Boolean = true,
    // 媒体与省流
    val imageQualityMode: String = "自动", // 自动 | Wi-Fi 原图 | 始终省流标清 | 始终原图
    val autoPlayVideoMode: String = "从不", // 从不 | 仅 Wi-Fi | 始终自动播放
    val videoQualityMode: String = "标清", // 标清 | 高清 720P | 超清 1080P
    val saveOriginalImage: Boolean = true,
    // 内容净化与隐私
    val hideHotSearchBoard: Boolean = false,
    val muteSubscriptionDm: Boolean = false,
    val recordHotSearchHistory: Boolean = true,
    // 通知与触感
    val specialFollowNotify: Boolean = false,
    val muteAppSounds: Boolean = false,
    val hapticFeedback: Boolean = true,
    // 通用与频道
    val language: String = "跟随系统",
    val useInAppBrowser: Boolean = true,
    val customTail: String = "Weilan Android",
    val hotChannels: List<String> = DEFAULT_HOT_CHANNELS,
    // Dock 栏深度自定义 (经典 / 磨砂玻璃 / 液态玻璃 + 光学与几何参数)
    val dockIconStyle: String = "outline", // outline (线性图标) | filled (扁平实心图标)
    val dockMaterial: String = "classic",  // classic (经典悬浮) | frosted (磨砂玻璃) | liquid (液态玻璃)
    val dockOpacity: Float = 0.22f,        // 玻璃/背景透明度 (液态默认更通透) 0f..1f
    val dockRefractionStrength: Float = 0.72f, // 边缘折射强度 0f..1f
    val dockRefractionWidthDp: Float = 1.8f,   // 折射边缘宽度 0.5f..4.0f dp
    val dockDispersion: Float = 0.50f,         // RGB 色散强度 0f..1f
    val dockHighlight: Float = 0.75f,          // 顶部高光强度 0f..1f
    val dockShadow: Float = 0.50f,             // 底部阴影强度 0f..1f
    val dockHeightDp: Float = 60f,             // Dock 高度 48f..72f dp
    val dockCornerRadiusDp: Float = 30f        // Dock 圆角 12f..36f dp
)

val DEFAULT_HOT_CHANNELS = listOf("推荐", "视频", "数码", "体育", "萌宠", "财经")
val ALL_AVAILABLE_HOT_CHANNELS = listOf("推荐", "视频", "数码", "体育", "萌宠", "财经", "影视", "游戏", "美食", "汽车")

@Serializable
data class BrowseHistoryItem(
    val postId: Long,
    val rawMid: String,
    val author: String,
    val authorUid: String = "",
    val snippet: String,
    val viewedAtEpoch: Long
)

@Serializable
data class PostDraft(
    val id: Long,
    val text: String,
    val savedAtEpoch: Long
)

data class StoredAppSettings(
    val prefs: WeilanPrefs = WeilanPrefs(),
    val custom: CustomAppSettings = CustomAppSettings(),
    val wifiOriginalImage: Boolean = true,
    val blockedKeywords: Set<String> = setOf("广告", "推广", "抽奖"),
    val blockedUsers: Set<String> = emptySet(),
    val searchHistory: List<String> = emptyList(),
    val browseHistory: List<BrowseHistoryItem> = emptyList(),
    val drafts: List<PostDraft> = emptyList(),
    val lastSeenPostIds: Set<String> = emptySet(),
    val lastHomeAnchorPostId: Long = 0L,
    val lastHomeAnchorOffset: Int = 0,
    val session: StoredSession = StoredSession(),
    val savedAccounts: List<StoredSession> = emptyList()
)

class PreferencesRepository(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private object Keys {
        val IS_DARK = booleanPreferencesKey("is_dark")
        val ACCENT = stringPreferencesKey("accent")
        val LAYOUT_STYLE = stringPreferencesKey("layout_style")
        val FONT_SCALE = stringPreferencesKey("font_scale")
        val WIFI_ORIGINAL = booleanPreferencesKey("wifi_original")
        val BLOCKED_KEYWORDS = stringSetPreferencesKey("blocked_keywords")
        val BLOCKED_USERS = stringSetPreferencesKey("blocked_users")
        val SEARCH_HISTORY = stringPreferencesKey("search_history")
        val BROWSE_HISTORY = stringPreferencesKey("browse_history")
        val POST_DRAFTS = stringPreferencesKey("post_drafts")
        val CUSTOM_SETTINGS = stringPreferencesKey("custom_settings_json")
        val LAST_SEEN_POST_IDS = stringSetPreferencesKey("last_seen_post_ids")
        val LAST_HOME_ANCHOR_POST_ID = longPreferencesKey("last_home_anchor_post_id")
        val LAST_HOME_ANCHOR_OFFSET = intPreferencesKey("last_home_anchor_offset")
        val COOKIE = stringPreferencesKey("weibo_cookie")
        val XSRF = stringPreferencesKey("weibo_xsrf")
        val UID = stringPreferencesKey("weibo_uid")
        val SCREEN_NAME = stringPreferencesKey("weibo_screen_name")
        val AVATAR_URL = stringPreferencesKey("weibo_avatar_url")
        val COVER_URL = stringPreferencesKey("weibo_cover_url")
        val DESCRIPTION = stringPreferencesKey("weibo_description")
        val FOLLOW_COUNT = stringPreferencesKey("weibo_follow_count")
        val FOLLOWERS_COUNT = stringPreferencesKey("weibo_followers_count")
        val STATUSES_COUNT = stringPreferencesKey("weibo_statuses_count")
        val SAVED_ACCOUNTS = stringPreferencesKey("saved_accounts")
    }

    val settingsFlow: Flow<StoredAppSettings> = context.weilanDataStore.data.map { p ->
        val accent = runCatching { WeilanAccent.valueOf(p[Keys.ACCENT] ?: WeilanAccent.CORAL.name) }
            .getOrDefault(WeilanAccent.CORAL)
        val layout = runCatching { FeedLayoutStyle.valueOf(p[Keys.LAYOUT_STYLE] ?: FeedLayoutStyle.CARD.name) }
            .getOrDefault(FeedLayoutStyle.CARD)
        val scale = runCatching { FontScalePreset.valueOf(p[Keys.FONT_SCALE] ?: FontScalePreset.STANDARD.name) }
            .getOrDefault(FontScalePreset.STANDARD)

        val custom = p[Keys.CUSTOM_SETTINGS]?.let { raw ->
            runCatching { json.decodeFromString<CustomAppSettings>(raw) }.getOrNull()
        } ?: CustomAppSettings()

        val history = p[Keys.SEARCH_HISTORY]?.let { raw ->
            runCatching { json.decodeFromString<List<String>>(raw) }.getOrNull()
        } ?: emptyList()

        val browseHistory = p[Keys.BROWSE_HISTORY]?.let { raw ->
            runCatching { json.decodeFromString<List<BrowseHistoryItem>>(raw) }.getOrNull()
        } ?: emptyList()

        val drafts = p[Keys.POST_DRAFTS]?.let { raw ->
            runCatching { json.decodeFromString<List<PostDraft>>(raw) }.getOrNull()
        } ?: emptyList()

        val currentSession = StoredSession(
            cookie = p[Keys.COOKIE] ?: "",
            xsrfToken = p[Keys.XSRF] ?: "",
            uid = p[Keys.UID] ?: "",
            screenName = p[Keys.SCREEN_NAME] ?: "",
            avatarUrl = p[Keys.AVATAR_URL] ?: "",
            coverUrl = p[Keys.COVER_URL] ?: "",
            description = p[Keys.DESCRIPTION] ?: "",
            followCount = p[Keys.FOLLOW_COUNT]?.toIntOrNull() ?: 0,
            followersCount = p[Keys.FOLLOWERS_COUNT]?.toIntOrNull() ?: 0,
            statusesCount = p[Keys.STATUSES_COUNT]?.toIntOrNull() ?: 0
        )
        val parsedAccounts = p[Keys.SAVED_ACCOUNTS]?.let { raw ->
            runCatching { json.decodeFromString<List<StoredSession>>(raw) }.getOrNull()
        } ?: emptyList()
        val mergedAccounts = if (currentSession.isLoggedIn && parsedAccounts.none { it.uid == currentSession.uid && currentSession.uid.isNotBlank() }) {
            listOf(currentSession) + parsedAccounts
        } else {
            parsedAccounts
        }

        StoredAppSettings(
            prefs = WeilanPrefs(
                isDark = p[Keys.IS_DARK] ?: false,
                accent = accent,
                layoutStyle = layout,
                fontScale = scale,
                postFontSizeSp = custom.postFontSizeSp,
                postLineHeightExtraSp = custom.postLineHeightExtraSp,
                avatarShapeSquare = custom.avatarShapeSquare,
                showActionButtons = custom.showActionButtons,
                showBookmarkButton = custom.showBookmarkButton,
                nameFollowAccent = custom.nameFollowAccent,
                leftIndentBody = custom.leftIndentBody,
                dimImageInDark = custom.dimImageInDark
            ),
            custom = custom,
            wifiOriginalImage = p[Keys.WIFI_ORIGINAL] ?: true,
            blockedKeywords = p[Keys.BLOCKED_KEYWORDS] ?: setOf("广告", "推广", "抽奖"),
            blockedUsers = p[Keys.BLOCKED_USERS] ?: emptySet(),
            searchHistory = history,
            browseHistory = browseHistory,
            drafts = drafts,
            lastSeenPostIds = p[Keys.LAST_SEEN_POST_IDS] ?: emptySet(),
            lastHomeAnchorPostId = p[Keys.LAST_HOME_ANCHOR_POST_ID] ?: 0L,
            lastHomeAnchorOffset = p[Keys.LAST_HOME_ANCHOR_OFFSET] ?: 0,
            session = currentSession,
            savedAccounts = mergedAccounts
        )
    }

    suspend fun setDarkTheme(isDark: Boolean) {
        context.weilanDataStore.edit { it[Keys.IS_DARK] = isDark }
    }

    suspend fun setAccent(accent: WeilanAccent) {
        context.weilanDataStore.edit { it[Keys.ACCENT] = accent.name }
    }

    suspend fun setLayoutStyle(style: FeedLayoutStyle) {
        context.weilanDataStore.edit { it[Keys.LAYOUT_STYLE] = style.name }
    }

    suspend fun setFontScale(scale: FontScalePreset) {
        context.weilanDataStore.edit { it[Keys.FONT_SCALE] = scale.name }
    }

    suspend fun setWifiOriginalImage(enabled: Boolean) {
        context.weilanDataStore.edit { it[Keys.WIFI_ORIGINAL] = enabled }
    }

    suspend fun saveCustomSettings(custom: CustomAppSettings) {
        context.weilanDataStore.edit { it[Keys.CUSTOM_SETTINGS] = json.encodeToString(custom) }
    }

    suspend fun updateBlockedKeywords(keywords: Set<String>) {
        context.weilanDataStore.edit { it[Keys.BLOCKED_KEYWORDS] = keywords }
    }

    suspend fun updateBlockedUsers(users: Set<String>) {
        context.weilanDataStore.edit { it[Keys.BLOCKED_USERS] = users }
    }

    suspend fun saveSearchHistory(history: List<String>) {
        context.weilanDataStore.edit { it[Keys.SEARCH_HISTORY] = json.encodeToString(history) }
    }

    suspend fun saveBrowseHistory(history: List<BrowseHistoryItem>) {
        context.weilanDataStore.edit { it[Keys.BROWSE_HISTORY] = json.encodeToString(history.take(80)) }
    }

    suspend fun saveDrafts(drafts: List<PostDraft>) {
        context.weilanDataStore.edit { it[Keys.POST_DRAFTS] = json.encodeToString(drafts.take(30)) }
    }

    suspend fun saveLastSeenPostIds(ids: Set<String>) {
        context.weilanDataStore.edit { it[Keys.LAST_SEEN_POST_IDS] = ids }
    }

    suspend fun saveHomeScrollAnchor(postId: Long, offset: Int) {
        context.weilanDataStore.edit {
            it[Keys.LAST_HOME_ANCHOR_POST_ID] = postId
            it[Keys.LAST_HOME_ANCHOR_OFFSET] = offset.coerceAtLeast(0)
        }
    }

    suspend fun saveSession(session: StoredSession) {
        context.weilanDataStore.edit {
            it[Keys.COOKIE] = session.cookie
            it[Keys.XSRF] = session.xsrfToken
            it[Keys.UID] = session.uid
            it[Keys.SCREEN_NAME] = session.screenName
            it[Keys.AVATAR_URL] = session.avatarUrl
            it[Keys.COVER_URL] = session.coverUrl
            it[Keys.DESCRIPTION] = session.description
            it[Keys.FOLLOW_COUNT] = session.followCount.toString()
            it[Keys.FOLLOWERS_COUNT] = session.followersCount.toString()
            it[Keys.STATUSES_COUNT] = session.statusesCount.toString()
            if (session.isLoggedIn) {
                val existing = it[Keys.SAVED_ACCOUNTS]?.let { raw ->
                    runCatching { json.decodeFromString<List<StoredSession>>(raw) }.getOrNull()
                } ?: emptyList()
                val updated = listOf(session) + existing.filterNot { acc ->
                    (session.uid.isNotBlank() && acc.uid == session.uid) || acc.cookie == session.cookie
                }
                it[Keys.SAVED_ACCOUNTS] = json.encodeToString(updated.take(10))
            }
        }
    }

    suspend fun removeSavedAccount(uid: String): List<StoredSession> {
        var remaining: List<StoredSession> = emptyList()
        context.weilanDataStore.edit {
            val existing = it[Keys.SAVED_ACCOUNTS]?.let { raw ->
                runCatching { json.decodeFromString<List<StoredSession>>(raw) }.getOrNull()
            } ?: emptyList()
            remaining = existing.filterNot { acc -> acc.uid == uid }
            it[Keys.SAVED_ACCOUNTS] = json.encodeToString(remaining)
        }
        return remaining
    }

    suspend fun clearSession() {
        context.weilanDataStore.edit {
            it.remove(Keys.COOKIE)
            it.remove(Keys.XSRF)
            it.remove(Keys.UID)
            it.remove(Keys.SCREEN_NAME)
            it.remove(Keys.AVATAR_URL)
            it.remove(Keys.COVER_URL)
            it.remove(Keys.DESCRIPTION)
            it.remove(Keys.FOLLOW_COUNT)
            it.remove(Keys.FOLLOWERS_COUNT)
            it.remove(Keys.STATUSES_COUNT)
            it.remove(Keys.LAST_SEEN_POST_IDS)
        }
    }
}
