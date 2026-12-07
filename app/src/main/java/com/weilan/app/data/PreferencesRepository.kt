package com.weilan.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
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

data class StoredAppSettings(
    val prefs: WeilanPrefs = WeilanPrefs(),
    val wifiOriginalImage: Boolean = true,
    val blockedKeywords: Set<String> = setOf("广告", "推广", "抽奖"),
    val searchHistory: List<String> = emptyList(),
    val lastSeenPostIds: Set<String> = emptySet(),
    val session: StoredSession = StoredSession(),
    val savedAccounts: List<StoredSession> = emptyList()
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val IS_DARK = booleanPreferencesKey("is_dark")
        val ACCENT = stringPreferencesKey("accent")
        val LAYOUT_STYLE = stringPreferencesKey("layout_style")
        val FONT_SCALE = stringPreferencesKey("font_scale")
        val WIFI_ORIGINAL = booleanPreferencesKey("wifi_original")
        val BLOCKED_KEYWORDS = stringSetPreferencesKey("blocked_keywords")
        val SEARCH_HISTORY = stringPreferencesKey("search_history")
        val LAST_SEEN_POST_IDS = stringSetPreferencesKey("last_seen_post_ids")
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

        val history = p[Keys.SEARCH_HISTORY]?.let { raw ->
            runCatching { Json.decodeFromString<List<String>>(raw) }.getOrNull()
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
            runCatching { Json.decodeFromString<List<StoredSession>>(raw) }.getOrNull()
        } ?: emptyList()
        val mergedAccounts = if (currentSession.isLoggedIn && parsedAccounts.none { it.uid == currentSession.uid && currentSession.uid.isNotBlank() }) {
            listOf(currentSession) + parsedAccounts
        } else {
            parsedAccounts
        }

        StoredAppSettings(
            prefs = WeilanPrefs(
                isDark = p[Keys.IS_DARK] ?: true,
                accent = accent,
                layoutStyle = layout,
                fontScale = scale
            ),
            wifiOriginalImage = p[Keys.WIFI_ORIGINAL] ?: true,
            blockedKeywords = p[Keys.BLOCKED_KEYWORDS] ?: setOf("广告", "推广", "抽奖"),
            searchHistory = history,
            lastSeenPostIds = p[Keys.LAST_SEEN_POST_IDS] ?: emptySet(),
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

    suspend fun updateBlockedKeywords(keywords: Set<String>) {
        context.weilanDataStore.edit { it[Keys.BLOCKED_KEYWORDS] = keywords }
    }

    suspend fun saveSearchHistory(history: List<String>) {
        context.weilanDataStore.edit { it[Keys.SEARCH_HISTORY] = Json.encodeToString(history) }
    }

    suspend fun saveLastSeenPostIds(ids: Set<String>) {
        context.weilanDataStore.edit { it[Keys.LAST_SEEN_POST_IDS] = ids }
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
                    runCatching { Json.decodeFromString<List<StoredSession>>(raw) }.getOrNull()
                } ?: emptyList()
                val updated = listOf(session) + existing.filterNot { acc ->
                    (session.uid.isNotBlank() && acc.uid == session.uid) || acc.cookie == session.cookie
                }
                it[Keys.SAVED_ACCOUNTS] = Json.encodeToString(updated.take(10))
            }
        }
    }

    suspend fun removeSavedAccount(uid: String): List<StoredSession> {
        var remaining: List<StoredSession> = emptyList()
        context.weilanDataStore.edit {
            val existing = it[Keys.SAVED_ACCOUNTS]?.let { raw ->
                runCatching { Json.decodeFromString<List<StoredSession>>(raw) }.getOrNull()
            } ?: emptyList()
            remaining = existing.filterNot { acc -> acc.uid == uid }
            it[Keys.SAVED_ACCOUNTS] = Json.encodeToString(remaining)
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
