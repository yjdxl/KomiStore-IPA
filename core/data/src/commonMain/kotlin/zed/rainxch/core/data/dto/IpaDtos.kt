package zed.rainxch.core.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class IpaTreeResponse(
    @SerialName("sha") val sha: String? = null,
    @SerialName("tree") val tree: List<IpaTreeEntry> = emptyList(),
    @SerialName("truncated") val truncated: Boolean = false,
)

@Serializable
data class IpaTreeEntry(
    @SerialName("path") val path: String,
    @SerialName("type") val type: String = "",
    @SerialName("size") val size: Long? = null,
)