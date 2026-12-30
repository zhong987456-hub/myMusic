package com.github.mytv.music

import com.github.mytv.music.data.ProviderInfo
import com.github.mytv.music.aggregate.AggregationSettings
import com.github.mytv.music.ui.settings.orderedEnabledSources
import org.junit.Assert.assertEquals
import org.junit.Test

class SourceOrderTest {
    private val providers = listOf(
        ProviderInfo(id = "netease", name = "网易云音乐", search = true),
        ProviderInfo(id = "qq", name = "QQ 音乐", search = true),
        ProviderInfo(id = "kugou", name = "酷狗音乐", search = true),
    )

    @Test
    fun enabledSourcesFollowSavedOrderInsteadOfRegistrationOrder() {
        val ordered = orderedEnabledSources(providers, listOf("kugou", "netease", "qq"))

        assertEquals(listOf("kugou", "netease", "qq"), ordered.map { it.id })
    }

    @Test
    fun enabledSourcesIgnoreUnavailableAndDuplicateIds() {
        val ordered = orderedEnabledSources(providers, listOf("qq", "missing", "qq", "netease"))

        assertEquals(listOf("qq", "netease"), ordered.map { it.id })
    }
    @Test
    fun newDefaultSourcesAreEnabledWithoutDroppingExistingChoices() {
        val existing = AggregationSettings(
            enabledProviders = listOf("qq", "apple", "lx", "netease"),
            providerPriority = listOf("apple", "qq", "netease", "lx"),
        )

        val migrated = existing.withAdditionalDefaultProviders()

        assertEquals(
            listOf("qq", "apple", "lx", "netease", "soda", "qianqian", "bilibili", "fivesing"),
            migrated.enabledProviders,
        )
        assertEquals(
            listOf("apple", "qq", "netease", "lx", "soda", "qianqian", "bilibili", "fivesing"),
            migrated.providerPriority,
        )
    }

    @Test
    fun freshInstallDefaultsIncludeTheFourAdditionalSources() {
        assertEquals(
            listOf("netease", "qq", "kugou", "kuwo", "migu", "lx", "soda", "qianqian", "bilibili", "fivesing"),
            AggregationSettings().enabledProviders,
        )
    }

}
