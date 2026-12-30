package com.github.mytv.music.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.github.mytv.music.data.announcement.AnnouncementConfig
import kotlinx.coroutines.delay

/**
 * 独立公告浮层。图片与文字模式共用倒计时；强制模式屏蔽应用内关闭、返回操作，
 * 倒计时结束后退出应用。系统 Home / 强制停止仍由 Android 系统控制。
 */
@Composable
fun AnnouncementOverlay(
    config: AnnouncementConfig?,
    onExitApp: () -> Unit,
) {
    if (config == null || !config.enabled) return

    var visible by remember(config) { mutableStateOf(true) }
    var remaining by remember(config) { mutableIntStateOf(config.countdownSeconds) }
    if (!visible) return

    BackHandler(enabled = true) {
        if (!config.forceExit) visible = false
    }

    LaunchedEffect(config) {
        repeat(config.countdownSeconds) { elapsed ->
            delay(1_000L)
            remaining = (config.countdownSeconds - elapsed - 1).coerceAtLeast(0)
        }
        if (config.forceExit) onExitApp() else visible = false
    }

    val imageDialogHeight = (config.imageHeightDp + 112).coerceAtLeast(232)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                if (!config.forceExit) visible = false
            },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 340.dp)
                .fillMaxWidth(0.92f)
                .height(if (config.imageMode) imageDialogHeight.dp else 460.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {},
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 20.dp,
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                ) {
                    if (!config.forceExit) {
                        IconButton(onClick = { visible = false }) {
                            Icon(Icons.Filled.Close, contentDescription = "关闭公告")
                        }
                    }
                }

                if (config.imageMode) {
                    BoxWithConstraints(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        AsyncImage(
                            model = config.imageUrl,
                            contentDescription = "公告图片",
                            modifier = Modifier
                                .size(
                                    width = minOf(config.imageWidthDp.dp, maxWidth),
                                    height = config.imageHeightDp.dp,
                                )
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Fit,
                        )
                    }
                } else {
                    Text(
                        text = "公告",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.TopStart,
                    ) {
                        Text(
                            text = config.content,
                            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = "${remaining} 秒后自动关闭",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
