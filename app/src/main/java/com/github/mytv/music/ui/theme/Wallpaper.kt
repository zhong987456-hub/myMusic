package com.github.mytv.music.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 背景壁纸：程序化绘制的场景渐变（不使用任何外部图片素材）。
 * 每款日间偏浅、夜间偏深，随界面风格自动适配；静态绘制，不逐帧重绘。
 * 开关与样式在外观设置里选，见 [WallpaperStyle]。
 */
private data class WallpaperPalette(
    val skyTop: Color,
    val skyBottom: Color,
    val far: Color,
    val near: Color,
    val accent: Color,
)

private fun palette(style: WallpaperStyle, night: Boolean): WallpaperPalette = when (style) {
    WallpaperStyle.PineForest -> if (night) WallpaperPalette(
        Color(0xFF0A1410), Color(0xFF12241A), Color(0xFF1B3626), Color(0xFF0E2016), Color(0xFFD8FF4F),
    ) else WallpaperPalette(
        Color(0xFFF3EAD2), Color(0xFFDCE8CF), Color(0xFF9DBE94), Color(0xFF5E8560), Color(0xFFF2C14E),
    )
    WallpaperStyle.StarBridge -> if (night) WallpaperPalette(
        Color(0xFF070B1C), Color(0xFF14224A), Color(0xFF1E3260), Color(0xFF0D1836), Color(0xFFE8D9AE),
    ) else WallpaperPalette(
        Color(0xFFDCE9F7), Color(0xFFF2E4D2), Color(0xFF9DB4D8), Color(0xFF5E7CA8), Color(0xFFF2C14E),
    )
    WallpaperStyle.ClearSpring -> if (night) WallpaperPalette(
        Color(0xFF08161C), Color(0xFF0E2A33), Color(0xFF17505E), Color(0xFF0A2E38), Color(0xFF7FE3D2),
    ) else WallpaperPalette(
        Color(0xFFE4F2EC), Color(0xFFCBE8E2), Color(0xFF8FC9BC), Color(0xFF4E968A), Color(0xFFF6D9A8),
    )
    WallpaperStyle.LotusPond -> if (night) WallpaperPalette(
        Color(0xFF0C1210), Color(0xFF16241E), Color(0xFF1F3A2C), Color(0xFF10241A), Color(0xFFF0A8BC),
    ) else WallpaperPalette(
        Color(0xFFF7EBDD), Color(0xFFDDEBD8), Color(0xFFA8C8A2), Color(0xFF6B9A72), Color(0xFFE88CA8),
    )
    WallpaperStyle.LakeLight -> if (night) WallpaperPalette(
        Color(0xFF0A1018), Color(0xFF16263A), Color(0xFF22405E), Color(0xFF0F2438), Color(0xFFF2C14E),
    ) else WallpaperPalette(
        Color(0xFFF6E8CE), Color(0xFFD8E6EE), Color(0xFFA4C2D4), Color(0xFF6488A4), Color(0xFFF2C14E),
    )
    WallpaperStyle.BambooShadow -> if (night) WallpaperPalette(
        Color(0xFF0A120C), Color(0xFF14241A), Color(0xFF1E3A28), Color(0xFF0E2416), Color(0xFFBFE89A),
    ) else WallpaperPalette(
        Color(0xFFF4EEDC), Color(0xFFE0EAD2), Color(0xFFACC49A), Color(0xFF6E9464), Color(0xFFF2C14E),
    )
}

/** 当前壁纸是否开启（脚手架据此决定容器是否透明）。 */
@Composable
fun wallpaperActive(): Boolean = LocalAppearance.current.wallpaperEnabled

/** 全屏壁纸层：开关关时什么都不画。 */
@Composable
fun WallpaperBackground(modifier: Modifier = Modifier) {
    val appearance = LocalAppearance.current
    if (!appearance.wallpaperEnabled) return
    Canvas(modifier) {
        drawWallpaper(appearance.wallpaper, appearance.nightStyle)
    }
}

/** 设置页里的小预览（不看开关，强制画所选款式）。 */
@Composable
fun WallpaperPreview(style: WallpaperStyle, night: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier) { drawWallpaper(style, night) }
}

private fun DrawScope.drawWallpaper(style: WallpaperStyle, night: Boolean) {
    val p = palette(style, night)
    val w = size.width
    val h = size.height
    // 天空渐变
    drawRect(Brush.verticalGradient(listOf(p.skyTop, p.skyBottom)))
    // 日/月
    val orbCenter = Offset(w * 0.78f, h * 0.16f)
    val orbR = size.minDimension * 0.07f
    drawCircle(p.accent.copy(alpha = 0.22f), orbR * 2.1f, orbCenter)
    drawCircle(p.accent.copy(alpha = if (night) 0.92f else 0.85f), orbR, orbCenter)
    if (night && style == WallpaperStyle.StarBridge) {
        // 星点（确定性伪随机，静态不闪烁）
        for (i in 0 until 70) {
            val x = ((i * 137.5f) % 100f) / 100f * w
            val y = ((i * 89.3f) % 55f) / 100f * h
            val r = 1f + (i % 3) * 0.7f
            drawCircle(Color.White.copy(alpha = 0.35f + (i % 4) * 0.14f), r, Offset(x, y))
        }
    }
    // 远山 / 远岸
    drawPath(hillPath(w, h, baseY = 0.62f, amp = 0.10f, phase = 0.4f), p.far.copy(alpha = 0.75f))
    // 近山 / 近岸
    drawPath(hillPath(w, h, baseY = 0.80f, amp = 0.09f, phase = 2.2f), p.near.copy(alpha = 0.92f))
    when (style) {
        WallpaperStyle.PineForest, WallpaperStyle.BambooShadow -> {
            // 松/竹竖线剪影
            val count = if (style == WallpaperStyle.BambooShadow) 9 else 6
            for (i in 0 until count) {
                val x = w * (0.06f + i * 0.11f)
                val top = h * (0.30f + (i % 3) * 0.07f)
                drawLine(
                    p.near.copy(alpha = 0.55f),
                    Offset(x, h), Offset(x + w * 0.012f, top),
                    strokeWidth = size.minDimension * 0.012f, cap = StrokeCap.Round,
                )
                if (style == WallpaperStyle.BambooShadow) {
                    for (j in 1..3) {
                        val y = top + (h - top) * j / 4f
                        drawLine(
                            p.near.copy(alpha = 0.5f),
                            Offset(x - w * 0.035f, y), Offset(x + w * 0.045f, y - h * 0.02f),
                            strokeWidth = size.minDimension * 0.006f, cap = StrokeCap.Round,
                        )
                    }
                } else {
                    drawCircle(p.near.copy(alpha = 0.5f), size.minDimension * 0.055f, Offset(x + w * 0.012f, top))
                }
            }
        }
        WallpaperStyle.StarBridge -> {
            // 桥弧 + 倒影
            val bridgeY = h * 0.78f
            drawArc(
                color = p.accent.copy(alpha = 0.8f), startAngle = 180f, sweepAngle = 180f, useCenter = false,
                topLeft = Offset(w * 0.18f, bridgeY - h * 0.10f), size = Size(w * 0.64f, h * 0.20f),
                style = Stroke(width = size.minDimension * 0.014f, cap = StrokeCap.Round),
            )
            drawLine(p.accent.copy(alpha = 0.35f), Offset(w * 0.30f, bridgeY + h * 0.05f), Offset(w * 0.70f, bridgeY + h * 0.05f), size.minDimension * 0.008f, StrokeCap.Round)
        }
        WallpaperStyle.ClearSpring, WallpaperStyle.LakeLight -> {
            // 水面波纹
            for (row in 0 until 5) {
                val y = h * (0.84f + row * 0.032f)
                val segW = w * (0.16f + (row % 3) * 0.05f)
                val x0 = w * (0.08f + (row * 0.17f) % 0.55f)
                drawLine(p.accent.copy(alpha = 0.4f - row * 0.05f), Offset(x0, y), Offset(x0 + segW, y), size.minDimension * 0.007f, StrokeCap.Round)
            }
        }
        WallpaperStyle.LotusPond -> {
            // 荷叶 + 花苞
            val pads = listOf(0.18f to 0.86f, 0.42f to 0.92f, 0.68f to 0.85f, 0.86f to 0.93f, 0.30f to 0.96f)
            pads.forEachIndexed { i, (fx, fy) ->
                val r = size.minDimension * (0.05f + (i % 3) * 0.016f)
                drawArc(
                    color = p.far.copy(alpha = 0.95f), startAngle = 25f, sweepAngle = 310f, useCenter = true,
                    topLeft = Offset(w * fx - r, h * fy - r * 0.55f), size = Size(r * 2, r * 1.1f),
                )
            }
            drawCircle(p.accent.copy(alpha = 0.95f), size.minDimension * 0.026f, Offset(w * 0.60f, h * 0.80f))
            drawLine(p.near, Offset(w * 0.60f, h * 0.98f), Offset(w * 0.60f, h * 0.83f), size.minDimension * 0.008f, StrokeCap.Round)
        }
    }
    // 底部压暗/压亮一层，保证浮层与列表文字可读
    drawRect(
        Brush.verticalGradient(
            0f to Color.Transparent,
            0.55f to Color.Transparent,
            1f to (if (night) Color.Black.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.28f)),
        ),
    )
}

private fun DrawScope.hillPath(w: Float, h: Float, baseY: Float, amp: Float, phase: Float): Path {
    val path = Path()
    path.moveTo(0f, h)
    val steps = 24
    for (i in 0..steps) {
        val fx = i.toFloat() / steps
        val y = h * (baseY + amp * sin(fx * PI.toFloat() * 2f + phase) * 0.5f + amp * cos(fx * PI.toFloat() * 3f + phase) * 0.3f)
        if (i == 0) path.lineTo(0f, y) else path.lineTo(w * fx, y)
    }
    path.lineTo(w, h)
    path.close()
    return path
}
