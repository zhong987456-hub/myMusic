package com.github.mytv.music.ui.theme

import com.github.mytv.music.R

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Canvas

/** 当前壁纸是否开启（脚手架据此决定容器是否透明）。 */
@Composable
fun wallpaperActive(): Boolean = LocalAppearance.current.wallpaperEnabled

/** 全屏壁纸层：开关关时什么都不画。 */
@Composable
fun WallpaperBackground(modifier: Modifier = Modifier) {
    val appearance = LocalAppearance.current
    if (!appearance.wallpaperEnabled) return
    WallpaperImage(appearance.wallpaper, appearance.nightStyle, modifier)
}

/** 设置页里的小预览（不看开关，强制画所选款式）。 */
@Composable
fun WallpaperPreview(style: WallpaperStyle, night: Boolean, modifier: Modifier = Modifier) {
    WallpaperImage(style, night, modifier)
}

/** 使用 drawable-nodpi 中的原始高清壁纸；夜间保留轻微压暗，底部渐变维持文字可读性。 */
@Composable
private fun WallpaperImage(style: WallpaperStyle, night: Boolean, modifier: Modifier) {
    val image = when (style) {
        WallpaperStyle.Scene1 -> R.drawable.bg_scene_1
        WallpaperStyle.Scene2 -> R.drawable.bg_scene_2
        WallpaperStyle.Scene3 -> R.drawable.bg_scene_3
        WallpaperStyle.Scene4 -> R.drawable.bg_scene_4
        WallpaperStyle.Scene5 -> R.drawable.bg_scene_5
        WallpaperStyle.Scene6 -> R.drawable.bg_scene_6
        WallpaperStyle.Scene7 -> R.drawable.bg_scene_7
        WallpaperStyle.Scene8 -> R.drawable.bg_scene_8
        WallpaperStyle.Scene9 -> R.drawable.bg_scene_9
        WallpaperStyle.Scene10 -> R.drawable.bg_scene_10
        WallpaperStyle.Scene11 -> R.drawable.bg_scene_11
    }
    Image(
        painter = painterResource(image),
        contentDescription = style.label,
        modifier = modifier,
        contentScale = ContentScale.Crop,
    )
    Canvas(modifier) {
        drawRect(
            Brush.verticalGradient(
                0f to (if (night) Color.Black.copy(alpha = 0.18f) else Color.Transparent),
                0.55f to Color.Transparent,
                1f to (if (night) Color.Black.copy(alpha = 0.42f) else Color.Black.copy(alpha = 0.12f)),
            ),
        )
    }
}
