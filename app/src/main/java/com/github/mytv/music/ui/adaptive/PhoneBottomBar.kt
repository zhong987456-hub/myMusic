package com.github.mytv.music.ui.adaptive

import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ripple
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.zIndex
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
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
import kotlin.math.PI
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
    // 分层：底层单独画胶囊背景（阴影/裁剪/磨砂/描边），内容层不 clip——
    // 否则图标上跳、萤火光点、音符会被胶囊上沿裁掉，动画等于没做。
    Box(modifier.fillMaxWidth()) {
        Box(
            Modifier
                .matchParentSize()
                // M3 Level 2 = 3dp
                .shadow(3.dp, shape)
                .clip(shape)
                // frosted 的模糊层按矩形画，前面的 clip 把它裁成胶囊；关模糊也保留半透明
                .then(if (blur) Modifier.frosted(container.copy(alpha = 0.78f), shape) else Modifier.background(container.copy(alpha = 0.82f), shape))
                .then(if (light) Modifier.border(1.dp, outline, shape) else Modifier),
        )
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = NavBarHeight)
                .padding(horizontal = PillPadding)
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEach { tab ->
                NavCapsuleItem(
                    tab = tab,
                    selected = selected == tab.route,
                    onClick = { onSelect(tab.route) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/**
 * 胶囊导航单项（自绘，不用 ShortNavigationBarItem：它的图标槽位会把跳跃动画裁在指示器里，
 * 上一版动画因此几乎看不见）。选中药丸 54×30，图标动画在药丸上层自由跳出。
 */
@Composable
private fun NavCapsuleItem(tab: TopTab, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val night = LocalNightStyle.current
    // 点按计数：点已选中项也触发一次大跳跃，不只靠切换瞬间
    var clickPulse by remember(tab.route) { mutableIntStateOf(0) }
    val pill by animateColorAsState(
        targetValue = when {
            !selected -> Color.Transparent
            night -> NightTokens.lime
            else -> NavSelectedContainer
        },
        animationSpec = tween(220),
        label = "navPill",
    )
    val labelColor = when {
        selected && night -> NightTokens.lime
        selected -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(
        modifier
            .heightIn(min = NavBarHeight)
            .semantics {
                role = Role.Tab
                this.selected = selected
                contentDescription = tab.label
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 34.dp),
                onClick = { clickPulse++; onClick() },
            )
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .width(54.dp)
                .height(30.dp)
                .background(pill, RoundedCornerShape(percent = 50)),
            contentAlignment = Alignment.Center,
        ) {
            NavAnimatedIcon(tab, selected, clickPulse)
        }
        Text(
            tab.label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = labelColor,
        )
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
 * 导航选中动画（重写版）：样式在外观设置里选（[NavAnimStyle]）。
 *
 * 旧实现实测不动，疑似失效点：持续动效在条件分支里 rememberInfiniteTransition（hooks 顺序隐患）、
 * 位移只靠 graphicsLayer 捕获组合期算好的 hop 值。重写为最稳妥形态：
 * - 无限过渡无条件创建，[animate] 只控制幅度是否为 0；
 * - 动画状态（phase / progress）只在 offset / graphicsLayer / Canvas 绘制的 lambda 内读取，
 *   每帧失效刷新由布局/绘制阶段保证，不依赖重组；
 * - 位移走 Modifier.offset，缩放/旋转走 graphicsLayer，两者结合；
 * - 选中图标持续跳跃约 12dp、周期 900ms，点按/切换再叠加一次大跳。
 * 减少动效开启或样式为「无」时幅度为 0，只画静态图标。纯绘制层，不影响点击与读屏。
 */
@Composable
internal fun NavAnimatedIcon(
    tab: TopTab,
    selected: Boolean,
    clickPulse: Int = 0,
    styleOverride: NavAnimStyle? = null,
) {
    val appearance = LocalAppearance.current
    val style = styleOverride ?: appearance.navAnim
    val animate = selected && !appearance.reduceMotion && style != NavAnimStyle.None
    val night = LocalNightStyle.current
    val glow = if (night) NightTokens.lime else BrandAmber
    val iconTint = when {
        selected && night -> NightTokens.onLime
        selected -> NavSelectedContent
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    // 一次大跳：切换到本项、或点按本项（含已选中）时播 560ms
    val progress = remember(tab.route, style) { Animatable(0f) }
    LaunchedEffect(selected, style, appearance.reduceMotion, clickPulse) {
        if (animate && (selected || clickPulse > 0)) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(durationMillis = 560))
        } else {
            progress.snapTo(0f)
        }
    }
    // 持续跳跃相位：无条件创建无限过渡，animate 只决定幅度
    val transition = rememberInfiniteTransition(label = "navIdle")
    val phaseState = transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "navIdlePhase",
    )
    // 跳跃包络：持续跳（sin 一周期一跳）与大跳取大；状态在调用方 lambda 内读取
    fun hop(): Float {
        if (!animate) return 0f
        val idle = sin(phaseState.value * PI).toFloat()
        val big = sin(progress.value * PI).toFloat()
        return maxOf(idle, big)
    }
    fun breathing(): Float = 0.45f + 0.55f * sin(phaseState.value * PI).toFloat()
    Box(contentAlignment = Alignment.Center, modifier = Modifier.zIndex(1f)) {
        if (animate) {
            when (style) {
                NavAnimStyle.Firefly -> Canvas(Modifier.size(64.dp)) {
                    val breath = breathing()
                    val r = size.minDimension / 2f
                    drawCircle(glow.copy(alpha = 0.22f * breath), radius = r, center = center)
                    for (i in 0 until 5) {
                        val angle = i * 1.256f + breath * 2.2f
                        val dist = r * (0.72f + 0.18f * sin(breath * PI.toFloat() + i))
                        drawCircle(
                            glow.copy(alpha = 0.95f * breath),
                            radius = 4.2f,
                            center = Offset(center.x + cos(angle) * dist, center.y + sin(angle) * dist * 0.7f),
                        )
                    }
                }
                NavAnimStyle.Comet -> Canvas(Modifier.size(72.dp, 44.dp)) {
                    val p = progress.value
                    val alpha = maxOf((1f - p).coerceIn(0f, 1f), hop())
                    if (alpha > 0f) {
                        drawLine(
                            glow.copy(alpha = 0.9f * alpha),
                            start = Offset(size.width * (0.02f + 0.30f * p), size.height * 0.88f),
                            end = Offset(size.width * 0.88f, size.height * 0.18f),
                            strokeWidth = 8f, cap = StrokeCap.Round,
                        )
                        drawCircle(glow.copy(alpha = 0.45f * alpha), radius = 17f, center = Offset(size.width * 0.80f, size.height * 0.34f))
                        drawCircle(glow.copy(alpha = alpha), radius = 6f, center = Offset(size.width * 0.88f, size.height * 0.18f))
                    }
                }
                NavAnimStyle.StringLight -> Canvas(Modifier.size(64.dp, 44.dp)) {
                    val breath = breathing()
                    drawArc(
                        color = glow.copy(alpha = 0.95f * breath),
                        startAngle = 195f, sweepAngle = 150f, useCenter = false,
                        topLeft = Offset(size.width * 0.06f, size.height * 0.30f),
                        size = Size(size.width * 0.88f, size.height * 0.95f),
                        style = Stroke(width = 4.2f, cap = StrokeCap.Round),
                    )
                    val a = (195f + 150f * breath) * PI.toFloat() / 180f
                    drawCircle(
                        glow,
                        radius = 5f,
                        center = Offset(
                            size.width * 0.5f + cos(a) * size.width * 0.44f,
                            size.height * 0.775f + sin(a) * size.height * 0.475f,
                        ),
                    )
                }
                NavAnimStyle.Note -> {
                    Text(
                        "♪",
                        color = glow,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .offset {
                                val t = maxOf(progress.value, phaseState.value)
                                IntOffset(18.dp.roundToPx(), (-10 - 28 * t).dp.roundToPx())
                            }
                            .graphicsLayer {
                                alpha = (1f - maxOf(progress.value, phaseState.value)).coerceIn(0.15f, 1f)
                                rotationZ = -16f * progress.value
                            },
                    )
                    Text(
                        "♫",
                        color = glow,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .offset {
                                val t = maxOf(progress.value, phaseState.value)
                                IntOffset((-24).dp.roundToPx(), (-6 - 22 * t).dp.roundToPx())
                            }
                            .graphicsLayer {
                                alpha = (0.85f - maxOf(progress.value, phaseState.value)).coerceIn(0.1f, 0.85f)
                                rotationZ = 12f * progress.value
                            },
                    )
                }
                else -> Unit
            }
        }
        Icon(
            if (selected) tab.selectedIcon else tab.icon, null,
            tint = iconTint,
            modifier = Modifier
                .size(22.dp)
                .offset {
                    // 位移在布局阶段读动画状态，每帧真正移动
                    val h = hop()
                    val (dx, dy) = when (style) {
                        NavAnimStyle.Jelly -> 0f to -12f * h
                        NavAnimStyle.Plane -> 7f * h to -15f * h
                        NavAnimStyle.Firefly, NavAnimStyle.StringLight -> 0f to (-8f * h - 2f * breathing())
                        NavAnimStyle.Comet -> -6f * (1f - progress.value) * h to -11f * h
                        NavAnimStyle.Note -> 0f to -12f * h
                        NavAnimStyle.None -> 0f to 0f
                    }
                    IntOffset(dx.dp.roundToPx(), dy.dp.roundToPx())
                }
                .graphicsLayer {
                    if (!animate) return@graphicsLayer
                    val h = hop()
                    val p = progress.value
                    when (style) {
                        NavAnimStyle.Jelly -> {
                            val s = 1f + 0.32f * h
                            // 落回压扁：相位尾段横向变宽、纵向变矮
                            val squash = sin(phaseState.value * PI * 2).toFloat().coerceAtLeast(0f) *
                                (1f - h)
                            scaleX = s + 0.14f * squash
                            scaleY = s - 0.14f * squash
                        }
                        NavAnimStyle.Plane -> {
                            rotationZ = -20f * h
                            val s = 1f + 0.24f * h
                            scaleX = s; scaleY = s
                        }
                        NavAnimStyle.Firefly, NavAnimStyle.StringLight -> {
                            val s = 1f + 0.20f * h + 0.06f * breathing()
                            scaleX = s; scaleY = s
                        }
                        NavAnimStyle.Comet -> {
                            val s = 0.85f + 0.40f * h
                            scaleX = s; scaleY = s
                        }
                        NavAnimStyle.Note -> {
                            rotationZ = 10f * sin(phaseState.value * PI * 2).toFloat()
                            val s = 1f + 0.26f * h
                            scaleX = s; scaleY = s
                        }
                        NavAnimStyle.None -> Unit
                    }
                },
        )
    }
}

/**
 * 外观设置「导航动画」实时预览：药丸 + 会动的示例图标，所见即所得。
 * 与底部导航共用 [NavAnimatedIcon]，预览不动就说明减少动效开着或样式为「无」。
 */
@Composable
fun NavAnimPreview(style: NavAnimStyle, modifier: Modifier = Modifier) {
    val night = LocalNightStyle.current
    Box(
        modifier
            .width(72.dp)
            .height(44.dp)
            .background(
                if (night) NightTokens.lime else NavSelectedContainer,
                RoundedCornerShape(percent = 50),
            ),
        contentAlignment = Alignment.Center,
    ) {
        NavAnimatedIcon(TopTab.Playlists, selected = true, styleOverride = style)
    }
}
