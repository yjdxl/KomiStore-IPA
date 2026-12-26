package zed.rainxch.ipa.presentation

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import zed.rainxch.core.domain.model.account.github.GithubRepoSummary
import zed.rainxch.core.domain.model.ipa.IpaCandidate
import zed.rainxch.core.domain.model.ipa.IpaSort
import zed.rainxch.core.domain.model.ipa.IpaSource

@Immutable
data class IpaRepoItemUi(
    val repo: GithubRepoSummary,
    val sources: ImmutableList<IpaSource>,
)

@Immutable
data class IpaCandidatesUiState(
    val repo: GithubRepoSummary,
    val candidates: ImmutableList<IpaCandidate> = persistentListOf(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)

@Immutable
data class IpaState(
    val isCheckingSession: Boolean = true,
    val isSignedIn: Boolean = false,
    val query: String = "",
    val activeQuery: String = "",
    val sort: IpaSort = IpaSort.Popular,
    val items: ImmutableList<IpaRepoItemUi> = persistentListOf(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val errorMessage: String? = null,
    val candidatesSheet: IpaCandidatesUiState? = null,
)