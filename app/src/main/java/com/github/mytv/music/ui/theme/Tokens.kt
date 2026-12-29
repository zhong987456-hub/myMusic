package com.github.mytv.music.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * 「暖纸底 + 封面色」设计令牌：同类元素全 App 同形，靠令牌保证，不靠各页面自觉。
 * 异形（花瓣封面、榜首徽章）只给音乐对象，功能 UI 一律用这里的规整圆角。
 */
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** 圆角令牌（与 [AppShapes] 同值，供需要具体形状参数的组件引用）。 */
object AppRadius {
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 28.dp
}

/** 间距令牌：4dp 网格。页面边距手机 20 / 平板 32 / 电视 48（见 LocalAppWindow.gutter）。 */
object AppSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val section = 24.dp
    val cardGap = 12.dp
    val segmentGap = 2.dp
}

/** 透明度只留四档：次要文字改用 onSurfaceVariant，不再随手写 alpha。 */
object AppAlpha {
    const val disabled = 0.38f
    const val secondary = 0.72f
    const val scrim = 0.82f
    const val pressed = 0.92f
}

/** 品牌点缀色：描金琥珀只给播放键与荣誉元素；朱砂只给徽点/印章式点缀。 */
val BrandAmber = Color(0xFFF2C14E)
val BrandCinnabar = Color(0xFFC73E2C)
val BrandInkGreen = Color(0xFF0E2E2B)

/** 导航选中药丸：深棕底 + 米白图标/文字，全 App 导航（手机胶囊、平板栏）共用；深浅主题下都保持不透明。 */
val NavSelectedContainer = Color(0xFF3E3520)
val NavSelectedContent = Color(0xFFFFF3D6)

/** 琥珀播放键上的图标色（深棕）。 */
val BrandAmberContent = Color(0xFF33270A)

/**
 * 夜间「森夜」风格令牌：深空底 + 荧光青柠强调 + 深橄榄弹层面。
 * 只借鉴配色与形态，不含任何第三方素材；日间风格完全不用这组色。
 */
object NightTokens {
    val bg = Color(0xFF0A0D12)
    val bgDeep = Color(0xFF07090D)
    val surface = Color(0xFF12161F)
    val surfaceHi = Color(0xFF171D29)
    val card = Color(0xFF10151E)
    val olive = Color(0xFF2B3324)
    val text = Color(0xFFF1F5E9)
    val textSecondary = Color(0xFF9AA3B4)
    val textWeak = Color(0xFF66707F)
    val lime = Color(0xFFD8FF4F)
    val limeDeep = Color(0xFFA9D629)
    val onLime = Color(0xFF1A2405)
    val onOlive = Color(0xFFE6F2C8)
}

/** 当前是否夜间风格；导航、弹层等少数组件读它切换颜色，业务屏只靠主题配色。 */
val LocalNightStyle = staticCompositionLocalOf { false }

/**
 * 压图遮罩：所有封面上的文字共用这一层——底部深色渐变（透明 → 黑 0.82）+ 白字，
 * 不再用浅色表面渐变压封面，避免封面自带文字与标题打架、深浅封面对比度不可控。
 */
val CoverScrimBrush: Brush = Brush.verticalGradient(
    0.35f to Color.Transparent,
    1f to Color.Black.copy(alpha = AppAlpha.scrim),
)

/** 在封面内容之上铺一层 [CoverScrimBrush]；调用方把标题行放在同一 Box 的底部并用白字。 */
@Composable
fun BoxScope.CoverScrim(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().background(CoverScrimBrush))
}
