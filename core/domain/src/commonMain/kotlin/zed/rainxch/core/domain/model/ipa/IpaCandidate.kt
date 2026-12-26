package zed.rainxch.core.domain.model.ipa

import kotlinx.serialization.Serializable

@Serializable
data class IpaCandidate(
    val source: IpaSource,
    val fileName: String,
    val downloadUrl: String,
    val version: String? = null,
    val sizeBytes: Long? = null,
    val publishedAt: String? = null,
)