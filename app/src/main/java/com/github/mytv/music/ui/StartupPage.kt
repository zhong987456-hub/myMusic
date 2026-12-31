package com.github.mytv.music.ui

import android.content.Intent

/** 冷启动落点：四个顶层入口，或者启动后直接盖在上面的播放页 / 海报墙。id 存在设置 `startup_tab` 里。 */
enum class StartupPage(val id: String, val label: String, val tab: TopTab? = null) {
    Charts(TopTab.Charts.route, TopTab.Charts.label, TopTab.Charts),
    Playlists(TopTab.Playlists.route, TopTab.Playlists.label, TopTab.Playlists),
    Yunting(TopTab.Yunting.route, TopTab.Yunting.label, TopTab.Yunting),
    Library(TopTab.Library.route, TopTab.Library.label, TopTab.Library),
    Player("player", "播放页"),
    PosterWall("poster_wall", "海报墙"),
    ;

    /** 启动后要盖在首页上的整页（播放页 / 海报墙）。 */
    val isOverlay: Boolean get() = this == Player || this == PosterWall

    companion object {
        fun byId(id: String?): StartupPage? = entries.firstOrNull { it.id == id?.trim() }
            ?: if (id?.trim() == "search") Yunting else null
    }
}

/** 导航栏里实际显示的入口：搜索保留为内部功能路由，不显示在导航；「我的」永远显示。 */
fun visibleTopTabs(hiddenTabs: Set<String>): List<TopTab> =
    TopTab.entries.filter { it != TopTab.Search && (it == TopTab.Library || it.route !in hiddenTabs) }

/** 冷启动的底层入口：没设置过（或选的是播放页/海报墙覆盖层）默认落到「歌单」；选中的入口被隐藏时也落歌单，歌单被隐藏才落第一个可见入口。已设置过的用户保持其选择。 */
fun startupTabFor(startup: String?, hiddenTabs: Set<String>): TopTab {
    val visible = visibleTopTabs(hiddenTabs)
    // 旧版本把搜索页保存为启动入口；搜索入口移除后将旧值迁移到云听。
    val requestedRoute = if (startup == TopTab.Search.route) TopTab.Yunting.route else startup
    return visible.firstOrNull { it.route == requestedRoute }
        ?: visible.firstOrNull { it == TopTab.Playlists }
        ?: visible.first()
}

/**
 * 这次入口是不是「从桌面打开应用」。有的电视桌面拉起应用时用的 Intent 不是 ACTION_MAIN（甚至没有 action），
 * 所以反过来认：只有带明确落点的入口——小组件目标、查看 / 分享文件——不算，其余都按启动处理。
 */
fun isLauncherEntry(action: String?, hasWidgetTarget: Boolean): Boolean =
    !hasWidgetTarget && action !in setOf(Intent.ACTION_VIEW, Intent.ACTION_SEND, Intent.ACTION_SEND_MULTIPLE)
