package zed.rainxch.core.domain.model.ipa

import kotlinx.serialization.Serializable

@Serializable
data class IpaPage(
    val items: List<IpaRepoItem> = emptyList(),
    val page: Int = 1,
    val nextPage: Int? = null,
    val totalCount: Int? = null,
) {
    val hasMore: Boolean get() = nextPage != null
}