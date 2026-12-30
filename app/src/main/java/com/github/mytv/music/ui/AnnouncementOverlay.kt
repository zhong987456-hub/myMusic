package com.github.mytv.music.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.github.mytv.music.data.announcement.AnnouncementConfig
import kotlinx.coroutines.delay

/**
 * 独立品牌公告浮层。文字公告采用紧凑卡片排版，图片公告保持原图比例；
 * 两种模式共用倒计时，强制模式屏蔽应用内关闭和返回操作。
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

    val dialogHeight = if (config.imageMode) {
        (config.imageHeightDp + 126).coerceAtLeast(250).dp
    } else {
        350.dp
    }
    val accent = Color(0xFF087F70)
    val ink = Color(0xFF18332F)
    val muted = Color(0xFF71827D)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xD9001715), Color(0xE8000B0A), Color(0xD9001715))
                )
            )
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
                .widthIn(max = 380.dp)
                .fillMaxWidth(0.90f)
                .heightIn(min = 270.dp, max = if (config.imageMode) dialogHeight else 520.dp)
                .border(1.dp, Color(0xFFE0EAE5), RoundedCornerShape(28.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {},
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFFF8FBF9),
            shadowElevation = 28.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF0C8B79), Color(0xFF65B59B))
                                    )
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("弦", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        Column(modifier = Modifier.padding(start = 10.dp)) {
                            Text(
                                "归弦 · 官方公告",
                                color = ink,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "GUＩXIAN  ·  NOTICE",
                                color = muted,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                    if (!config.forceExit) {
                        IconButton(
                            onClick = { visible = false },
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEAF1ED)),
                        ) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = "关闭公告",
                                tint = Color(0xFF536A63),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        Spacer(Modifier.size(34.dp))
                    }
                }

                Spacer(Modifier.height(15.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF0A806F), Color(0xFF9ACDB8), Color(0xFFE7F0EB))
                            )
                        )
                )
                Spacer(Modifier.height(18.dp))

                if (config.imageMode) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = config.imageHeightDp.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        AsyncImage(
                            model = config.imageUrl,
                            contentDescription = "公告图片",
                            modifier = Modifier
                                .size(
                                    width = minOf(config.imageWidthDp.dp, maxWidth),
                                    height = minOf(config.imageHeightDp.dp, maxHeight),
                                )
                                .clip(RoundedCornerShape(16.dp)),
                            contentScale = ContentScale.Fit,
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "重要通知",
                            color = accent,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFFE5F1EB))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(
                                "NOTICE",
                                color = accent,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(min = 90.dp, max = 300.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFFEEF4F0))
                            .padding(horizontal = 16.dp, vertical = 15.dp),
                    ) {
                        Text(
                            text = config.content.ifBlank { "暂无公告内容" },
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color(0xFF30443E),
                            textAlign = TextAlign.Start,
                        )
                    }
                }

                Spacer(Modifier.height(17.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFE8F1EC))
                        .padding(horizontal = 15.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                    Text(
                        text = if (config.forceExit) {
                            "应用将在 $remaining 秒后自动退出"
                        } else {
                            "$remaining 秒后自动关闭",
                        },
                        modifier = Modifier.padding(start = 8.dp),
                        color = Color(0xFF42645A),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                    )
                }
                if (config.forceExit) {
                    Text(
                        "请阅读公告内容",
                        modifier = Modifier.padding(top = 8.dp),
                        color = muted,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
}
