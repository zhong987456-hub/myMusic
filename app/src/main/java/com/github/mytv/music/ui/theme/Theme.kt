package com.github.mytv.music.ui.theme

import android.app.WallpaperManager
import android.content.Context
import android.os.Build
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.material3.dynamicColorScheme
import com.materialkolor.material3.ktx.animateColorScheme
import com.materialkolor.material3.rememberDynamicColorScheme
import com.github.mytv.music.R
import com.github.mytv.music.data.INTERFACE_SCALE_DEFAULT
import com.github.mytv.music.data.INTERFACE_SCALE_RANGE
import com.github.mytv.music.ui.components.ProvideAppHaptics

val LocalAppearance = staticCompositionLocalOf { Appearance() }

/** 当前生效的种子色，播放页用它生成自己的深色 Vibrant 配色。 */
val LocalSeedColor = staticCompositionLocalOf { BrandSeed }

/** 电视焦点反色块使用同一主题种子的浅色配色；手机不读取。 */
internal val LocalTvFocusScheme = staticCompositionLocalOf<Lazy<ColorScheme>> { lazy { lightColorScheme() } }

/**
 * Roboto Flex：保留字重、字宽、斜度三个轴，只含拉丁字符的可变字体（约 214KB），中文由系统字体回退显示。
 * 界面只调字重，字宽、斜度留在默认值（100、0），和只有字重轴时渲染一样；歌词分享卡片才用到另两个轴。
 * Android 8.0 以下不支持可变字体的轴，只声明常规字重，让 Compose 合成粗体，否则所有字重都会显示成常规。
 */
private val RobotoFlex: FontFamily = if (Build.VERSION.SDK_INT >= 26) {
    FontFamily(
        listOf(300, 400, 500, 600, 700, 800, 900).map { weight ->
            Font(
                R.font.roboto_flex,
                FontWeight(weight),
                variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
            )
        },
    )
} else {
    FontFamily(Font(R.font.roboto_flex, FontWeight.Normal))
}

/** M3 基线字号；强调只改字重，不改字号。标签类文字用等宽数字，时间和计数不跳动。 */
val AppTypography = typographyWith(RobotoFlex)

private fun typographyWith(family: FontFamily): Typography {
    val base = Typography()
    return base.copy(
    displayLarge = base.displayLarge.copy(fontFamily = family),
    displayLargeEmphasized = base.displayLargeEmphasized.copy(fontFamily = family),
    displayMedium = base.displayMedium.copy(fontFamily = family),
    displayMediumEmphasized = base.displayMediumEmphasized.copy(fontFamily = family),
    displaySmall = base.displaySmall.copy(fontFamily = family, fontWeight = FontWeight.Bold),
    displaySmallEmphasized = base.displaySmallEmphasized.copy(fontFamily = family),
    headlineLarge = base.headlineLarge.copy(fontFamily = family, fontWeight = FontWeight.Bold),
    headlineLargeEmphasized = base.headlineLargeEmphasized.copy(fontFamily = family),
    headlineMedium = base.headlineMedium.copy(fontFamily = family, fontWeight = FontWeight.Bold),
    headlineMediumEmphasized = base.headlineMediumEmphasized.copy(fontFamily = family),
    headlineSmall = base.headlineSmall.copy(fontFamily = family, fontWeight = FontWeight.Bold),
    headlineSmallEmphasized = base.headlineSmallEmphasized.copy(fontFamily = family),
    titleLarge = base.titleLarge.copy(fontFamily = family, fontWeight = FontWeight.SemiBold),
    titleLargeEmphasized = base.titleLargeEmphasized.copy(fontFamily = family),
    titleMedium = base.titleMedium.copy(fontFamily = family),
    titleMediumEmphasized = base.titleMediumEmphasized.copy(fontFamily = family),
    titleSmall = base.titleSmall.copy(fontFamily = family),
    titleSmallEmphasized = base.titleSmallEmphasized.copy(fontFamily = family),
    bodyLarge = base.bodyLarge.copy(fontFamily = family),
    bodyLargeEmphasized = base.bodyLargeEmphasized.copy(fontFamily = family),
    bodyMedium = base.bodyMedium.copy(fontFamily = family),
    bodyMediumEmphasized = base.bodyMediumEmphasized.copy(fontFamily = family),
    bodySmall = base.bodySmall.copy(fontFamily = family),
    bodySmallEmphasized = base.bodySmallEmphasized.copy(fontFamily = family),
    labelLarge = base.labelLarge.copy(fontFamily = family, fontFeatureSettings = "tnum"),
    labelLargeEmphasized = base.labelLargeEmphasized.copy(fontFamily = family),
    labelMedium = base.labelMedium.copy(fontFamily = family, fontFeatureSettings = "tnum"),
    labelMediumEmphasized = base.labelMediumEmphasized.copy(fontFamily = family),
    labelSmall = base.labelSmall.copy(fontFamily = family, fontFeatureSettings = "tnum"),
    labelSmallEmphasized = base.labelSmallEmphasized.copy(fontFamily = family),
    )
}

private const val COLOR_TRANSITION_MS = 450

/**
 * 电视焦点块使用当前种子色生成浅色配色，避免深色电视界面上只显示一圈描边。
 */
internal fun tvFocusScheme(seed: Color, style: com.materialkolor.PaletteStyle, contrast: Double): ColorScheme {
    val light = dynamicColorScheme(
        seedColor = seed,
        isDark = false,
        isAmoled = false,
        style = style,
        contrastLevel = contrast,
        specVersion = ColorSpec.SpecVersion.SPEC_2025,
    )
    val plate = light.surfaceContainerHighest
    val chip = light.surfaceDim
    return light.copy(
        background = plate,
        surface = plate,
        surfaceBright = plate,
        surfaceContainerLowest = plate,
        surfaceContainerLow = plate,
        surfaceContainer = plate,
        surfaceContainerHigh = plate,
        surfaceContainerHighest = chip,
        surfaceVariant = chip,
        secondaryContainer = chip,
        onSecondaryContainer = light.onSurface,
    )
}

@Composable
internal fun rememberTvFocusScheme(seed: Color, style: com.materialkolor.PaletteStyle, contrast: Double): Lazy<ColorScheme> =
    remember(seed, style, contrast) { lazy { tvFocusScheme(seed, style, contrast) } }

/** 页面比例只乘一次 density；sp 会随 density 缩放，文字大小再独立乘到 fontScale。 */
internal fun appDensity(source: Density, interfaceScale: Int, fontScale: FontScale): Density {
    val scale = interfaceScale.coerceIn(INTERFACE_SCALE_RANGE).toFloat() / INTERFACE_SCALE_DEFAULT
    if (scale == 1f && fontScale == FontScale.Standard) return source
    return Density(source.density * scale, source.fontScale * fontScale.scale)
}

@Composable
fun MyMusicTheme(appearance: Appearance, coverSeed: Color?, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scaledDensity = remember(density, appearance.interfaceScale, appearance.fontScale) {
        appDensity(density, appearance.interfaceScale, appearance.fontScale)
    }
    val physicalTv = remember(context) { context.isTelevision() }
    val tv = physicalTv || appearance.layout == LayoutMode.Tv
    val dark = appearance.effectiveDark(isSystemInDarkTheme(), physicalTv)
    val wallpaperSeed = remember(context) { context.wallpaperSeed() }
    val seed = remember(appearance, coverSeed, wallpaperSeed) { appearance.effectiveSeed(coverSeed, wallpaperSeed) }
    val scheme = remember(seed, dark, appearance) { appColorScheme(seed, dark, appearance) }
    CompositionLocalProvider(
        LocalAppearance provides appearance,
        LocalNightStyle provides appearance.nightStyle,
        LocalDensity provides scaledDensity,
        LocalSeedColor provides seed,
        LocalBlurPolicy provides rememberBlurPolicy(appearance.blur, tv),
        LocalTvFocusScheme provides rememberTvFocusScheme(seed, appearance.browseStyle.palette, appearance.contrast.toDouble()),
    ) {
        ThemeCrossFadeHost(
            themeKey = dark to appearance.nightStyle,
            enabled = !appearance.reduceMotion,
        ) {
            ProvideAppHaptics(appearance.hapticStrength) {
                MaterialExpressiveTheme(
                    colorScheme = animated(scheme, appearance.reduceMotion),
                    motionScheme = if (appearance.reduceMotion) MotionScheme.standard() else MotionScheme.expressive(),
                    typography = AppTypography,
                    shapes = AppShapes,
                ) { OnSurfaceContent(content) }
            }
        }
    }
}

/** 当前外观实际生效的深浅：电视固定深色。主题和启动窗口底色共用这一份判断。 */
internal fun Appearance.effectiveDark(systemDark: Boolean, physicalTv: Boolean): Boolean =
    nightStyle || physicalTv || layout == LayoutMode.Tv || isDark(systemDark)

/** 当前外观实际生效的种子色；封面取色还没取到时用上次的，再退到品牌色。 */
internal fun Appearance.effectiveSeed(coverSeed: Color?, wallpaperSeed: Color?): Color = when (colorSource) {
    ColorSource.Cover -> coverSeed ?: lastSeed.takeIf { it != 0 }?.let(::Color) ?: BrandSeed
    ColorSource.Wallpaper -> wallpaperSeed ?: BrandSeed
    ColorSource.Brand -> BrandSeed
    ColorSource.Custom -> Color(customSeed)
}

/** App 主题配色。启动窗口底色也用这同一份算法，界面首帧的 surface 和它一致。 */
internal fun appColorScheme(seed: Color, dark: Boolean, appearance: Appearance): ColorScheme =
    if (appearance.nightStyle) NightColorScheme else dynamicColorScheme(
        seedColor = seed,
        isDark = dark,
        isAmoled = appearance.amoled,
        style = appearance.browseStyle.palette,
        contrastLevel = appearance.contrast.toDouble(),
        specVersion = ColorSpec.SpecVersion.SPEC_2025,
    )

/** 夜间「森夜」固定配色：深空底、荧光青柠强调、深橄榄容器面；开启时覆盖种子色与深浅设置。 */
internal val NightColorScheme: ColorScheme = darkColorScheme(
    primary = NightTokens.lime,
    onPrimary = NightTokens.onLime,
    primaryContainer = NightTokens.olive,
    onPrimaryContainer = NightTokens.onOlive,
    inversePrimary = NightTokens.limeDeep,
    secondary = Color(0xFFC6E88A),
    onSecondary = Color(0xFF24330A),
    secondaryContainer = Color(0xFF39432A),
    onSecondaryContainer = NightTokens.onOlive,
    tertiary = Color(0xFF9FD8C9),
    onTertiary = Color(0xFF0B2E28),
    tertiaryContainer = Color(0xFF1E3A34),
    onTertiaryContainer = Color(0xFFCDEEE2),
    background = NightTokens.bg,
    onBackground = NightTokens.text,
    surface = NightTokens.bg,
    onSurface = NightTokens.text,
    surfaceVariant = NightTokens.surfaceHi,
    onSurfaceVariant = NightTokens.textSecondary,
    surfaceTint = NightTokens.lime,
    inverseSurface = NightTokens.text,
    inverseOnSurface = NightTokens.bgDeep,
    error = Color(0xFFFFB4A8),
    onError = Color(0xFF5F1410),
    errorContainer = Color(0xFF7A271E),
    onErrorContainer = Color(0xFFFFDAD3),
    outline = Color.White.copy(alpha = 0.13f),
    outlineVariant = Color.White.copy(alpha = 0.08f),
    scrim = Color.Black,
    surfaceBright = NightTokens.surfaceHi,
    surfaceDim = NightTokens.bgDeep,
    surfaceContainerLowest = NightTokens.bgDeep,
    surfaceContainerLow = NightTokens.card,
    surfaceContainer = NightTokens.surface,
    surfaceContainerHigh = NightTokens.surfaceHi,
    surfaceContainerHighest = Color(0xFF1E2635),
)

/**
 * 播放页固定深色，用同一个种子色生成彩度更高的 Vibrant 配色。
 * [seed] 默认是当前种子色；歌词分享页传打开那一刻的种子色，切歌后配色不跟着变。
 */
@Composable
fun PlayerTheme(seed: Color = LocalSeedColor.current, content: @Composable () -> Unit) {
    val appearance = LocalAppearance.current
    if (appearance.nightStyle) {
        MaterialExpressiveTheme(
            colorScheme = animated(NightColorScheme, appearance.reduceMotion),
            motionScheme = if (appearance.reduceMotion) MotionScheme.standard() else MotionScheme.expressive(),
            typography = AppTypography,
            shapes = AppShapes,
        ) { OnSurfaceContent(content) }
        return
    }
    val scheme = rememberDynamicColorScheme(
        seedColor = seed,
        isDark = true,
        isAmoled = false,
        style = appearance.playerStyle.palette,
        contrastLevel = appearance.contrast.toDouble(),
        specVersion = ColorSpec.SpecVersion.SPEC_2025,
    )
    CompositionLocalProvider(
        LocalTvFocusScheme provides rememberTvFocusScheme(seed, appearance.playerStyle.palette, appearance.contrast.toDouble()),
    ) {
        MaterialExpressiveTheme(
            colorScheme = animated(scheme, appearance.reduceMotion),
            motionScheme = if (appearance.reduceMotion) MotionScheme.standard() else MotionScheme.expressive(),
            typography = AppTypography,
            shapes = AppShapes,
        ) { OnSurfaceContent(content) }
    }
}

/** 没有 Surface 包着的文字和图标默认用 onSurface，而不是 Compose 的默认黑色（深色主题下会看不见）。 */
@Composable
private fun OnSurfaceContent(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface, content = content)
}

@Composable
private fun animated(scheme: ColorScheme, reduceMotion: Boolean): ColorScheme =
    if (reduceMotion) scheme else animateColorScheme(scheme, animationSpec = { tween(COLOR_TRANSITION_MS) })

/** 壁纸取色：Android 12+ 读系统强调色，8.1+ 读壁纸主色。 */
internal fun Context.wallpaperSeed(): Color? = runCatching {
    when {
        Build.VERSION.SDK_INT >= 31 -> Color(getColor(android.R.color.system_accent1_500))
        Build.VERSION.SDK_INT >= 27 -> WallpaperManager.getInstance(this)
            .getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
            ?.primaryColor
            ?.toArgb()
            ?.let(::Color)
        else -> null
    }
}.getOrNull()


/**
 * 日夜切换时保留上一帧整屏画面并在新主题上方淡出。
 * 空闲时只更新 GraphicsLayer 录制，不生成位图；切换完成后立即释放快照引用。
 */
@Composable
private fun ThemeCrossFadeHost(
    themeKey: Pair<Boolean, Boolean>,
    enabled: Boolean,
    content: @Composable () -> Unit,
) {
    val captureLayer = rememberGraphicsLayer()
    var lastThemeKey by remember { mutableStateOf(themeKey) }
    var snapshot by remember { mutableStateOf<ImageBitmap?>(null) }
    val progress = remember { Animatable(1f) }

    LaunchedEffect(themeKey, enabled) {
        val changed = lastThemeKey != themeKey
        lastThemeKey = themeKey
        snapshot = null
        progress.snapTo(1f)
        if (!changed || !enabled || captureLayer.size.width <= 0 || captureLayer.size.height <= 0) {
            return@LaunchedEffect
        }

        val previousFrame = try {
            captureLayer.toImageBitmap()
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        } ?: return@LaunchedEffect

        snapshot = previousFrame
        progress.snapTo(0f)
        try {
            // 让新主题先在快照下完成首帧布局和绘制，再开始揭示。
            withFrameNanos { }
            withFrameNanos { }
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = COLOR_TRANSITION_MS,
                    easing = FastOutSlowInEasing,
                ),
            )
        } finally {
            snapshot = null
        }
    }

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .drawWithContent {
                    captureLayer.record {
                        this@drawWithContent.drawContent()
                    }
                    drawLayer(captureLayer)
                },
        ) {
            content()
        }

        snapshot?.let { image ->
            Canvas(Modifier.fillMaxSize()) {
                val alpha = (1f - progress.value).coerceIn(0f, 1f)
                if (alpha > 0f) {
                    drawImage(
                        image = image,
                        dstSize = IntSize(
                            width = size.width.roundToInt().coerceAtLeast(1),
                            height = size.height.roundToInt().coerceAtLeast(1),
                        ),
                        alpha = alpha,
                    )
                }
            }
        }
    }
}
