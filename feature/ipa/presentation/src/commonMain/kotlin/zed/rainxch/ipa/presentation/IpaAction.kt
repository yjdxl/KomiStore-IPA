package zed.rainxch.ipa.presentation

import zed.rainxch.core.domain.model.account.github.GithubRepoSummary
import zed.rainxch.core.domain.model.ipa.IpaCandidate
import zed.rainxch.core.domain.model.ipa.IpaSort

sealed interface IpaAction {
    data class OnQueryChange(
        val query: String,
    ) : IpaAction

    data object OnSearchSubmit : IpaAction

    data object OnClearQuery : IpaAction

    data class OnSortSelected(
        val sort: IpaSort,
    ) : IpaAction

    data object OnRefresh : IpaAction

    data object OnRetry : IpaAction

    data object OnLoadMore : IpaAction

    data class OnRepoClick(
        val repoId: Long,
    ) : IpaAction

    data class OnOpenCandidates(
        val repo: GithubRepoSummary,
    ) : IpaAction

    data object OnDismissCandidates : IpaAction

    data object OnRetryCandidates : IpaAction

    data class OnOpenCandidate(
        val candidate: IpaCandidate,
    ) : IpaAction

    data object OnSignInClick : IpaAction
}