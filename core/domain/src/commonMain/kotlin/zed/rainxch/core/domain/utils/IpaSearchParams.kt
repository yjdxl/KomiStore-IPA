package zed.rainxch.core.domain.utils

import zed.rainxch.core.domain.model.ipa.IpaSort

const val IPA_DEFAULT_SEARCH_TERM = "ipa"

data class IpaSearchParams(
    val query: String,
    val sort: String,
    val order: String,
)

fun buildIpaSearchParams(
    keyword: String,
    sort: IpaSort,
): IpaSearchParams {
    val clean = keyword.trim().replace("\"", " ").replace(Regex("\\s+"), " ").trim()
    val term = if (clean.isEmpty()) IPA_DEFAULT_SEARCH_TERM else "\"$clean\""
    return IpaSearchParams(
        query = "$term archived:false fork:true",
        sort = sort.githubSortParam(),
        order = "desc",
    )
}

fun IpaSort.githubSortParam(): String =
    when (this) {
        IpaSort.Popular -> "stars"
        IpaSort.RecentlyUpdated -> "updated"
        IpaSort.Newest -> "releases"
    }