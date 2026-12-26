package zed.rainxch.core.domain.utils

import zed.rainxch.core.domain.model.ipa.IpaSort
import kotlin.test.Test
import kotlin.test.assertEquals

class IpaSearchParamsTest {
    @Test
    fun blank_keyword_searches_default_ipa_term() {
        val params = buildIpaSearchParams("   ", IpaSort.Popular)

        assertEquals("ipa archived:false fork:true", params.query)
        assertEquals("stars", params.sort)
        assertEquals("desc", params.order)
    }

    @Test
    fun keyword_is_quoted_and_sanitized() {
        val params = buildIpaSearchParams("  Troll\"Store  ", IpaSort.RecentlyUpdated)

        assertEquals("\"Troll Store\" archived:false fork:true", params.query)
        assertEquals("updated", params.sort)
    }

    @Test
    fun sorts_map_to_github_parameters() {
        assertEquals("stars", IpaSort.Popular.githubSortParam())
        assertEquals("updated", IpaSort.RecentlyUpdated.githubSortParam())
        assertEquals("releases", IpaSort.Newest.githubSortParam())
    }
}