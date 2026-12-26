package zed.rainxch.ipa.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import zed.rainxch.core.domain.helpers.BrowserHelper
import zed.rainxch.core.domain.logging.KomiStoreLogger
import zed.rainxch.core.domain.model.account.github.GithubRepoSummary
import zed.rainxch.core.domain.model.error.RateLimitException
import zed.rainxch.core.domain.model.ipa.IpaCandidate
import zed.rainxch.core.domain.model.ipa.IpaRepoItem
import zed.rainxch.core.domain.model.ipa.IpaSort
import zed.rainxch.core.domain.repository.IpaRepository
import zed.rainxch.core.domain.repository.UserSessionRepository
import zed.rainxch.githubstore.core.presentation.res.Res
import zed.rainxch.githubstore.core.presentation.res.ipa_candidates_failed
import zed.rainxch.githubstore.core.presentation.res.ipa_load_failed
import zed.rainxch.githubstore.core.presentation.res.rate_limit_try_again

class IpaViewModel(
    private val ipaRepository: IpaRepository,
    private val userSessionRepository: UserSessionRepository,
    private val browserHelper: BrowserHelper,
    private val logger: KomiStoreLogger,
) : ViewModel() {
    private val _state = MutableStateFlow(IpaState())
    val state: StateFlow<IpaState> = _state.asStateFlow()

    private val _events = Channel<IpaEvent>(capacity = Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var repos: List<IpaRepoItem> = emptyList()
    private var nextPage: Int? = null
    private var hasMore = false
    private var signedIn = false
    private var loadJob: Job? = null
    private var pageJob: Job? = null
    private var candidatesJob: Job? = null

    init {
        viewModelScope.launch {
            userSessionRepository.isUserLoggedIn().collect { loggedIn ->
                handleSessionChange(loggedIn)
            }
        }
    }

    fun onAction(action: IpaAction) {
        when (action) {
            is IpaAction.OnQueryChange -> _state.update { it.copy(query = action.query) }

            IpaAction.OnSearchSubmit -> submitSearch()

            IpaAction.OnClearQuery -> clearSearch()

            is IpaAction.OnSortSelected -> selectSort(action.sort)

            IpaAction.OnRefresh -> if (signedIn) reload(isRefresh = true)

            IpaAction.OnRetry -> if (signedIn) reload(isRefresh = false)

            IpaAction.OnLoadMore -> loadMore()

            is IpaAction.OnOpenCandidates -> openCandidates(action.repo)

            IpaAction.OnDismissCandidates -> dismissCandidates()

            IpaAction.OnRetryCandidates -> {
                _state.value.candidatesSheet?.repo?.let { repo -> openCandidates(repo) }
            }

            is IpaAction.OnOpenCandidate -> openCandidate(action.candidate)

            IpaAction.OnSignInClick,
            is IpaAction.OnRepoClick,
            -> Unit
        }
    }

    private fun handleSessionChange(loggedIn: Boolean) {
        val wasSignedIn = signedIn
        signedIn = loggedIn
        if (loggedIn) {
            _state.update { it.copy(isCheckingSession = false, isSignedIn = true) }
            if (!wasSignedIn) reload(isRefresh = false)
        } else {
            loadJob?.cancel()
            pageJob?.cancel()
            candidatesJob?.cancel()
            repos = emptyList()
            nextPage = null
            hasMore = false
            _state.value =
                IpaState(
                    isCheckingSession = false,
                    isSignedIn = false,
                )
        }
    }

    private fun selectSort(sort: IpaSort) {
        if (sort == _state.value.sort) return
        repos = emptyList()
        nextPage = null
        hasMore = false
        _state.update {
            it.copy(
                sort = sort,
                items = persistentListOf(),
                hasMore = false,
            )
        }
        if (signedIn) reload(isRefresh = false)
    }

    private fun submitSearch() {
        val query = _state.value.query.trim()
        if (query == _state.value.activeQuery) return
        repos = emptyList()
        nextPage = null
        hasMore = false
        _state.update {
            it.copy(
                activeQuery = query,
                items = persistentListOf(),
                hasMore = false,
            )
        }
        if (signedIn) reload(isRefresh = false)
    }

    private fun clearSearch() {
        val state = _state.value
        if (state.query.isEmpty() && state.activeQuery.isEmpty()) return
        val hadActiveQuery = state.activeQuery.isNotEmpty()
        repos = emptyList()
        nextPage = null
        hasMore = false
        _state.update {
            it.copy(
                query = "",
                activeQuery = "",
                items = persistentListOf(),
                hasMore = false,
            )
        }
        if (signedIn && hadActiveQuery) reload(isRefresh = false)
    }

    private fun reload(isRefresh: Boolean) {
        loadJob?.cancel()
        pageJob?.cancel()
        loadJob =
            viewModelScope.launch {
                _state.update {
                    it.copy(
                        isLoading = !isRefresh && repos.isEmpty(),
                        isRefreshing = isRefresh,
                        isLoadingMore = false,
                        errorMessage = null,
                    )
                }
                loadPage(page = 1, replace = true, forceRefresh = isRefresh)
            }
    }

    private fun loadMore() {
        val page = nextPage ?: return
        val snapshot = _state.value
        if (snapshot.isLoading || snapshot.isRefreshing || snapshot.isLoadingMore) return
        pageJob?.cancel()
        pageJob =
            viewModelScope.launch {
                _state.update { it.copy(isLoadingMore = true) }
                loadPage(page = page, replace = false, forceRefresh = false)
            }
    }

    private suspend fun loadPage(
        page: Int,
        replace: Boolean,
        forceRefresh: Boolean,
    ) {
        val snapshot = _state.value
        ipaRepository.getRepos(
            query = snapshot.activeQuery,
            sort = snapshot.sort,
            page = page,
            forceRefresh = forceRefresh,
        ).fold(
            onSuccess = { result ->
                val merged =
                    if (replace) {
                        result.items
                    } else {
                        val existing = repos.mapTo(HashSet()) { it.repo.id }
                        repos + result.items.filter { it.repo.id !in existing }
                    }
                repos = merged
                nextPage = result.nextPage
                hasMore = result.hasMore
                _state.update {
                    it.copy(
                        items =
                            merged
                                .map { item ->
                                    IpaRepoItemUi(
                                        repo = item.repo,
                                        sources = item.sources.toImmutableList(),
                                    )
                                }.toImmutableList(),
                        isLoading = false,
                        isRefreshing = false,
                        isLoadingMore = false,
                        hasMore = hasMore,
                        errorMessage = null,
                    )
                }
            },
            onFailure = { error ->
                if (error is CancellationException) throw error
                logger.error("IPA load failed (page $page): ${error.message}")
                val message =
                    if (error is RateLimitException) {
                        getString(Res.string.rate_limit_try_again)
                    } else {
                        getString(Res.string.ipa_load_failed)
                    }
                _state.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        isLoadingMore = false,
                        errorMessage = if (repos.isEmpty()) message else it.errorMessage,
                    )
                }
                if (repos.isNotEmpty()) _events.send(IpaEvent.OnMessage(message))
            },
        )
    }

    private fun openCandidates(repo: GithubRepoSummary) {
        candidatesJob?.cancel()
        _state.update {
            it.copy(
                candidatesSheet =
                    IpaCandidatesUiState(
                        repo = repo,
                        isLoading = true,
                    ),
            )
        }
        candidatesJob =
            viewModelScope.launch {
                val candidates =
                    try {
                        ipaRepository.getCandidates(
                            owner = repo.owner.login,
                            repo = repo.name,
                            defaultBranch = repo.defaultBranch,
                            includeSecondarySources = true,
                        )
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        logger.error("IPA candidates failed for ${repo.fullName}: ${e.message}", e)
                        val message =
                            if (e is RateLimitException) {
                                getString(Res.string.rate_limit_try_again)
                            } else {
                                getString(Res.string.ipa_candidates_failed)
                            }
                        _state.update { state ->
                            val sheet = state.candidatesSheet
                            if (sheet != null && sheet.repo.id == repo.id) {
                                state.copy(candidatesSheet = sheet.copy(isLoading = false, errorMessage = message))
                            } else {
                                state
                            }
                        }
                        return@launch
                    }
                _state.update { state ->
                    val sheet = state.candidatesSheet
                    if (sheet != null && sheet.repo.id == repo.id) {
                        state.copy(
                            candidatesSheet =
                                sheet.copy(
                                    candidates = candidates.toImmutableList(),
                                    isLoading = false,
                                    errorMessage = null,
                                ),
                        )
                    } else {
                        state
                    }
                }
            }
    }

    private fun dismissCandidates() {
        candidatesJob?.cancel()
        _state.update { it.copy(candidatesSheet = null) }
    }

    private fun openCandidate(candidate: IpaCandidate) {
        _state.update { it.copy(candidatesSheet = null) }
        browserHelper.openUrl(candidate.downloadUrl) { error ->
            logger.warn("Open IPA download failed: $error")
        }
    }

    override fun onCleared() {
        super.onCleared()
        loadJob?.cancel()
        pageJob?.cancel()
        candidatesJob?.cancel()
    }
}