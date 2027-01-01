package com.github.mytv.music.ui.adaptive

import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ripple
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.zIndex
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.Easing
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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

private val NavBarHeight = 72.dp
private val MiniHeight = 60.dp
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
                    MiniPlayer(state, position, actions, onOpenQueue, Modifier.padding(horizontal = 8.dp).padding(bottom = MiniGap))
                }
            }
        }
        // 悬浮椭圆胶囊：左右/底部留边距，系统导航栏高度让出来
        Box(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                // 导航胶囊比迷你播放器更宽，给四个入口和动画图标留出空间。
                .padding(horizontal = 8.dp)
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
    // 对齐闪猫 DockNavView.JUMP_COLORS / nextColor：每次真正切换入口时按固定序列循环。
    val jumpColors = listOf(
        Color(0xFFD8FF4F), Color(0xFF6FC3FF), Color(0xFFFF8FB1),
        Color(0xFFB39DFF), Color(0xFFFFC46B),
    )
    // DockNavView.applyColors：初始 colorIdx=0；若强调色命中跳色表则定位到对应项。
    // BrandAmber 不在跳色表中时仍从 0 起步；第一次切换先 nextColor()，因此落到浅蓝。
    val initialAccent = if (LocalNightStyle.current) NightTokens.lime else BrandAmber
    val initialColorIndex = jumpColors.indexOfFirst { it == initialAccent }.let { if (it < 0) 0 else it }
    var jumpColorIndex by remember { mutableIntStateOf(initialColorIndex) }
    var hasJumped by remember { mutableStateOf(false) }
    var jumpPulse by remember { mutableIntStateOf(0) }
    var jumpDirection by remember { mutableIntStateOf(1) }
    val jumpColor = if (hasJumped) jumpColors[jumpColorIndex] else initialAccent
    // 跟着外壳配色走（详情页海报视图会换成深色），不看系统深浅色
    val light = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val outline = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    // 分层：底层单独画胶囊背景（阴影/裁剪/磨砂/描边），内容层不 clip——
    // 否则图标上跳、萤火光点、音符会被胶囊上沿裁掉，动画等于没做。
    Box(modifier.fillMaxWidth()) {
        Box(
            Modifier
                .matchParentSize()
                // 轻微立体感：柔和投影 + 高光/暗边描边，深浅主题保持一致。
                .shadow(
                    5.dp,
                    shape,
                    ambientColor = Color.Black.copy(alpha = 0.18f),
                    spotColor = Color.Black.copy(alpha = 0.22f),
                )
                .clip(shape)
                // 背景按 60% 透明处理（40% 底色）；磨砂开关不影响透明度。
                .then(if (blur) Modifier.frosted(container.copy(alpha = 0.7f), shape) else Modifier.background(container.copy(alpha = 0.7f), shape))
                .border(
                    1.dp,
                    androidx.compose.ui.graphics.Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.30f),
                            outline.copy(alpha = 0.85f),
                            Color.Black.copy(alpha = 0.18f),
                        ),
                    ),
                    shape,
                ),
        )
        BoxWithConstraints(
            Modifier.fillMaxWidth().heightIn(min = NavBarHeight).padding(horizontal = PillPadding),
        ) {
            val slotWidth = maxWidth / tabs.size.coerceAtLeast(1)
            val selectedIndex = tabs.indexOfFirst { it.route == selected }.coerceAtLeast(0)
            // 闪猫 DockNavView.selectedTint：选中入口文字与动画图标共用当前跳色；
            // 浅色背景按原版 55% RGB 压暗，深色背景直接使用动画色。
            val selectedTextColor = if (light) {
                Color(jumpColor.red * 0.55f, jumpColor.green * 0.55f, jumpColor.blue * 0.55f, jumpColor.alpha)
            } else jumpColor
            val iconX by animateDpAsState(
                targetValue = slotWidth * selectedIndex + (slotWidth - 64.dp) / 2,
                // DockNavView.jumpTo：520ms，p²(3−2p) 平滑插值。
                animationSpec = tween(
                    durationMillis = 520,
                    // 原版 ValueAnimator 先过 AccelerateDecelerateInterpolator，
                    // 再由更新回调执行 p²(3−2p)；这里按相同顺序复合两层插值。
                    easing = Easing {
                        val accelerated = (cos((it + 1f) * PI).toFloat() + 1f) / 2f
                        accelerated * accelerated * (3f - 2f * accelerated)
                    },
                ),
                label = "dockIconTravel",
            )
            Row(
                Modifier.fillMaxWidth().heightIn(min = NavBarHeight).selectableGroup(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    NavCapsuleItem(
                        tab = tab,
                        selected = selected == tab.route,
                        selectedTextColor = selectedTextColor,
                        onClick = {
                            // 原版 jumpTo 按“当前图标实际停留位置 → 目标位置”确定 faceDir。
                            // 快速连续点击时，图标可能仍在两项之间，不能只比较选中项索引。
                            val targetIndex = tabs.indexOfFirst { it.route == tab.route }
                            val targetX = slotWidth * targetIndex + (slotWidth - 64.dp) / 2
                            if (targetX < iconX) jumpDirection = -1
                            else if (targetX > iconX) jumpDirection = 1
                            // 与 DockNavView.jumpTo 一致：由用户点击触发跳色和跳跃；
                            // 外部页面状态恢复/程序化切换不擅自改变动画颜色。
                            jumpColorIndex = (jumpColorIndex + 1) % jumpColors.size
                            hasJumped = true
                            jumpPulse++
                            onSelect(tab.route)
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            // 闪猫原版 onDraw：投影固定绘制在当前 selected tab 中心，不跟随飞行中的图标。
            val visibleJumpColor = if (light) {
                Color(jumpColor.red * 0.76f, jumpColor.green * 0.76f, jumpColor.blue * 0.76f, jumpColor.alpha)
            } else jumpColor
            val rippleTransition = rememberInfiniteTransition(label = "dockNavRipple")
            val ripplePhase = rippleTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
                label = "dockNavRipplePhase",
            )
            Canvas(Modifier.fillMaxWidth().height(NavBarHeight).zIndex(1f).offset(y = (-4).dp)) {
                val pulse = 0.55f + 0.45f * sin(ripplePhase.value * 2f * PI * 2.4f).toFloat()
                val rippleX = slotWidth.toPx() * (selectedIndex + 0.5f)
                val rippleTop = 41f.dp.toPx()
                val rippleSize = Size(30f.dp.toPx(), 8f.dp.toPx())
                drawOval(
                    visibleJumpColor.copy(alpha = (76f + 72f * pulse) / 255f),
                    Offset(rippleX - 15f.dp.toPx(), rippleTop),
                    rippleSize,
                    style = Stroke(width = 1.2f.dp.toPx()),
                )
                drawOval(
                    visibleJumpColor.copy(alpha = (28f + 24f * pulse) / 255f),
                    Offset(rippleX - 15f.dp.toPx(), rippleTop),
                    rippleSize,
                )
            }
            // 单一共享动画图标：切换入口时从上次停留位置滑到新位置，图形和光晕一起移动。
            Box(
                Modifier.offset(x = iconX, y = (-4).dp).size(64.dp, 44.dp).zIndex(2f),
                contentAlignment = Alignment.Center,
            ) {
                NavAnimatedIcon(
                    tabs[selectedIndex],
                    selected = true,
                    clickPulse = jumpPulse,
                    colorOverride = jumpColor,
                    directionOverride = jumpDirection,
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
private fun NavCapsuleItem(tab: TopTab, selected: Boolean, selectedTextColor: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val night = LocalNightStyle.current
    // 点按计数：点已选中项也触发一次大跳跃，不只靠切换瞬间
    var clickPulse by remember(tab.route) { mutableIntStateOf(0) }
    val labelColor = if (selected) selectedTextColor else MaterialTheme.colorScheme.onSurfaceVariant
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
            .padding(vertical = 0.dp)
            // 点击热区与常规图标同步上移 2dp；文字用反向偏移保持原位，避免贴近底边。 
            .offset(y = (-4).dp), 
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // 闪猫原版 drawTab：未选中入口仍显示各自的常规图标；共享动画只替代当前选中图标。
        Box(Modifier.size(64.dp, 44.dp), contentAlignment = Alignment.Center) {
            if (!selected) {
                Icon(
                    tab.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    // 普通图标下移，使顶部与动画图标停稳时的顶部对齐；仅移动图标本身。
                    modifier = Modifier.size(22.dp).offset(y = 11.dp),
                )
            }
        }
        // 椭圆投影位于 41–49dp；文字布局顶部从 54dp 开始，与投影底部保持 5dp 间距。
        Spacer(Modifier.height(12.dp))
        // 闪猫原版导航文字始终保留；动画只替代选中位置的普通图标。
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
    // 首次进入保持唱片圆形态；只有用户操作播放控制/播放器本体才展开。
    var expanded by remember { mutableStateOf(false) }
    var activityTick by remember { mutableIntStateOf(0) }
    fun registerActivity() {
        activityTick++
        expanded = true
    }
    LaunchedEffect(expanded, activityTick) {
        if (expanded) {
            delay(30_000)
            expanded = false
        }
    }
    // 播放时唱片持续旋转，暂停时停在当前封面角度。
    val discTransition = rememberInfiniteTransition(label = "miniPlayerDisc")
    val discRotation by discTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "miniPlayerDiscRotation",
    )
    val threshold = with(LocalDensity.current) { 112.dp.toPx() }
    val currentThreshold by rememberUpdatedState(threshold)
    val currentActions by rememberUpdatedState(actions)
    val blur = LocalBlurPolicy.current.enabled
    val container = MaterialTheme.colorScheme.surfaceContainerHigh
    val shape = RoundedCornerShape(percent = 50)
    val discProgressColor = if (LocalNightStyle.current) NightTokens.lime else BrandAmber
    val source = state.currentSource?.providerName ?: song.source
    BoxWithConstraints(modifier.fillMaxWidth().height(MiniHeight)) {
        // 收缩时固定在右侧为圆形；展开时只向左延伸，左右边距与导航栏一致。
        val animatedWidth by animateDpAsState(
            targetValue = if (expanded) maxWidth else MiniHeight,
            animationSpec = tween(durationMillis = 320),
            label = "miniPlayerExpandWidth",
        )
        Box(
            Modifier
                .width(animatedWidth)
                .height(MiniHeight)
                .align(Alignment.CenterEnd)
                .shadow(10.dp, shape, ambientColor = discProgressColor.copy(alpha = 0.42f), spotColor = discProgressColor.copy(alpha = 0.32f))
                .clip(shape)
        ) {
            if (!expanded) {
                // 圆形收缩态：封面铺满圆形，中央只保留播放/暂停控制。
                Box(
                    Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .then(if (blur) Modifier.frosted(container.copy(alpha = 0.7f), CircleShape) else Modifier.background(container.copy(alpha = 0.7f), CircleShape))
                        .clickable { registerActivity() }
                        .semantics {
                            contentDescription = "展开迷你播放器，正在播放 \${song.title}，\${song.displayArtist}"
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Cover(
                        song.cover,
                        song.title,
                        MiniHeight,
                        Modifier.sharedNowPlayingCover(CircleShape).graphicsLayer {
                            rotationZ = if (state.playing) discRotation else 0f
                        },
                        corner = 25.dp,
                    )
                    // 播放键外圈：灰白底环作为轨道，按当前歌曲进度逐步填入主题强调色。
                    // 78dp 画布为60dp圆环预留外侧柔光空间；轨道和进度弧都按60dp外径绘制。
                    Canvas(Modifier.size(78.dp)) {
                        val strokeWidth = 3.dp.toPx()
                        val diameter = MiniHeight.toPx() - strokeWidth
                        val ringTopLeft = Offset(center.x - diameter / 2f, center.y - diameter / 2f)
                        // 外圆使用柔和灰白色，避免亮白描边压住封面；光晕沿用播放进度强调色。
                        val haloRadius = diameter / 2f + 9.dp.toPx()
                        drawCircle(
                            brush = androidx.compose.ui.graphics.Brush.radialGradient(
                                colorStops = arrayOf(
                                    0f to Color.Transparent,
                                    0.72f to Color.Transparent,
                                    0.88f to discProgressColor.copy(alpha = 0.28f),
                                    1f to Color.Transparent,
                                ),
                                center = center,
                                radius = haloRadius,
                            ),
                            radius = haloRadius,
                            center = center,
                        )
                        drawCircle(
                            color = Color(0xFFBFC5CC),
                            radius = diameter / 2f,
                            style = Stroke(width = strokeWidth),
                        )
                        val fraction = if (!song.isLive && state.duration > 0L) {
                            (position.value.toFloat() / state.duration.toFloat()).coerceIn(0f, 1f)
                        } else 0f
                        if (fraction > 0f) {
                            drawArc(
                                color = discProgressColor,
                                startAngle = -90f,
                                sweepAngle = 360f * fraction,
                                useCenter = false,
                                topLeft = ringTopLeft,
                                size = androidx.compose.ui.geometry.Size(diameter, diameter),
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                            )
                        }
                    }
                    // 控制图标直接叠在封面上，不再绘制实心圆底；播放三角与暂停双竖线共用日/夜主题强调色。
                    // 只让图标周围 32dp 区域响应播放控制；不使用 Material IconButton，
                    // 避免其最小触控尺寸扩张后吞掉圆形封面外围的展开点击。
                    Box(
                        Modifier
                            .size(38.dp)
                            .clickable(
                                onClickLabel = if (state.playing) "暂停" else "播放",
                                role = Role.Button,
                            ) { registerActivity(); actions.transport("play") }
                            .semantics {
                                role = Role.Button
                                contentDescription = if (state.playing) "暂停" else "播放"
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (state.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = discProgressColor,
                            modifier = Modifier.size(if (state.playing) 24.dp else 29.dp),
                        )
                    }
                }
            } else {
                Row(
                    Modifier
                        .fillMaxSize()
                        .offset { IntOffset(drag.offset.roundToInt(), 0) }
                        .clip(shape)
                        .then(if (blur) Modifier.frosted(container.copy(alpha = 0.7f), shape) else Modifier.background(container.copy(alpha = 0.7f), shape))
                        .miniPlayerProgress(position, state.duration, song.isLive)
                        .combinedClickable(
                            onClickLabel = state.miniPlayerTarget.openLabel,
                            onLongClickLabel = "打开播放队列",
                            onClick = { registerActivity(); actions.openNowPlaying() },
                            onLongClick = { registerActivity(); onOpenQueue() },
                        )
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragStart = { registerActivity(); drag.begin() },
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
                                onDragStart = { registerActivity(); total = 0f },
                                onDragEnd = { if (total < -currentThreshold / 2) currentActions.openPlayer() },
                            ) { change, amount ->
                                change.consume()
                                total += amount
                            }
                        }
                        .semantics {
                            contentDescription = "正在播放 \${song.title}，\${song.displayArtist}"
                            customActions = listOfNotNull(
                                CustomAccessibilityAction("下一首") { registerActivity(); actions.transport("next"); true },
                                CustomAccessibilityAction("上一首") { registerActivity(); actions.transport("previous"); true },
                                CustomAccessibilityAction("打开来源歌单并定位当前歌曲") { registerActivity(); actions.openPlaybackOrigin(); true },
                                CustomAccessibilityAction("打开播放队列") { registerActivity(); onOpenQueue(); true },
                                if (state.miniPlayerTarget == MiniPlayerTarget.PosterWall) {
                                    CustomAccessibilityAction("打开播放页") { registerActivity(); actions.openPlayer(); true }
                                } else null,
                                CustomAccessibilityAction("收起迷你播放器") { expanded = false; true },
                            )
                        }
                        .padding(start = 6.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Cover(
                        song.cover,
                        song.title,
                        36.dp,
                        Modifier.sharedNowPlayingCover(RoundedCornerShape(10.dp)),
                        corner = 10.dp,
                    )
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
                            "\${song.displayArtist} · $source",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    PlayPauseButton(
                        state.playing,
                        { registerActivity(); actions.transport("play") },
                        size = PlayButtonSize.Compact,
                        containerColor = if (LocalNightStyle.current) NightTokens.lime else BrandAmber,
                        contentColor = if (LocalNightStyle.current) NightTokens.onLime else BrandAmberContent,
                    )
                    IconButton(onClick = { registerActivity(); actions.transport("next") }, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Filled.SkipNext, "下一首", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(22.dp))
                    }
                    IconButton(onClick = { expanded = false }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Filled.KeyboardArrowDown, "收起迷你播放器", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(22.dp))
                    }
                }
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
    colorOverride: Color? = null,
    directionOverride: Int = 1,
) {
    val appearance = LocalAppearance.current
    val style = styleOverride ?: appearance.navAnim
    val animate = selected && !appearance.reduceMotion && style != NavAnimStyle.None
    // 共享导航图标首次显示时只进入待机态；只有真实点击才触发跳跃。
    // 设置页预览通过 styleOverride 保留首次自动演示。
    val jumpAnimationActive = animate && (clickPulse > 0 || styleOverride != null)
    val night = LocalNightStyle.current
    val rawGlow = colorOverride ?: if (night) NightTokens.lime else BrandAmber
    // 日间白底下浅色跳色容易失去轮廓；保持原色相，仅适度压低明度增强线条对比。
    val lightSurface = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val glow = if (lightSurface) {
        Color(
            red = rawGlow.red * 0.84f,
            green = rawGlow.green * 0.84f,
            blue = rawGlow.blue * 0.84f,
            alpha = rawGlow.alpha,
        )
    } else rawGlow

    // 选中/重复点按时做一次较大的弹跳；平时保留轻柔的待机起伏。
    val progress = remember(tab.route, style) { Animatable(0f) }
    LaunchedEffect(selected, style, appearance.reduceMotion, clickPulse, styleOverride) {
        if (jumpAnimationActive) {
            progress.snapTo(0f)
            progress.animateTo(
                1f,
                tween(
                    durationMillis = 520,
                    // 与共享图标位置完全一致：先 AccelerateDecelerate，再执行原版 smoothstep。
                    easing = Easing {
                        val accelerated = (cos((it + 1f) * PI).toFloat() + 1f) / 2f
                        accelerated * accelerated * (3f - 2f * accelerated)
                    },
                ),
            )
        } else {
            progress.snapTo(1f)
        }
    }
    val transition = rememberInfiniteTransition(label = "dockNavIdle")
    val phase = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "dockNavPhase",
    )
    // DockNavView.onDraw 的水母参数：飞行时按 sin(30*flight) 摆动，
    // 停稳后按 sin(idlePhase*2π*2.4) 轻摆；体型挤压只跟随飞行弧线。
    val jellyFlight = if (jumpAnimationActive) progress.value.coerceIn(0f, 1f) else 1f
    val jellySquash = sin(jellyFlight * PI).toFloat()
    // 原版 onDraw 的 p5 同时传给线条猫鱼鳍和水母触须：
    // 飞行时 sin(30*flight)*0.34，停稳后 sin(idlePhase*2π*2.4)*0.16。
    val jellyWobble = if (jellyFlight < 1f) {
        sin(30f * jellyFlight) * 0.34f
    } else {
        sin(phase.value * 2f * PI * 2.4f).toFloat() * 0.16f
    }
    // 原版 onDraw 基础旋转：飞行时=-faceDir*18*sin(2π*flight)，
    // 停稳后=3*sin(2π*idlePhase)；各图标再按自身方法应用方向与系数。
    val dockFlight = if (jumpAnimationActive) progress.value.coerceIn(0f, 1f) else 1f
    val dockRotation = if (dockFlight < 1f) {
        -directionOverride * 18f * sin(dockFlight * 2f * PI).toFloat()
    } else {
        3f * sin(phase.value * 2f * PI).toFloat()
    }
    // 原版 drawFirefly 的 p5：飞行取 flight，停稳取 idlePhase，
    // 再计算 sin(phase * 2π * 3.4) 作为翅膀摆角输入。
    val dockDynamic = if (dockFlight < 1f) {
        sin(dockFlight * 2f * PI * 3.4f).toFloat()
    } else {
        sin(phase.value * 2f * PI * 3.4f).toFloat()
    }
    val iconTint = when {
        selected && night -> NightTokens.lime
        selected -> NavSelectedContent
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(contentAlignment = Alignment.Center, modifier = Modifier.zIndex(1f)) {
        if (animate) {
            Canvas(
                Modifier
                    // 扩大绘制画布，避免 38dp 径向光晕被图标槽位裁切。
                .size(88.dp)
                    // 动画图标到椭圆投影保持 12dp 视觉间距，并为椭圆到文字预留空隙。
                    .offset(y = 10.dp)
                    .graphicsLayer {
                        rotationZ = when (style) {
                            NavAnimStyle.StringLight -> dockRotation * 0.7f
                            NavAnimStyle.Cat -> dockRotation * 0.25f * directionOverride
                            NavAnimStyle.Plane -> dockRotation * 1.15f
                            NavAnimStyle.Note -> 0.3f * dockRotation * directionOverride
                            else -> 0f
                        }
                        scaleX = when (style) {
                            NavAnimStyle.StringLight -> directionOverride.toFloat()
                            NavAnimStyle.Plane -> directionOverride.toFloat()
                            NavAnimStyle.Jelly -> directionOverride * (1f - 0.10f * jellySquash)
                            NavAnimStyle.Firefly -> directionOverride.toFloat()
                            else -> 1f
                        }
                        scaleY = if (style == NavAnimStyle.Jelly) 1f + 0.14f * jellySquash else 1f
                    },
            ) {
                // 画布放大仅用于完整显示光晕，图标仍保持原来的约 1.1dp 绘制比例。
                val unit = 1.22.dp.toPx()
                val cx = size.width / 2f
                // 原版 onDraw：飞行弧线 17dp；停稳后以 ±1.4dp 做轻微待机起伏。
                val hopY = if (dockFlight < 1f) {
                    sin(dockFlight * PI).toFloat() * 17f.dp.toPx()
                } else {
                    sin(phase.value * 2f * PI).toFloat() * 1.4f.dp.toPx()
                }
                val cy = size.height / 2f - 3.08f.dp.toPx() - hopY

                // 日间白底增强可见度：先铺一层极淡的中性暗色柔边作对比底，
                // 再叠加更明亮的主题色光晕；夜间仍只保留彩色光晕，避免过亮。
                // 七种导航动画统一收敛外围光晕：主体线条保持清晰，减少雾化扩散。
                val haloRadius = 34.dp.toPx()
                if (!night) {
                    drawCircle(
                        brush = androidx.compose.ui.graphics.Brush.radialGradient(
                            colorStops = arrayOf(
                                0f to Color(0xFF263238).copy(alpha = 0.08f),
                                0.58f to Color(0xFF263238).copy(alpha = 0.03f),
                                1f to Color.Transparent,
                            ),
                            center = Offset(cx, cy),
                            radius = haloRadius,
                        ),
                        radius = haloRadius,
                        center = Offset(cx, cy),
                    )
                }
                drawCircle(
                    brush = androidx.compose.ui.graphics.Brush.radialGradient(
                        colorStops = arrayOf(
                            0f to glow.copy(alpha = 0x88 / 255f),
                            0.55f to glow.copy(alpha = 0x30 / 255f),
                            1f to Color.Transparent,
                        ),
                        center = Offset(cx, cy),
                        radius = haloRadius,
                    ),
                    radius = haloRadius,
                    center = Offset(cx, cy),
                )

                val stroke = Stroke(width = 2.0f * unit, cap = StrokeCap.Round)
                when (style) {
                    NavAnimStyle.StringLight -> {
                        // 闪猫参考包的线条猫头部朝上；归弦旧绘制路径上下反向，这里只翻转图形本体，
                        // 不翻转跳跃轨迹与外围光晕，确保猫头朝上、底部朝下。
                        scale(scaleX = 1f, scaleY = -1f, pivot = Offset(cx, cy)) {
                        // 闪猫原版 DockNavView.drawFish：尖耳轮廓、弧形脸线、侧鳍与眼睛。
                        val dp = { value: Float -> value.dp.toPx() }
                        val fishRadius = dp(9.5f)
                        val outline = Path().apply {
                            // 按 DockNavView.drawFish 的原始 tailPath 逐段还原。
                            moveTo(cx - fishRadius * 0.78f, cy + fishRadius * 0.34f)
                            lineTo(cx - fishRadius * 0.54f, cy + fishRadius * 1.14f)
                            lineTo(cx - fishRadius * 0.10f, cy + fishRadius * 0.78f)
                            cubicTo(
                                cx - fishRadius * 0.04f, cy + fishRadius * 0.84f,
                                cx + fishRadius * 0.04f, cy + fishRadius * 0.84f,
                                cx + fishRadius * 0.10f, cy + fishRadius * 0.78f,
                            )
                            lineTo(cx + fishRadius * 0.54f, cy + fishRadius * 1.14f)
                            lineTo(cx + fishRadius * 0.78f, cy + fishRadius * 0.34f)
                            cubicTo(
                                cx + fishRadius,
                                cy + fishRadius * 0.02f,
                                cx + fishRadius * 0.90f,
                                cy - fishRadius * 0.70f,
                                cx,
                                cy - fishRadius * 0.84f,
                            )
                            cubicTo(
                                cx - fishRadius * 0.90f,
                                cy - fishRadius * 0.70f,
                                cx - fishRadius,
                                cy + fishRadius * 0.02f,
                                cx - fishRadius * 0.78f,
                                cy + fishRadius * 0.34f,
                            )
                            close()
                        }
                        drawPath(outline, glow.copy(alpha = 0x22 / 255f), style = Stroke(width = dp(4.4f), cap = StrokeCap.Round))
                        drawPath(outline, glow, style = Stroke(width = dp(2.0f), cap = StrokeCap.Round))
                        val fin = Path().apply {
                            moveTo(cx + fishRadius * 0.70f, cy + fishRadius * 0.52f)
                            cubicTo(
                                cx + fishRadius * 1.34f, cy + fishRadius * 0.46f + fishRadius * 1.7f * jellyWobble,
                                cx + fishRadius * 1.30f, cy - fishRadius * 0.12f + fishRadius * 1.7f * jellyWobble,
                                cx + fishRadius * 0.96f, cy - fishRadius * 0.48f,
                            )
                        }
                        drawPath(fin, glow.copy(alpha = 0x22 / 255f), style = Stroke(width = dp(4f), cap = StrokeCap.Round))
                        drawPath(fin, glow, style = Stroke(width = dp(2.0f), cap = StrokeCap.Round))
                        drawCircle(glow, dp(1f), Offset(cx - fishRadius * 0.30f, cy - fishRadius * 0.04f))
                        drawCircle(glow, dp(1f), Offset(cx + fishRadius * 0.30f, cy - fishRadius * 0.04f))
                        val detail = Stroke(width = dp(1.05f), cap = StrokeCap.Round)
                        drawLine(glow, Offset(cx - fishRadius * 0.92f, cy + fishRadius * 0.30f), Offset(cx - fishRadius * 0.42f, cy + fishRadius * 0.17f), strokeWidth = detail.width)
                        drawLine(glow, Offset(cx - fishRadius * 0.94f, cy + fishRadius * 0.32f), Offset(cx - fishRadius * 0.44f, cy + fishRadius * 0.30f), strokeWidth = detail.width)
                        drawLine(glow, Offset(cx + fishRadius * 0.42f, cy + fishRadius * 0.17f), Offset(cx + fishRadius * 0.92f, cy + fishRadius * 0.30f), strokeWidth = detail.width)
                        drawLine(glow, Offset(cx + fishRadius * 0.44f, cy + fishRadius * 0.30f), Offset(cx + fishRadius * 0.94f, cy + fishRadius * 0.32f), strokeWidth = detail.width)
                        // 线条猫面部补充：左右各三根胡须、粉色鼻尖和微笑嘴线。
                        val whiskerWidth = dp(1.05f)
                        drawLine(glow, Offset(cx - fishRadius * 1.55f, cy - fishRadius * 0.30f), Offset(cx - fishRadius * 0.72f, cy - fishRadius * 0.14f), strokeWidth = whiskerWidth)
                        drawLine(glow, Offset(cx - fishRadius * 1.62f, cy + fishRadius * 0.02f), Offset(cx - fishRadius * 0.72f, cy + fishRadius * 0.02f), strokeWidth = whiskerWidth)
                        drawLine(glow, Offset(cx - fishRadius * 1.52f, cy + fishRadius * 0.34f), Offset(cx - fishRadius * 0.72f, cy + fishRadius * 0.18f), strokeWidth = whiskerWidth)
                        drawLine(glow, Offset(cx + fishRadius * 0.72f, cy - fishRadius * 0.14f), Offset(cx + fishRadius * 1.55f, cy - fishRadius * 0.30f), strokeWidth = whiskerWidth)
                        drawLine(glow, Offset(cx + fishRadius * 0.72f, cy + fishRadius * 0.02f), Offset(cx + fishRadius * 1.62f, cy + fishRadius * 0.02f), strokeWidth = whiskerWidth)
                        drawLine(glow, Offset(cx + fishRadius * 0.72f, cy + fishRadius * 0.18f), Offset(cx + fishRadius * 1.52f, cy + fishRadius * 0.34f), strokeWidth = whiskerWidth)
                        val nose = Path().apply {
                            moveTo(cx, cy + fishRadius * 0.10f)
                            lineTo(cx - fishRadius * 0.16f, cy - fishRadius * 0.02f)
                            lineTo(cx + fishRadius * 0.16f, cy - fishRadius * 0.02f)
                            close()
                        }
                        drawPath(nose, Color(0xFFFFB5C2))
                        val mouthColor = Color(0xFF171A12)
                        drawLine(mouthColor, Offset(cx, cy + fishRadius * 0.10f), Offset(cx, cy + fishRadius * 0.30f), strokeWidth = dp(0.75f))
                        drawLine(mouthColor, Offset(cx, cy + fishRadius * 0.30f), Offset(cx - fishRadius * 0.22f, cy + fishRadius * 0.38f), strokeWidth = dp(0.75f))
                        drawLine(mouthColor, Offset(cx, cy + fishRadius * 0.30f), Offset(cx + fishRadius * 0.22f, cy + fishRadius * 0.38f), strokeWidth = dp(0.75f))
                                            }
                    }
                    NavAnimStyle.Cat -> {
                        // 闪猫原版 DockNavView.drawCatNav：双三角耳、圆脸、深色双眼和四根胡须。
                        val catRadius = 6.8.dp.toPx()
                        val leftEar = Path().apply {
                            moveTo(cx - catRadius * 0.85f, cy - catRadius * 0.35f)
                            lineTo(cx - catRadius * 0.62f, cy - catRadius * 1.25f)
                            lineTo(cx - catRadius * 0.08f, cy - catRadius * 0.78f)
                            close()
                        }
                        val rightEar = Path().apply {
                            moveTo(cx + catRadius * 0.85f, cy - catRadius * 0.35f)
                            lineTo(cx + catRadius * 0.62f, cy - catRadius * 1.25f)
                            lineTo(cx + catRadius * 0.08f, cy - catRadius * 0.78f)
                            close()
                        }
                        
                            drawPath(leftEar, glow)
                        drawPath(leftEar, Color.White.copy(alpha = 0.24f), style = Stroke(width = 0.75.dp.toPx(), cap = StrokeCap.Round))
                            drawPath(rightEar, glow)
                        drawPath(rightEar, Color.White.copy(alpha = 0.24f), style = Stroke(width = 0.75.dp.toPx(), cap = StrokeCap.Round))
                            drawCircle(glow, catRadius, Offset(cx, cy))
                        drawCircle(Color.White.copy(alpha = 0.18f), catRadius, Offset(cx, cy), style = Stroke(width = 0.75.dp.toPx()))
                            val eyeColor = Color(0xFF171A12)
                            val eyeRadius = 0.95.dp.toPx()
                            drawCircle(eyeColor, eyeRadius, Offset(cx - catRadius * 0.34f, cy - catRadius * 0.08f))
                            drawCircle(eyeColor, eyeRadius, Offset(cx + catRadius * 0.34f, cy - catRadius * 0.08f))
                            val whiskerWidth = 1.05.dp.toPx()
                            // 三根胡须分别向外展开，线端落在脸颊外侧，避免被圆脸填充遮住。
                            drawLine(glow, Offset(cx - catRadius * 1.62f, cy - catRadius * 0.34f), Offset(cx - catRadius * 0.78f, cy - catRadius * 0.16f), strokeWidth = whiskerWidth)
                            drawLine(glow, Offset(cx - catRadius * 1.68f, cy + catRadius * 0.02f), Offset(cx - catRadius * 0.78f, cy + catRadius * 0.02f), strokeWidth = whiskerWidth)
                            drawLine(glow, Offset(cx - catRadius * 1.58f, cy + catRadius * 0.38f), Offset(cx - catRadius * 0.78f, cy + catRadius * 0.20f), strokeWidth = whiskerWidth)
                            drawLine(glow, Offset(cx + catRadius * 0.78f, cy - catRadius * 0.16f), Offset(cx + catRadius * 1.62f, cy - catRadius * 0.34f), strokeWidth = whiskerWidth)
                            drawLine(glow, Offset(cx + catRadius * 0.78f, cy + catRadius * 0.02f), Offset(cx + catRadius * 1.68f, cy + catRadius * 0.02f), strokeWidth = whiskerWidth)
                            drawLine(glow, Offset(cx + catRadius * 0.78f, cy + catRadius * 0.20f), Offset(cx + catRadius * 1.58f, cy + catRadius * 0.38f), strokeWidth = whiskerWidth)
                            // 鼻尖与微笑嘴线，采用深色细线保证浅色、深色主题下都清楚。
                            val nose = Path().apply {
                                moveTo(cx, cy + catRadius * 0.10f)
                                lineTo(cx - catRadius * 0.16f, cy - catRadius * 0.02f)
                                lineTo(cx + catRadius * 0.16f, cy - catRadius * 0.02f)
                                close()
                            }
                            drawPath(nose, Color(0xFFFFB5C2))
                            val mouthColor = Color(0xFF171A12)
                            drawLine(mouthColor, Offset(cx, cy + catRadius * 0.10f), Offset(cx, cy + catRadius * 0.30f), strokeWidth = 0.75.dp.toPx())
                            drawLine(mouthColor, Offset(cx, cy + catRadius * 0.30f), Offset(cx - catRadius * 0.22f, cy + catRadius * 0.38f), strokeWidth = 0.75.dp.toPx())
                            drawLine(mouthColor, Offset(cx, cy + catRadius * 0.30f), Offset(cx + catRadius * 0.22f, cy + catRadius * 0.38f), strokeWidth = 0.75.dp.toPx())
                        
                    }
                    NavAnimStyle.Firefly -> {
                        // 闪猫原版 DockNavView.drawFirefly：双翼、柔光身体、渐变核心与两颗尾部光点。
                        val dp = { value: Float -> value.dp.toPx() }
                        val outer = androidx.compose.ui.graphics.Brush.radialGradient(
                            colorStops = arrayOf(
                                0f to glow.copy(alpha = 0x96 / 255f),
                                0.55f to glow.copy(alpha = 0x28 / 255f),
                                1f to Color.Transparent,
                            ),
                            center = Offset(cx, cy),
                            radius = dp(13f),
                        )
                        drawCircle(outer, radius = dp(13f), center = Offset(cx, cy))
                        val wingColor = Color(0x98FFFFFF)
                        // 原版 drawFirefly：两片翅膀分别绕 (0,-3dp) 反向摆动，
                        // 摆角为 30 + 26 * p5；整只萤火虫再按 faceDir 水平镜像。
                        val wingAngle = 30f + 26f * dockDynamic
                        val wingPivot = Offset(cx, cy - dp(3f))
                        rotate(wingAngle, pivot = wingPivot) {
                            drawOval(
                                wingColor,
                                topLeft = Offset(cx - dp(8f), cy - dp(11f)),
                                size = Size(dp(10f), dp(10f)),
                            )
                        }
                        rotate(-wingAngle, pivot = wingPivot) {
                            drawOval(
                                wingColor,
                                topLeft = Offset(cx - dp(2f), cy - dp(11f)),
                                size = Size(dp(10f), dp(10f)),
                            )
                        }
                        val shadedGlow = glow.copy(
                            red = glow.red * 0.78f,
                            green = glow.green * 0.78f,
                            blue = glow.blue * 0.78f,
                        )
                        val coreBrush = androidx.compose.ui.graphics.Brush.radialGradient(
                            colorStops = arrayOf(
                                0f to Color.White,
                                0.6f to glow,
                                1f to shadedGlow,
                            ),
                            center = Offset(cx - dp(1.2f), cy - dp(1.4f)),
                            radius = dp(6.5f),
                        )
                        drawCircle(coreBrush, radius = dp(5.2f), center = Offset(cx, cy))
                        drawCircle(glow.copy(alpha = 0x78 / 255f), dp(1.1f), Offset(cx - dp(10f), cy + dp(4f)))
                        drawCircle(glow.copy(alpha = 0x78 / 255f), dp(0.8f), Offset(cx - dp(13f), cy - dp(2f)))
                    }
                    NavAnimStyle.Jelly -> {
                        // 闪猫原版 DockNavView.drawJelly：宽扁水母主体、半透明描边、三根摆动触须和双眼。
                        val dp = { value: Float -> value.dp.toPx() }
                        val width = dp(20f)
                        val height = dp(15f)
                        val halfWidth = width / 2f
                        val halfHeight = height / 2f
                        val jelly = Path().apply {
                            moveTo(cx - halfWidth, cy + height * 0.12f)
                            cubicTo(
                                cx - halfWidth, cy - height * 0.78f,
                                cx + halfWidth, cy - height * 0.78f,
                                cx + halfWidth, cy + height * 0.12f,
                            )
                            quadraticTo(cx + width * 0.26f, cy + height * 0.38f, cx + width * 0.08f, cy + height * 0.10f)
                            quadraticTo(cx, cy - height * 0.04f, cx - width * 0.08f, cy + height * 0.10f)
                            quadraticTo(cx - width * 0.26f, cy + height * 0.38f, cx - halfWidth, cy + height * 0.12f)
                            close()
                        }
                        drawPath(jelly, glow.copy(alpha = 0xE1 / 255f))
                        drawPath(jelly, Color.White.copy(alpha = 0x30 / 255f), style = Stroke(width = dp(1.15f)))
                        drawOval(
                            Color.White.copy(alpha = 0x55 / 255f),
                            Offset(cx - width * 0.30f, cy - height * 0.36f),
                            Size(width * 0.36f, height * 0.26f),
                        )
                        for (i in -1..1) {
                            val x = i * width * 0.24f
                            val wave = sin(2.2f * jellyWobble + i) * dp(2.4f)
                            val tentacle = Path().apply {
                                moveTo(cx + x, cy + height * 0.06f)
                                cubicTo(
                                    cx + x + wave, cy + height * 0.24f,
                                    cx + x - wave, cy + height * 0.34f,
                                    cx + x + wave * 0.6f, cy + height * 0.46f,
                                )
                            }
                            drawPath(
                                tentacle,
                                glow.copy(alpha = 0xBE / 255f),
                                style = Stroke(width = dp(1.85f), cap = StrokeCap.Round),
                            )
                        }
                        val darkEye = Color(0xFF0A0E14)
                        drawCircle(darkEye, dp(1.6f), Offset(cx - dp(4.2f), cy - dp(1.2f)))
                        drawCircle(darkEye, dp(1.6f), Offset(cx + dp(4.2f), cy - dp(1.2f)))
                        drawCircle(Color.White.copy(alpha = 0x55 / 255f), dp(1.1f), Offset(cx - dp(2.9f), cy - dp(0.6f)))
                        drawCircle(Color.White.copy(alpha = 0x55 / 255f), dp(1.1f), Offset(cx + dp(2.9f), cy - dp(0.6f)))
                    }
                    NavAnimStyle.Plane -> {
                        // 闪猫原版 DockNavView.drawPlane：三段尾迹、双翼分色机身和中轴描线。
                        val dp = { value: Float -> value.dp.toPx() }
                        
                            val trailColor = glow.copy(alpha = 0x5A / 255f)
                            for (i in 1..3) {
                                val left = -dp(10f) - i * dp(5.2f)
                                drawRoundRect(
                                    trailColor,
                                    topLeft = Offset(cx + left, cy + dp(1.4f)),
                                    size = Size(dp(2.6f), dp(0.7f)),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(dp(1f)),
                                )
                            }
                            val upperWing = Path().apply {
                                moveTo(cx + dp(13f), cy)
                                lineTo(cx - dp(10f), cy - dp(7.4f))
                                lineTo(cx - dp(4f), cy)
                                close()
                            }
                            drawPath(upperWing, Color(0xFFF3F6EE))
                            drawPath(upperWing, Color.White.copy(alpha = 0.72f), style = Stroke(width = dp(0.75f), cap = StrokeCap.Round))
                            val lowerWing = Path().apply {
                                moveTo(cx + dp(13f), cy)
                                lineTo(cx - dp(4f), cy)
                                lineTo(cx - dp(9f), cy + dp(6.6f))
                                close()
                            }
                            drawPath(lowerWing, Color(0xFFD3DBCF))
                            drawPath(lowerWing, Color.White.copy(alpha = 0.55f), style = Stroke(width = dp(0.75f), cap = StrokeCap.Round))
                            val centerWing = Path().apply {
                                moveTo(cx + dp(13f), cy)
                                lineTo(cx - dp(4f), cy)
                                lineTo(cx + dp(1.2f), cy - dp(1.5f))
                                close()
                            }
                            drawPath(centerWing, glow)
                            drawLine(
                                Color(0x4D000000),
                                Offset(cx + dp(13f), cy),
                                Offset(cx - dp(4f), cy),
                                strokeWidth = dp(1.05f),
                            )
                        
                    }
                    NavAnimStyle.Comet -> {
                        // 闪猫原版 DockNavView.drawComet：三层渐隐彗尾、白色彗核和高光。
                        val direction = directionOverride.toFloat()
                        val dp = { value: Float -> value.dp.toPx() }
                        for (i in 3 downTo 1) {
                            val alpha = (0x22 + (3 - i) * 0x1A) / 255f
                            val tailX = cx - direction * i * dp(4.4f)
                            val tailY = cy - i * dp(0.7f)
                            val tailRadius = dp(5.4f) - i * dp(0.9f)
                            drawCircle(glow.copy(alpha = alpha), tailRadius, Offset(tailX, tailY))
                        }
                        drawCircle(
                            Color.White.copy(alpha = 190f / 255f),
                            dp(0.9f),
                            Offset(cx - direction * dp(11.5f), cy - dp(2.2f)),
                        )
                        drawCircle(glow, dp(5.6f), Offset(cx, cy))
                        drawCircle(Color.White, dp(2.35f), Offset(cx, cy))
                        drawCircle(
                            glow.copy(alpha = 0x78 / 255f),
                            dp(1.1f),
                            Offset(cx + direction * dp(1.4f), cy - dp(1.4f)),
                        )
                    }
                    NavAnimStyle.Note -> {
                        // 闪猫原版 DockNavView.drawNote：倾斜的椭圆音符头、长音杆与弧形旗帜。
                        val dp = { value: Float -> value.dp.toPx() }
                        
                            // 原版音符头单独绕 (-2.2dp, 3.6dp) 旋转 -22°。
                            rotate(-22f, pivot = Offset(cx - dp(2.2f), cy + dp(3.6f))) {
                                drawOval(
                                    glow,
                                    topLeft = Offset(cx - dp(6.2f), cy + dp(1.6f)),
                                    size = Size(dp(5.8f), dp(4.8f)),
                                )
                            }
                            
                            val noteStroke = Stroke(width = dp(2.0f), cap = StrokeCap.Round)
                            drawLine(
                                glow,
                                Offset(cx - dp(1.1f), cy + dp(3.6f)),
                                Offset(cx - dp(1.1f), cy - dp(7.4f)),
                                strokeWidth = noteStroke.width,
                                cap = StrokeCap.Round,
                            )
                            val flag = Path().apply {
                                moveTo(cx - dp(1.1f), cy - dp(7.4f))
                                cubicTo(
                                    cx + dp(3.4f), cy - dp(7.8f),
                                    cx + dp(5.4f), cy - dp(4.6f),
                                    cx + dp(3.2f), cy - dp(1.6f),
                                )
                            }
                            drawPath(flag, glow, style = noteStroke)
                        
                    }
                    NavAnimStyle.None -> Unit
                }
            }
        } else {
            val tint = if (selected && night) NightTokens.lime else if (selected) NavSelectedContent else MaterialTheme.colorScheme.onSurfaceVariant
            Icon(if (selected) tab.selectedIcon else tab.icon, null, tint = tint, modifier = Modifier.size(22.dp))
        }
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
