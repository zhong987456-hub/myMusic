package com.github.mytv.music.data.announcement

import android.content.Context
import com.github.mytv.music.data.GithubMirror
import com.github.mytv.music.data.GithubMirrors
import com.github.mytv.music.data.SettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * 公告由仓库根目录 announcement.json 控制，与版本更新配置完全分离。
 */
data class AnnouncementConfig(
    val enabled: Boolean,
    val content: String,
    val countdownSeconds: Int,
    val imageMode: Boolean,
    val imageUrl: String,
    val imageWidthDp: Int,
    val imageHeightDp: Int,
    val forceExit: Boolean,
    val startupAdEnabled: Boolean,
    val startupAdUrl: String,
    val startupAdCountdownSeconds: Int,
) {
    companion object {
        private fun configUrl(): String {
            // 分段异或混淆，避免在 DEX 字符串表中直接暴露公告配置地址。
            val data = intArrayOf(33,46,31,12,254,164,128,239,163,131,132,42,114,79,67,32,44,8,14,255,248,220,220,191,143,134,102,122,81,24,36,55,4,85,241,244,194,208,168,217,201,53,39,17,3,107,63,29,27,165,246,213,240,187,172,153,98,61,78,85,44,56,72,25,231,244,196,201,163,189,138,109,116,76,71,106,63,21,24,230)
            return buildString(data.size) {
                data.forEachIndexed { index, value ->
                    append((value xor ((73 + index * 17) and 0xff)).toChar())
                }
            }
        }

        fun parse(json: String): AnnouncementConfig {
            val obj = JSONObject(json)
            // 兼容旧版“图片大小dp”：旧值同时作为宽度和高度的默认值。
            val legacySize = obj.optInt("图片大小dp", 320).coerceIn(120, 800)
            return AnnouncementConfig(
                enabled = obj.optBoolean("公告开关", false),
                content = obj.optString("公告内容", "").trim(),
                countdownSeconds = obj.optInt("倒计时秒数", 10).coerceIn(1, 3600),
                imageMode = obj.optBoolean("单纯图片模式", false),
                imageUrl = obj.optString("图片地址", "").trim(),
                imageWidthDp = obj.optInt("图片宽度dp", legacySize).coerceIn(100, 1000),
                imageHeightDp = obj.optInt("图片高度dp", legacySize).coerceIn(100, 1200),
                forceExit = obj.optBoolean("强制退出模式", false),
                startupAdEnabled = obj.optBoolean("开屏广告开关", false),
                startupAdUrl = obj.optString("开屏广告图片地址", "").trim(),
                startupAdCountdownSeconds = obj.optInt("开屏广告倒计时秒数", 5).coerceIn(1, 120),
            )
        }

        suspend fun fetch(context: Context): AnnouncementConfig? = withContext(Dispatchers.IO) {
            GithubMirrors.refreshListIfStale(context)
            val selected = runCatching { SettingsStore(context).state.first().githubMirror }
                .getOrNull() ?: GithubMirror.Auto
            val target = configUrl()
            // 仅 GitHub Raw 地址走 mirrors.json；其他域名一律保持原始请求地址。
            val rawTarget = GithubMirrors.canonicalRawUrl(target)
            val attempts = if (rawTarget != null) {
                GithubMirrors.candidates(context, rawTarget, selected)
                    .mapNotNull { route -> route.urlFor(rawTarget) }
            } else {
                listOf(target)
            }
            for (url in attempts) {
                val connection = runCatching {
                    (URL(url).openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 5_000
                        readTimeout = 5_000
                        useCaches = false
                        setRequestProperty("Cache-Control", "no-cache")
                        setRequestProperty("User-Agent", "Guixian-Announcement")
                    }
                }.getOrNull() ?: continue
                try {
                    if (connection.responseCode !in 200..299) continue
                    val json = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val parsed = runCatching { parse(json) }.getOrNull()
                    if (parsed != null) return@withContext parsed
                } catch (_: Exception) {
                    // 当前镜像失败或内容无效，继续尝试下一条线路。
                } finally {
                    connection.disconnect()
                }
            }
            null
        }
    }
}
