package com.github.mytv.music.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.mytv.music.aggregate.DownloadSourceOptions
import com.github.mytv.music.aggregate.ResolvedStreamOption
import com.github.mytv.music.aggregate.TrackSource
import com.github.mytv.music.data.DOWNLOAD_DONE
import com.github.mytv.music.data.DownloadRecord
import com.github.mytv.music.ui.song
import com.github.mytv.music.ui.MusicActions
import com.github.mytv.music.ui.MusicUiState
import com.github.mytv.music.ui.components.AdaptiveSheet
import com.github.mytv.music.ui.components.ProviderIcon
import com.github.mytv.music.ui.components.TextButton

/** 跨平台下载面板：点音质行立即按该平台/档位播放，右侧下载按钮只下载该档。 */
@Composable
fun DownloadPickerSheet(state: MusicUiState, actions: MusicActions) {
    val picker = state.downloadPicker
    if (!picker.open) return
    val track = picker.track ?: return
    val downloads by actions.downloads.collectAsState()
    AdaptiveSheet(
        onDismiss = actions::closeDownloadPicker,
        title = "音源与音质",
        subtitle = listOf(track.title, track.artistLabel).filter { it.isNotBlank() }.joinToString(" · "),
    ) {
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "点按音质立即播放；点右侧下载按钮保存该音质。仅显示已取得完整音频地址的档位。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (picker.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (picker.error.isNotBlank()) {
                Text(picker.error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
            picker.groups.forEach { group ->
                DownloadProviderGroup(
                    group = group,
                    track = track,
                    playingId = picker.playingId,
                    downloadingId = picker.downloadingId,
                    downloads = downloads,
                    actions = actions,
                )
            }
            if (!picker.loading && picker.groups.isEmpty()) {
                Text("没有可检索的音源", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun DownloadProviderGroup(
    group: DownloadSourceOptions,
    track: com.github.mytv.music.aggregate.CanonicalTrack,
    playingId: String,
    downloadingId: String,
    downloads: List<DownloadRecord>,
    actions: MusicActions,
) {
    val source = group.source
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ProviderIcon(source.providerId, source.actualProviderName, size = 32.dp)
            Column(Modifier.weight(1f)) {
                Text(source.actualProviderName, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyLarge)
                Text(
                    when {
                        group.loading -> "正在检索音质…"
                        group.error.isNotBlank() -> group.error
                        group.options.isEmpty() -> "没有可下载的完整音质"
                        else -> "已找到 ${group.options.size} 档可用音质"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        group.options.forEach { option ->
            DownloadQualityRow(
                option = option,
                playing = playingId == option.id,
                downloading = downloadingId == option.id,
                downloaded = downloads.any { record ->
                    record.key == option.song.key &&
                        record.state == DOWNLOAD_DONE &&
                        record.path.isNotBlank() &&
                        runCatching {
                            val saved = record.song()
                            saved.bitrate == option.stream.bitrate &&
                                saved.ext.equals(option.stream.ext, ignoreCase = true)
                        }.getOrDefault(false)
                },
                onPlay = { actions.playResolvedQuality(track, option, source) },
                onDownload = { actions.downloadResolvedQuality(track, option, source) },
            )
        }
    }
}

@Composable
private fun DownloadQualityRow(
    option: ResolvedStreamOption,
    playing: Boolean,
    downloading: Boolean,
    downloaded: Boolean,
    onPlay: () -> Unit,
    onDownload: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(enabled = !playing, onClick = onPlay)
            .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                option.label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                when {
                    playing -> "正在切换并播放…"
                    downloading -> "正在下载…"
                    downloaded -> "已下载 · ${option.actual.displayLabel}"
                    option.stream.bitrate > 0 -> "${option.actual.displayLabel} · ${option.stream.bitrate} kbps · 点按播放"
                    else -> "${option.actual.displayLabel} · 点按播放"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(6.dp))
        TextButton(onClick = onDownload, enabled = !downloading && !playing && !downloaded) {
            if (downloaded) {
                Icon(Icons.Filled.Check, contentDescription = "已下载", modifier = Modifier.size(18.dp))
            } else {
                Icon(Icons.Filled.Download, contentDescription = "下载", modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(4.dp))
            Text(when {
                downloaded -> "已下载"
                downloading -> "下载中"
                else -> "下载"
            })
        }
    }
}
