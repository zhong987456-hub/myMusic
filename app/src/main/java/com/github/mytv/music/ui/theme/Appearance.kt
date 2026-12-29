package com.github.mytv.music.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.materialkolor.PaletteStyle
import com.github.mytv.music.data.HapticStrength
import com.github.mytv.music.data.INTERFACE_SCALE_DEFAULT
import com.github.mytv.music.data.INTERFACE_SCALE_RANGE
import kotlin.math.abs

/** 品牌松绿，封面取色失败、没有壁纸取色时的兜底种子色。 */
val BrandSeed = Color(0xFF006B5F)

enum class ColorSource(val label: String, val hint: String) {
    Cover("跟随封面", "默认"),
    Wallpaper("系统壁纸", "Android 8.1+"),
    Brand("品牌松绿", "#006B5F"),
    Custom("自选颜色", "色板"),
}

enum class SchemeStyle(val label: String, val palette: PaletteStyle) {
    TonalSpot("柔和", PaletteStyle.TonalSpot),
    Vibrant("鲜明", PaletteStyle.Vibrant),
    Expressive("表现力", PaletteStyle.Expressive),
    Fidelity("保真", PaletteStyle.Fidelity),
}

/** 界面风格：日间是归弦原 UI；夜间是深空底 + 荧光青柠的「森夜」风，开启时覆盖配色来源与深浅设置。 */
enum class UiStyle(val label: String) {
    Day("日间 · 归弦"),
    Night("夜间 · 森夜"),
}

/** 底部导航选中动画样式；减少动效开启时一律不播。 */
enum class NavAnimStyle(val label: String) {
    None("无"),
    StringLight("线条猫"),
    Firefly("萤火"),
    Jelly("果冻"),
    Plane("纸飞机"),
    Cat("小猫"),
    Comet("彗星"),
    Note("音符"),
}

/** 背景壁纸：11 张内置场景图；枚举名同时作为 drawable 资源名。 */
enum class WallpaperStyle(val label: String) {
    Scene1("窗边眠猫"),
    Scene2("月夜听风"),
    Scene3("星月梦境"),
    Scene4("翠谷秘境"),
    Scene5("云端星桥"),
    Scene6("林间瀑布"),
    Scene7("彩虹溪谷"),
    Scene8("森林清泉"),
    Scene9("冰晶仙境"),
    Scene10("梦幻云海"),
    Scene11("莲池仙境"),
}

enum class BlurMode(val label: String) {
    Auto("自动"),
    On("开"),
    Off("关"),
}

/** 布局模式：自动按设备判断，其余同时把屏幕方向锁到对应形态。 */
enum class LayoutMode(val label: String) {
    Auto("自动"),
    Phone("手机竖屏"),
    Tablet("平板横屏"),
    Tv("电视横屏"),
}

/**
 * 界面文字大小：把 [scale] 乘到系统字号上，只调整文字，dp 尺寸不变。
 * 列表和卡片会随着文字变高或变矮。
 */
enum class FontScale(val label: String, val scale: Float) {
    Small("小", 0.8f),
    Medium("中", 0.9f),
    Standard("标准", 1f),
    Large("大", 1.15f),
    Larger("更大", 1.3f),
    Largest("特大", 1.5f),
    ;

    companion object {
        fun of(scale: Float): FontScale = entries.minByOrNull { abs(it.scale - scale) } ?: Standard
    }
}

internal val HapticStrength.label: String
    get() = when (this) {
        HapticStrength.Off -> "关闭"
        HapticStrength.Light -> "轻微"
        HapticStrength.Standard -> "标准"
        HapticStrength.Strong -> "强烈"
    }

/** 外观设置的完整快照，主题层只读这一个对象。 */
@Immutable
data class Appearance(
    val theme: String = "system",
    val layout: LayoutMode = LayoutMode.Auto,
    val colorSource: ColorSource = ColorSource.Cover,
    val customSeed: Int = BrandSeed.toArgb(),
    val browseStyle: SchemeStyle = SchemeStyle.TonalSpot,
    val playerStyle: SchemeStyle = SchemeStyle.Vibrant,
    val contrast: Float = 0.5f,
    /** 页面整体缩放百分比；同时作用于 dp 与 sp，100 表示跟随系统。 */
    val interfaceScale: Int = INTERFACE_SCALE_DEFAULT,
    val fontScale: FontScale = FontScale.Standard,
    val amoled: Boolean = false,
    val blur: BlurMode = BlurMode.Auto,
    val reduceMotion: Boolean = false,
    val hapticStrength: HapticStrength = HapticStrength.Standard,
    val uiStyle: UiStyle = UiStyle.Day,
    val navAnim: NavAnimStyle = NavAnimStyle.StringLight,
    /** 背景壁纸开关；关时浏览界面是纯色底。 */
    val wallpaperEnabled: Boolean = false,
    val wallpaper: WallpaperStyle = WallpaperStyle.Scene1,
    val lastSeed: Int = 0,
) {
    val nightStyle: Boolean get() = uiStyle == UiStyle.Night

    fun isDark(system: Boolean): Boolean = if (nightStyle) true else when (theme) {
        "dark" -> true
        "light" -> false
        else -> system
    }
}

/**
 * 抵消 [Appearance.interfaceScale] 之后的 dp：同一个值在界面比例调大调小时物理大小不变。
 * 二维码这类要固定大小、不跟着页面缩放的元素用。
 */
internal fun unscaledDp(value: Dp, interfaceScale: Int): Dp {
    val scale = interfaceScale.coerceIn(INTERFACE_SCALE_RANGE).toFloat() / INTERFACE_SCALE_DEFAULT
    return if (scale == 1f) value else value / scale
}

/** 自选颜色的色板：覆盖色相环，彩度足够让 HCT 生成有区分度的配色。 */
val CustomSeedSwatches = listOf(
    Color(0xFF006B5F), Color(0xFF1F6F78), Color(0xFF3A5BA0), Color(0xFF4B3F9E),
    Color(0xFF7D4BA0), Color(0xFFD9668F), Color(0xFFB8322A), Color(0xFFE8833A),
    Color(0xFFB08B47), Color(0xFF5E7D3A),
)
