package com.github.mytv.music.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** 电视 / 平板按钮统一走焦点适配版本；手机专用界面保留原文件与原组件导入。 */
class FocusButtonImportsTest {
    private val wrapped = listOf(
        "AssistChip", "Button", "DropdownMenuItem", "FilledIconButton", "FilledTonalButton", "FilledTonalIconButton",
        "FilterChip", "IconButton", "IconToggleButton", "OutlinedButton", "TextButton", "ToggleButton",
    )
    // 这三个文件是手机专用界面；本次严格保留其原有布局和控件导入，不纳入电视焦点包装检查。
    private val protectedPhoneFiles = setOf("PhoneBottomBar.kt", "PhonePlayer.kt", "LyricPickLayer.kt")

    @Test
    fun `screens use the focus aware buttons`() {
        val root = File("src/main/java/com/github/mytv/music/ui")
        val files = root.walkTopDown().filter {
            it.extension == "kt" && it.name != "FocusButtons.kt" && it.name !in protectedPhoneFiles
        }.toList()
        assertTrue("没找到界面代码：${root.absolutePath}", files.size > 50)
        val direct = Regex("""androidx\\.compose\\.material3\\.(${wrapped.joinToString("|")})\\b""")
        val star = Regex("""import androidx\\.compose\\.material3\\.\\*""")
        assertEquals(
            emptyList<String>(),
            files.flatMap { file ->
                file.readLines().filter { direct.containsMatchIn(it) || star.containsMatchIn(it) }.map { "${file.name}: ${it.trim()}" }
            },
        )
    }
}
