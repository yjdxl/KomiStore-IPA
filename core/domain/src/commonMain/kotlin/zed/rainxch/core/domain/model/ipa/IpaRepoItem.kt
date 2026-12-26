package zed.rainxch.core.domain.model.ipa

import kotlinx.serialization.Serializable
import zed.rainxch.core.domain.model.account.github.GithubRepoSummary

@Serializable
data class IpaRepoItem(
    val repo: GithubRepoSummary,
    val sources: List<IpaSource> = emptyList(),
)