package com.github.mytv.music.data.announcement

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
    val imageSizeDp: Int,
    val forceExit: Boolean,
) {
    companion object {
        private const val CONFIG_URL =
            "https://raw.githubusercontent.com/zhong987456-hub/myMusic/main/announcement.json"

        fun parse(json: String): AnnouncementConfig {
            val obj = JSONObject(json)
            return AnnouncementConfig(
                enabled = obj.optBoolean("公告开关", false),
                content = obj.optString("公告内容", "").trim(),
                countdownSeconds = obj.optInt("倒计时秒数", 10).coerceIn(1, 3600),
                imageMode = obj.optBoolean("单纯图片模式", false),
                imageUrl = obj.optString("图片地址", "").trim(),
                imageSizeDp = obj.optInt("图片大小dp", 320).coerceIn(120, 800),
                forceExit = obj.optBoolean("强制退出模式", false),
            )
        }

        fun fetch(): AnnouncementConfig? {
            val connection = (URL(CONFIG_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5_000
                readTimeout = 5_000
                useCaches = false
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("User-Agent", "Guixian-Announcement")
            }
            return try {
                if (connection.responseCode !in 200..299) return null
                connection.inputStream.bufferedReader(Charsets.UTF_8).use { parse(it.readText()) }
                    .takeIf { it.enabled && (it.imageMode.not() || it.imageUrl.isNotBlank()) }
            } catch (_: Exception) {
                null
            } finally {
                connection.disconnect()
            }
        }
    }
}
