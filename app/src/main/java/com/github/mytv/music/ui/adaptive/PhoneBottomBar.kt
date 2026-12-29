package com.github.mytv.music.ui.adaptive

import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationItemColors
import androidx.compose.material3.ShortNavigationBarItemDefaults
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.sp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.github.mytv.music.data.MiniPlayerTarget
import com.github.mytv.music.ui.Cover
import com.github.mytv.music.ui.MusicActions
import com.github.mytv.music.ui.MusicUiState
import com.github.mytv.music.ui.TopTab
import com.github.mytv.music.ui.visibleTopTabs
import com.github.mytv.music.ui.openLabel
import com.github.mytv.music.ui.components.LocalSelectionChrome
import com.github.mytv.music.ui.components.PlayButtonSize
import com.github.mytv.music.ui.components.PlayPauseButton
import com.github.mytv.music.ui.components.SelectionActionDock
import com.github.mytv.music.ui.components.rememberSettlingOffsetState
import com.github.mytv.music.ui.components.sharedNowPlayingCover
import com.github.mytv.music.ui.theme.BrandAmber
import com.github.mytv.music.ui.theme.BrandAmberContent
import com.github.mytv.music.ui.theme.LocalBlurPolicy
import com.github.mytv.music.ui.theme.LocalAppearance
import com.github.mytv.music.ui.theme.LocalNightStyle
import com.github.mytv.music.ui.theme.NavAnimStyle
import com.github.mytv.music.ui.theme.NavSelectedContainer
import com.github.mytv.music.ui.theme.NavSelectedContent
import com.github.mytv.music.ui.theme.NightTokens
import com.github.mytv.music.ui.theme.frosted
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val NavBarHeight = 64.dp
private val MiniHeight = 54.dp
private val MiniGap = 8.dp
/** 悬浮胶囊（与迷你播放器）离屏幕左右边和底边（手势条上沿）的距离。 */
private val FloatingMargin = 16.dp

/**
 * 浮层总高度（不含系统导航栏），列表底部要让出这么多。
 * 导航恒为悬浮胶囊：胶囊高 + 离底边 16dp；有迷你播放器（或多选 dock）时再加它的高与 8dp 间距。
 */
fun phoneOverlayHeight(hasMini: Boolean): Dp =
    NavBarHeight + FloatingMargin + if (hasMini) MiniHeight + MiniGap else 0.dp

/**
 * 手机底部：导航恒为悬浮椭圆胶囊（半透明磨砂），有歌没歌一个样，不再贴底变身；
 * 迷你播放器在胶囊上方同宽悬浮；多选时迷你播放器槽位换成悬浮多选菜单，胶囊形态不变。
 */
@Composable
fun PhoneBottomBar(
    state: MusicUiState,
    position: State<Long>,
    selected: String,
    actions: MusicActions,
    onSelect: (String) -> Unit,
    onOpenQueue: () -> Unit,
    modifier: Modifier = Modifier,
    showMiniPlayer: Boolean = true,
) {
    val blur = LocalBlurPolicy.current.enabled
    val container = MaterialTheme.colorScheme.surfaceContainerHigh
    val selection = LocalSelectionChrome.current?.current?.takeIf { it.showDock }
    val tabs = visibleTopTabs(state.hiddenTabs)
    Column(modifier.fillMaxWidth()) {
        if (showMiniPlayer || selection != null) {
            AnimatedContent(targetState = selection != null, label = "miniOrSelection") { selecting ->
                val content = selection
                if (selecting && content != null) {
                    SelectionActionDock(content, Modifier.padding(horizontal = FloatingMargin).padding(bottom = MiniGap))
                } else if (state.current != null && showMiniPlayer) {
                    MiniPlayer(state, position, actions, onOpenQueue, Modifier.padding(horizontal = FloatingMargin).padding(bottom = MiniGap))
                }
            }
        }
        // 悬浮椭圆胶囊：左右/底部留边距，系统导航栏高度让出来
        Box(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = FloatingMargin)
                .padding(bottom = FloatingMargin),
        ) {
            FloatingNavBar(
                selected = selected,
                tabs = tabs,
                onSelect = { route ->
                    // 普通导航保持可用，但选择状态属于当前页面，不能带去另一个入口。
                    selection?.state?.exit()
                    onSelect(route)
                },
                blur = blur,
                container = container,
            )
        }
    }
}

private val PillPadding = 8.dp

/** 导航选中色：深棕药丸 + 米白，未选中灰褐。手机胶囊与平板栏共用同一组令牌。 */
@Composable
private fun navItemColors(): NavigationItemColors {
    val night = LocalNightStyle.current
    return ShortNavigationBarItemDefaults.colors(
        // 日间深棕药丸 + 米白图标；夜间荧光青柠药丸 + 深色图标
        selectedIconColor = if (night) NightTokens.onLime else NavSelectedContent,
        // 标签在药丸下方、压在容器色上：日间 onSurface 加粗，夜间青柠
        selectedTextColor = if (night) NightTokens.lime else MaterialTheme.colorScheme.onSurface,
        selectedIndicatorColor = if (night) NightTokens.lime else NavSelectedContainer,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * 悬浮椭圆导航条：与迷你播放器同宽、全圆角、半透明磨砂（开模糊 frosted 78%，关模糊半透明实色 82%），
 * 阴影 Level 2，浅色主题再加一圈 1dp outlineVariant 40% 描边；深色只有阴影。
 * 选中项深棕药丸 + 米白图标/文字（不透明、加粗），未选中灰褐（onSurfaceVariant，深浅主题都可读）。
 * 大字号时跟着长高，不裁字。
 */
@Composable
private fun FloatingNavBar(
    selected: String,
    tabs: List<TopTab>,
    onSelect: (String) -> Unit,
    blur: Boolean,
    container: Color,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(percent = 50)
    // 跟着外壳配色走（详情页海报视图会换成深色），不看系统深浅色
    val light = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val outline = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    Row(
        modifier
            .fillMaxWidth()
            // M3 Level 2 = 3dp
            .shadow(3.dp, shape)
            .clip(shape)
            // frosted 的模糊层按矩形画，前面的 clip 把它裁成胶囊；关模糊也保留半透明
            .then(if (blur) Modifier.frosted(container.copy(alpha = 0.78f), shape) else Modifier.background(container.copy(alpha = 0.82f), shape))
            .then(if (light) Modifier.border(1.dp, outline, shape) else Modifier)
            .heightIn(min = NavBarHeight)
            .padding(horizontal = PillPadding)
            .selectableGroup(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEach { tab ->
            val on = selected == tab.route
            ShortNavigationBarItem(
                selected = on,
                onClick = { onSelect(tab.route) },
                icon = { NavAnimatedIcon(tab, on) },
                label = {
                    Text(
                        tab.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                    )
                },
                colors = navItemColors(),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * 悬浮胶囊迷你播放器。点按按设置打开播放页或海报墙，左滑下一首、右滑打开来源歌单并定位当前歌曲，
 * 上滑总是展开播放页，长按打开队列；手势都有对应的按钮或读屏自定义操作，读屏用户不需要手势。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MiniPlayer(state: MusicUiState, position: State<Long>, actions: MusicActions, onOpenQueue: () -> Unit, modifier: Modifier = Modifier) {
    val song = state.current ?: return
    val drag = rememberSettlingOffsetState()
    val threshold = with(LocalDensity.current) { 112.dp.toPx() }
    // 手势协程不随重组重启，阈值和回调都从最新状态读取
    val currentThreshold by rememberUpdatedState(threshold)
    val currentActions by rememberUpdatedState(actions)
    val blur = LocalBlurPolicy.current.enabled
    val container = MaterialTheme.colorScheme.surfaceContainerHigh
    val shape = RoundedCornerShape(20.dp)
    val source = state.currentSource?.providerName ?: song.source
    Box(
        modifier
            .fillMaxWidth()
            .height(MiniHeight)
            .shadow(8.dp, shape, ambientColor = Color.Black.copy(alpha = 0.3f), spotColor = Color.Black.copy(alpha = 0.3f))
            .clip(shape)
            .background(if (LocalNightStyle.current) NightTokens.olive else NavSelectedContainer),
    ) {
        Row(
            Modifier.fillMaxSize().padding(start = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Filled.MyLocation, null, tint = if (LocalNightStyle.current) NightTokens.onOlive else NavSelectedContent)
            Text(
                "打开来源歌单",
                color = if (LocalNightStyle.current) NightTokens.onOlive else NavSelectedContent,
                style = MaterialTheme.typography.labelLarge,
            )
        }
        Row(
            Modifier
                .fillMaxSize()
                .offset { IntOffset(drag.offset.roundToInt(), 0) }
                .clip(shape)
                .frosted(if (blur) container.copy(alpha = 0.78f) else container.copy(alpha = 0.82f), shape)
                .miniPlayerProgress(position, state.duration, state.current?.isLive == true)
            .combinedClickable(
                onClickLabel = state.miniPlayerTarget.openLabel,
                onLongClickLabel = "打开播放队列",
                onClick = actions::openNowPlaying,
                onLongClick = onOpenQueue,
            )
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { drag.begin() },
                    onDragEnd = {
                        val value = drag.offset
                        if (abs(value) > currentThreshold) {
                            if (value < 0) currentActions.transport("next") else currentActions.openPlaybackOrigin()
                        }
                        drag.settle()
                    },
                    onDragCancel = { drag.settle() },
                ) { change, amount ->
                    change.consume()
                    drag.add(amount * 0.6f)
                }
            }
            .pointerInput(Unit) {
                var total = 0f
                detectVerticalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = { if (total < -currentThreshold / 2) currentActions.openPlayer() },
                ) { change, amount ->
                    change.consume()
                    total += amount
                }
            }
            .semantics {
                contentDescription = "正在播放 ${song.title}，${song.displayArtist}"
                customActions = listOfNotNull(
                    CustomAccessibilityAction("下一首") { actions.transport("next"); true },
                    CustomAccessibilityAction("上一首") { actions.transport("previous"); true },
                    CustomAccessibilityAction("打开来源歌单并定位当前歌曲") { actions.openPlaybackOrigin(); true },
                    CustomAccessibilityAction("打开播放队列") { onOpenQueue(); true },
                    // 点按去了海报墙时，上滑展开播放页要有对应的读屏操作
                    if (state.miniPlayerTarget == MiniPlayerTarget.PosterWall) {
                        CustomAccessibilityAction("打开播放页") { actions.openPlayer(); true }
                    } else {
                        null
                    },
                )
            }
            .padding(start = 6.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Cover(song.cover, song.title, 40.dp, Modifier.sharedNowPlayingCover(RoundedCornerShape(10.dp)), corner = 10.dp)
        // 整行的读屏文案已包含歌名和歌手，这里的文字不再单独读
        Column(Modifier.weight(1f).clearAndSetSemantics {}) {
            Text(
                song.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${song.displayArtist} · $source",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        PlayPauseButton(
            state.playing, { actions.transport("play") }, size = PlayButtonSize.Compact,
            containerColor = if (LocalNightStyle.current) NightTokens.lime else BrandAmber,
            contentColor = if (LocalNightStyle.current) NightTokens.onLime else BrandAmberContent,
        )
        IconButton(onClick = { actions.transport("next") }, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Filled.SkipNext, "下一首", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(22.dp))
        }
    }
    }
}

/** 整条迷你播放器底边的 2dp 进度；只在绘制阶段读进度，不触发其他内容重组。 */
@Composable
private fun Modifier.miniPlayerProgress(position: State<Long>, duration: Long, live: Boolean = false): Modifier {
    val progressColor = if (LocalNightStyle.current) NightTokens.lime else BrandAmber
    val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    return drawBehind {
        val fraction = if (!live && duration > 0) (position.value.toFloat() / duration).coerceIn(0f, 1f) else 0f
        val lineHeight = 2.dp.toPx()
        val topLeft = Offset(0f, size.height - lineHeight)
        drawRect(trackColor, topLeft = topLeft, size = Size(size.width, lineHeight))
        drawRect(progressColor, topLeft = topLeft, size = Size(size.width * fraction, lineHeight))
    }
}

/**
 * 导航选中动画：样式在外观设置里选（[NavAnimStyle]），切换 Tab 时对新选中项播一次，
 * 萤火/弦光带轻微持续呼吸。减少动效开启时只画静态图标。纯绘制层，不影响点击与读屏。
 */
@Composable
private fun NavAnimatedIcon(tab: TopTab, selected: Boolean) {
    val appearance = LocalAppearance.current
    val style = appearance.navAnim
    val animate = selected && !appearance.reduceMotion && style != NavAnimStyle.None
    val night = LocalNightStyle.current
    val glow = if (night) NightTokens.lime else BrandAmber
    // 一次性进度：选中瞬间 0→1，各样式按它变形
    val progress = remember(tab.route, style) { Animatable(0f) }
    LaunchedEffect(selected, style, appearance.reduceMotion) {
        if (animate) {
            progress.snapTo(0f)
            when (style) {
                NavAnimStyle.Jelly -> progress.animateTo(1f, spring(dampingRatio = 0.32f, stiffness = 260f))
                NavAnimStyle.Plane -> progress.animateTo(1f, keyframes { durationMillis = 520 })
                else -> progress.animateTo(1f, tween(720))
            }
        } else {
            progress.snapTo(0f)
        }
    }
    // 持续呼吸（萤火光晕 / 弦光弧）
    val breathing = if (animate && (style == NavAnimStyle.Firefly || style == NavAnimStyle.StringLight)) {
        val transition = rememberInfiniteTransition(label = "navBreath")
        transition.animateFloat(
            initialValue = 0.55f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse),
            label = "navBreathAlpha",
        ).value
    } else 0f
    val p = progress.value
    Box(contentAlignment = Alignment.Center) {
        if (animate) {
            when (style) {
                NavAnimStyle.Firefly -> Canvas(Modifier.size(44.dp)) {
                    val r = size.minDimension / 2f
                    drawCircle(glow.copy(alpha = 0.16f * breathing), radius = r, center = center)
                    for (i in 0 until 3) {
                        val angle = i * 2.1f + breathing * 1.6f
                        val dist = r * 0.82f
                        drawCircle(
                            glow.copy(alpha = 0.85f * breathing),
                            radius = 2.2f,
                            center = Offset(center.x + cos(angle) * dist, center.y + sin(angle) * dist * 0.72f),
                        )
                    }
                }
                NavAnimStyle.Comet -> Canvas(Modifier.size(52.dp, 32.dp)) {
                    val alpha = (1f - p).coerceIn(0f, 1f)
                    if (alpha > 0f) {
                        drawLine(
                            glow.copy(alpha = 0.75f * alpha),
                            start = Offset(size.width * (0.05f + 0.35f * p), size.height * 0.78f),
                            end = Offset(size.width * 0.92f, size.height * 0.30f),
                            strokeWidth = 5f, cap = StrokeCap.Round,
                        )
                        drawCircle(glow.copy(alpha = 0.35f * alpha), radius = 11f, center = Offset(size.width * 0.78f, size.height * 0.42f))
                    }
                }
                NavAnimStyle.StringLight -> Canvas(Modifier.size(44.dp, 32.dp)) {
                    drawArc(
                        color = glow.copy(alpha = 0.9f * breathing),
                        startAngle = 200f, sweepAngle = 140f, useCenter = false,
                        topLeft = Offset(size.width * 0.08f, size.height * 0.28f),
                        size = Size(size.width * 0.84f, size.height * 0.9f),
                        style = Stroke(width = 2.6f, cap = StrokeCap.Round),
                    )
                }
                NavAnimStyle.Note -> {
                    val rise = p
                    Text(
                        "♪",
                        color = glow.copy(alpha = (1f - rise).coerceIn(0f, 1f)),
                        fontSize = 15.sp,
                        modifier = Modifier
                            .offset { IntOffset(14.dp.roundToPx(), (-6 - 18 * rise).dp.roundToPx()) }
                            .graphicsLayer { rotationZ = -12f * rise },
                    )
                }
                else -> Unit
            }
        }
        Icon(
            if (selected) tab.selectedIcon else tab.icon, null,
            modifier = Modifier.graphicsLayer {
                when {
                    !animate -> Unit
                    style == NavAnimStyle.Jelly -> {
                        // 压扁回弹：横向先胀后收，纵向反相，spring 过冲带出果冻感
                        scaleX = 1f + (1f - p) * 0.22f
                        scaleY = 0.78f + 0.22f * p
                    }
                    style == NavAnimStyle.Plane -> {
                        val hop = sin(p * Math.PI).toFloat()
                        translationY = -11.dp.toPx() * hop
                        rotationZ = -14f * hop
                        val s = 1f + 0.12f * hop
                        scaleX = s; scaleY = s
                    }
                    style == NavAnimStyle.Firefly || style == NavAnimStyle.StringLight -> {
                        val s = 1f + 0.05f * breathing
                        scaleX = s; scaleY = s
                        translationY = -1.5.dp.toPx() * breathing
                    }
                    style == NavAnimStyle.Comet -> {
                        val s = 0.85f + 0.15f * p
                        scaleX = s; scaleY = s
                    }
                    else -> Unit
                }
            },
        )
    }
}
