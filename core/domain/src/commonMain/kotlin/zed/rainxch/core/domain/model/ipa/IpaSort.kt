package zed.rainxch.core.domain.model.ipa

import kotlinx.serialization.Serializable

@Serializable
enum class IpaSort {
    Popular,
    RecentlyUpdated,
    Newest,
}