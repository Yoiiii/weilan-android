package com.weilan.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

enum class WeilanAccent(
    val displayName: String,
    val shortName: String,
    val swatch: Color,
    val lightPrimary: Color,
    val lightOnPrimary: Color,
    val lightText: Color,
    val lightSoft: Color,
    val darkPrimary: Color,
    val darkOnPrimary: Color,
    val darkText: Color,
    val darkSoft: Color
) {
    CORAL(
        displayName = "绯红进化",
        shortName = "绯红",
        swatch = Color(0xFFE11D48),
        lightPrimary = Color(0xFFE11D48),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightText = Color(0xFFE11D48),
        lightSoft = Color(0x1FE11D48),
        darkPrimary = Color(0xFFFB7185),
        darkOnPrimary = Color(0xFF1F060D),
        darkText = Color(0xFFFDA4AF),
        darkSoft = Color(0x29FB7185)
    ),
    INDIGO(
        displayName = "霓虹靛蓝",
        shortName = "靛蓝",
        swatch = Color(0xFF4F46E5),
        lightPrimary = Color(0xFF4F46E5),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightText = Color(0xFF4F46E5),
        lightSoft = Color(0x1F4F46E5),
        darkPrimary = Color(0xFF818CF8),
        darkOnPrimary = Color(0xFF0E0B2E),
        darkText = Color(0xFFA5B4FC),
        darkSoft = Color(0x29818CF8)
    ),
    JADE(
        displayName = "翠玉青岚",
        shortName = "翠玉",
        swatch = Color(0xFF0D9488),
        lightPrimary = Color(0xFF0D9488),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightText = Color(0xFF0F766E),
        lightSoft = Color(0x1F0D9488),
        darkPrimary = Color(0xFF2DD4BF),
        darkOnPrimary = Color(0xFF042420),
        darkText = Color(0xFF5EEAD4),
        darkSoft = Color(0x292DD4BF)
    ),
    AMBER(
        displayName = "琥珀流金",
        shortName = "琥珀",
        swatch = Color(0xFFD97706),
        lightPrimary = Color(0xFFD97706),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightText = Color(0xFFB45309),
        lightSoft = Color(0x1FD97706),
        darkPrimary = Color(0xFFFBBF24),
        darkOnPrimary = Color(0xFF261602),
        darkText = Color(0xFFFDE68A),
        darkSoft = Color(0x29FBBF24)
    ),
    SKY(
        displayName = "晴空蔚蓝",
        shortName = "晴空",
        swatch = Color(0xFF0284C7),
        lightPrimary = Color(0xFF0284C7),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightText = Color(0xFF0369A1),
        lightSoft = Color(0x1F0284C7),
        darkPrimary = Color(0xFF38BDF8),
        darkOnPrimary = Color(0xFF082F49),
        darkText = Color(0xFF7DD3FC),
        darkSoft = Color(0x2938BDF8)
    ),
    VIOLET(
        displayName = "紫罗兰雾",
        shortName = "紫雾",
        swatch = Color(0xFF7C3AED),
        lightPrimary = Color(0xFF7C3AED),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightText = Color(0xFF6D28D9),
        lightSoft = Color(0x1F7C3AED),
        darkPrimary = Color(0xFFA78BFA),
        darkOnPrimary = Color(0xFF2E1065),
        darkText = Color(0xFFC4B5FD),
        darkSoft = Color(0x29A78BFA)
    ),
    FOREST(
        displayName = "苍松森绿",
        shortName = "苍松",
        swatch = Color(0xFF16A34A),
        lightPrimary = Color(0xFF16A34A),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightText = Color(0xFF15803D),
        lightSoft = Color(0x1F16A34A),
        darkPrimary = Color(0xFF4ADE80),
        darkOnPrimary = Color(0xFF052E16),
        darkText = Color(0xFF86EFAC),
        darkSoft = Color(0x294ADE80)
    ),
    MONO(
        displayName = "极简石墨",
        shortName = "石墨",
        swatch = Color(0xFF52525B),
        lightPrimary = Color(0xFF18181B),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightText = Color(0xFF18181B),
        lightSoft = Color(0x1A18181B),
        darkPrimary = Color(0xFFE4E4E7),
        darkOnPrimary = Color(0xFF09090B),
        darkText = Color(0xFFF4F4F5),
        darkSoft = Color(0x26E4E4E7)
    )
}

enum class FeedLayoutStyle(val label: String) {
    CARD("轻卡片流"),
    DIVIDER("极简分割线")
}

enum class FontScalePreset(
    val label: String,
    val specLabel: String,
    val bodySize: TextUnit,
    val bodyLineHeight: TextUnit
) {
    COMPACT("紧凑", "13.5sp / 1.54", 13.5.sp, 21.sp),
    STANDARD("标准", "14.5sp / 1.62", 14.5.sp, 23.5.sp),
    COMFORT("舒适", "15.5sp / 1.70", 15.5.sp, 26.5.sp)
}

@Immutable
data class WeilanColors(
    val canvas: Color,
    val surface: Color,
    val surface2: Color,
    val glass: Color,
    val dockBg: Color,
    val border: Color,
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val accentSoft: Color,
    val accentText: Color,
    val accentOn: Color
)

@Immutable
data class WeilanPrefs(
    val isDark: Boolean = true,
    val accent: WeilanAccent = WeilanAccent.CORAL,
    val layoutStyle: FeedLayoutStyle = FeedLayoutStyle.CARD,
    val fontScale: FontScalePreset = FontScalePreset.STANDARD
)

val LocalWeilanColors = staticCompositionLocalOf {
    WeilanColors(
        canvas = Color.Black,
        surface = Color(0xFF111318),
        surface2 = Color(0xFF1A1E26),
        glass = Color(0xD60A0C10),
        dockBg = Color(0xE6181B22),
        border = Color(0x14FFFFFF),
        divider = Color(0x12FFFFFF),
        textPrimary = Color(0xFFF4F5F7),
        textSecondary = Color(0xFFA2A8B6),
        textTertiary = Color(0xFF6C7382),
        accent = WeilanAccent.CORAL.darkPrimary,
        accentSoft = WeilanAccent.CORAL.darkSoft,
        accentText = WeilanAccent.CORAL.darkText,
        accentOn = WeilanAccent.CORAL.darkOnPrimary
    )
}

val LocalWeilanPrefs = staticCompositionLocalOf { WeilanPrefs() }

@Composable
fun WeilanTheme(
    prefs: WeilanPrefs,
    content: @Composable () -> Unit
) {
    val accent = prefs.accent
    val weilanColors = if (prefs.isDark) {
        WeilanColors(
            canvas = Color(0xFF000000),
            surface = Color(0xFF111318),
            surface2 = Color(0xFF1A1E26),
            glass = Color(0xD90A0C10),
            dockBg = Color(0xEB181B22),
            border = Color(0x14FFFFFF),
            divider = Color(0x12FFFFFF),
            textPrimary = Color(0xFFF4F5F7),
            textSecondary = Color(0xFFA2A8B6),
            textTertiary = Color(0xFF6C7382),
            accent = accent.darkPrimary,
            accentSoft = accent.darkSoft,
            accentText = accent.darkText,
            accentOn = accent.darkOnPrimary
        )
    } else {
        WeilanColors(
            canvas = Color(0xFFF4F6F9),
            surface = Color(0xFFFFFFFF),
            surface2 = Color(0xFFEEF1F6),
            glass = Color(0xDCFFFFFF),
            dockBg = Color(0xEDFFFFFF),
            border = Color(0x140F172A),
            divider = Color(0x0F0F172A),
            textPrimary = Color(0xFF101318),
            textSecondary = Color(0xFF4E5564),
            textTertiary = Color(0xFF838A98),
            accent = accent.lightPrimary,
            accentSoft = accent.lightSoft,
            accentText = accent.lightText,
            accentOn = accent.lightOnPrimary
        )
    }

    val colorScheme = if (prefs.isDark) {
        darkColorScheme(
            primary = weilanColors.accent,
            onPrimary = weilanColors.accentOn,
            background = weilanColors.canvas,
            onBackground = weilanColors.textPrimary,
            surface = weilanColors.surface,
            onSurface = weilanColors.textPrimary,
            surfaceVariant = weilanColors.surface2,
            onSurfaceVariant = weilanColors.textSecondary,
            outline = weilanColors.border
        )
    } else {
        lightColorScheme(
            primary = weilanColors.accent,
            onPrimary = weilanColors.accentOn,
            background = weilanColors.canvas,
            onBackground = weilanColors.textPrimary,
            surface = weilanColors.surface,
            onSurface = weilanColors.textPrimary,
            surfaceVariant = weilanColors.surface2,
            onSurfaceVariant = weilanColors.textSecondary,
            outline = weilanColors.border
        )
    }

    CompositionLocalProvider(
        LocalWeilanColors provides weilanColors,
        LocalWeilanPrefs provides prefs
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
