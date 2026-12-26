package zed.rainxch.core.domain.model.ipa

import kotlinx.serialization.Serializable

@Serializable
enum class IpaSource {
    Release,
    SourceTree,
    Readme,
}