package com.github.mytv.music.ui.adaptive

import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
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
import com.github.mytv.music.ui.theme.NavSelectedContainer
import com.github.mytv.music.ui.theme.NavSelectedContent
import com.github.mytv.music.ui.theme.frosted
import kotlin.math.abs
import kotlin.math.roundToInt

private val NavBarHeight = 64.dp
private val MiniHeight = 64.dp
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
private fun navItemColors(): NavigationItemColors = ShortNavigationBarItemDefaults.colors(
    selectedIconColor = NavSelectedContent,
    // 标签在药丸下方、压在容器色上，用 onSurface（加粗区分），米白会看不见；图标在深棕药丸上用米白
    selectedTextColorTopIconPosition = MaterialTheme.colorScheme.onSurface,
    selectedTextColorStartIconPosition = NavSelectedContent,
    selectedIndicatorColor = NavSelectedContainer,
    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
)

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
                icon = { Icon(if (on) tab.selectedIcon else tab.icon, null) },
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
            .background(NavSelectedContainer),
    ) {
        Row(
            Modifier.fillMaxSize().padding(start = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Filled.MyLocation, null, tint = NavSelectedContent)
            Text(
                "打开来源歌单",
                color = NavSelectedContent,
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
            .padding(start = 8.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Cover(song.cover, song.title, 48.dp, Modifier.sharedNowPlayingCover(RoundedCornerShape(12.dp)), corner = 12.dp)
        // 整行的读屏文案已包含歌名和歌手，这里的文字不再单独读
        Column(Modifier.weight(1f).clearAndSetSemantics {}) {
            Text(
                song.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${song.displayArtist} · $source",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        PlayPauseButton(state.playing, { actions.transport("play") }, size = PlayButtonSize.Mini, containerColor = BrandAmber, contentColor = BrandAmberContent)
        IconButton(onClick = { actions.transport("next") }, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Filled.SkipNext, "下一首", tint = MaterialTheme.colorScheme.onSurface)
        }
    }
    }
}

/** 整条迷你播放器底边的 2dp 进度；只在绘制阶段读进度，不触发其他内容重组。 */
@Composable
private fun Modifier.miniPlayerProgress(position: State<Long>, duration: Long, live: Boolean = false): Modifier {
    val progressColor = BrandAmber
    val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    return drawBehind {
        val fraction = if (!live && duration > 0) (position.value.toFloat() / duration).coerceIn(0f, 1f) else 0f
        val lineHeight = 2.dp.toPx()
        val topLeft = Offset(0f, size.height - lineHeight)
        drawRect(trackColor, topLeft = topLeft, size = Size(size.width, lineHeight))
        drawRect(progressColor, topLeft = topLeft, size = Size(size.width * fraction, lineHeight))
    }
}
