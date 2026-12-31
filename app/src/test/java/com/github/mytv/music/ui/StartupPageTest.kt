package com.github.mytv.music.ui

import android.content.Intent
import com.github.mytv.music.data.PINNED_TAB_ROUTES
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StartupPageTest {
    @Test
    fun oldStoredTabRoutesMapToTheSameTabs() {
        TopTab.entries.filter { it != TopTab.Search }.forEach { tab ->
            val page = StartupPage.byId(tab.route)
            assertEquals("旧设置存的入口路由要认出来", tab, page?.tab)
            assertEquals(tab.route, page?.id)
        }
        // 历史版本把搜索页存为启动页时，兼容映射到新云听入口。
        assertEquals(StartupPage.Yunting, StartupPage.byId("search"))
    }

    @Test
    fun overlayDestinationsHaveNoUnderlyingTab() {
        assertEquals(StartupPage.Player, StartupPage.byId("player"))
        assertEquals(StartupPage.PosterWall, StartupPage.byId("poster_wall"))
        assertTrue(StartupPage.Player.isOverlay)
        assertTrue(StartupPage.PosterWall.isOverlay)
        assertNull(StartupPage.Player.tab)
        assertFalse(StartupPage.Library.isOverlay)
        assertNull(StartupPage.byId("bogus"))
        assertNull(StartupPage.byId(null))
    }

    @Test
    fun visibleTabsDropHiddenOnesButKeepLibrary() {
        val navigationTabs = TopTab.entries.filter { it != TopTab.Search }
        assertEquals(navigationTabs, visibleTopTabs(emptySet()))
        assertEquals(listOf(TopTab.Library), visibleTopTabs(setOf("charts", "playlists", "search", "yunting")))
        // 「我的」是设置入口，旧设置里隐藏了也照样显示
        assertEquals(navigationTabs, visibleTopTabs(setOf("library")))
        assertEquals(listOf(TopTab.Library), visibleTopTabs(TopTab.entries.map { it.route }.toSet()))
        assertTrue(TopTab.Library.route in PINNED_TAB_ROUTES)
    }

    @Test
    fun startupTabDefaultsToPlaylists() {
        // 没设置过启动页时默认进歌单
        assertEquals(TopTab.Playlists, startupTabFor("", emptySet()))
        assertEquals(TopTab.Charts, startupTabFor("charts", emptySet()))
        assertEquals(TopTab.Playlists, startupTabFor("playlists", emptySet()))
        // 选中的入口被隐藏：落回默认歌单，歌单也被隐藏才落第一个可见入口
        assertEquals(TopTab.Playlists, startupTabFor("", setOf("charts")))
        assertEquals(TopTab.Yunting, startupTabFor("search", emptySet()))
        assertEquals(TopTab.Library, startupTabFor("search", setOf("charts", "playlists", "search", "yunting")))
        // 启动页选的是整页/未知值时底层用默认歌单（被隐藏时落第一个可见入口）
        assertEquals(TopTab.Library, startupTabFor("poster_wall", setOf("charts", "playlists", "search", "yunting")))
    }

    @Test
    fun launcherEntryIsAnyActionWithoutExplicitLandingTarget() {
        assertTrue(isLauncherEntry(Intent.ACTION_MAIN, hasWidgetTarget = false))
        // 有的电视桌面拉起应用时不给 action 或给自定义 action
        assertTrue(isLauncherEntry(null, hasWidgetTarget = false))
        assertTrue(isLauncherEntry("com.oem.tv.LAUNCH_APP", hasWidgetTarget = false))
        // 小组件、打开文件、分享文件各有落点，不算桌面启动
        assertFalse(isLauncherEntry(Intent.ACTION_MAIN, hasWidgetTarget = true))
        assertFalse(isLauncherEntry(Intent.ACTION_VIEW, hasWidgetTarget = false))
        assertFalse(isLauncherEntry(Intent.ACTION_SEND, hasWidgetTarget = false))
        assertFalse(isLauncherEntry(Intent.ACTION_SEND_MULTIPLE, hasWidgetTarget = false))
    }
}
