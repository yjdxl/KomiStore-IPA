package zed.rainxch.ipa.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import zed.rainxch.core.domain.model.ipa.IpaSort
import zed.rainxch.core.presentation.components.bars.KomiTopBar
import zed.rainxch.core.presentation.components.buttons.KomiButton
import zed.rainxch.core.presentation.components.buttons.KomiButtonVariant
import zed.rainxch.core.presentation.components.discovery.DiscoveryChip
import zed.rainxch.core.presentation.components.discovery.DiscoveryFeed
import zed.rainxch.core.presentation.components.discovery.DiscoveryFeedStatus
import zed.rainxch.core.presentation.components.icon.KomiIcon
import zed.rainxch.core.presentation.components.inputs.KomiTextField
import zed.rainxch.core.presentation.components.ipa.IpaCandidatesSheet
import zed.rainxch.core.presentation.components.overlays.KomiToastState
import zed.rainxch.core.presentation.components.overlays.rememberKomiToastState
import zed.rainxch.core.presentation.components.progress.KomiLoadingIndicator
import zed.rainxch.core.presentation.components.scaffold.KomiScaffold
import zed.rainxch.core.presentation.components.text.KomiText
import zed.rainxch.core.presentation.components.text.KomiTextRole
import zed.rainxch.core.presentation.layout.withoutBottom
import zed.rainxch.core.presentation.locals.LocalPersonality
import zed.rainxch.core.presentation.personality.usesDecor
import zed.rainxch.core.presentation.utils.ObserveAsEvents
import zed.rainxch.githubstore.core.presentation.res.Res
import zed.rainxch.githubstore.core.presentation.res.home_retry
import zed.rainxch.githubstore.core.presentation.res.ipa_empty_title
import zed.rainxch.githubstore.core.presentation.res.ipa_load_failed
import zed.rainxch.githubstore.core.presentation.res.ipa_masthead_subtitle
import zed.rainxch.githubstore.core.presentation.res.ipa_masthead_title
import zed.rainxch.githubstore.core.presentation.res.ipa_masthead_title_accent
import zed.rainxch.githubstore.core.presentation.res.ipa_search_hint
import zed.rainxch.githubstore.core.presentation.res.ipa_sign_in_body
import zed.rainxch.githubstore.core.presentation.res.ipa_sign_in_title
import zed.rainxch.githubstore.core.presentation.res.ipa_sort_newest
import zed.rainxch.githubstore.core.presentation.res.ipa_sort_popular
import zed.rainxch.githubstore.core.presentation.res.ipa_sort_updated
import zed.rainxch.githubstore.core.presentation.res.sign_in_with_github
import zed.rainxch.ipa.presentation.components.IpaRepoCard

@Composable
fun IpaRoot(
    onNavigateToDetails: (repoId: Long) -> Unit,
    onNavigateToSignIn: () -> Unit,
    viewModel: IpaViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toastState = rememberKomiToastState()
    val listState = rememberLazyStaggeredGridState()

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is IpaEvent.OnMessage -> toastState.show(event.message)
        }
    }

    IpaScreen(
        state = state,
        toastState = toastState,
        listState = listState,
        onAction = { action ->
            when (action) {
                IpaAction.OnSignInClick -> onNavigateToSignIn()
                is IpaAction.OnRepoClick -> onNavigateToDetails(action.repoId)
                else -> viewModel.onAction(action)
            }
        },
    )
}

@Composable
private fun IpaScreen(
    state: IpaState,
    toastState: KomiToastState,
    listState: LazyStaggeredGridState,
    onAction: (IpaAction) -> Unit,
) {
    KomiScaffold(
        topBar = {
            KomiTopBar(
                title = stringResource(Res.string.ipa_masthead_title),
                titleAccent = stringResource(Res.string.ipa_masthead_title_accent),
                subtitle = if (LocalPersonality.current.usesDecor) stringResource(Res.string.ipa_masthead_subtitle) else null,
            )
        },
        toastState = toastState,
    ) { innerPadding ->
        when {
            state.isCheckingSession -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    KomiLoadingIndicator()
                }
            }

            !state.isSignedIn -> {
                IpaSignedOutGuide(
                    onSignInClick = { onAction(IpaAction.OnSignInClick) },
                    modifier = Modifier.padding(innerPadding),
                )
            }

            else -> {
                val sortChips =
                    listOf(
                        DiscoveryChip(id = IpaSort.Popular.name, label = stringResource(Res.string.ipa_sort_popular)),
                        DiscoveryChip(id = IpaSort.RecentlyUpdated.name, label = stringResource(Res.string.ipa_sort_updated)),
                        DiscoveryChip(id = IpaSort.Newest.name, label = stringResource(Res.string.ipa_sort_newest)),
                    ).toImmutableList()

                Column(
                    modifier = Modifier.fillMaxSize().padding(innerPadding.withoutBottom()),
                ) {
                    KomiTextField(
                        value = state.query,
                        onValueChange = { value -> onAction(IpaAction.OnQueryChange(value)) },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                        placeholder = stringResource(Res.string.ipa_search_hint),
                        leadingIcon = Icons.Rounded.Search,
                        onClear = { onAction(IpaAction.OnClearQuery) },
                        keyboardType = KeyboardType.Text,
                        onCommit = { onAction(IpaAction.OnSearchSubmit) },
                        multiline = false,
                    )
                    DiscoveryFeed(
                        chips = sortChips,
                        selectedChip = state.sort.name,
                        status =
                            DiscoveryFeedStatus(
                                isLoading = state.isLoading,
                                isRefreshing = state.isRefreshing,
                                isLoadingMore = state.isLoadingMore,
                                hasMore = state.hasMore,
                                isEmpty = state.items.isEmpty(),
                                errorMessage = null,
                            ),
                        listState = listState,
                        gridLayout = false,
                        bottomInset = innerPadding.calculateBottomPadding(),
                        onSelectChip = { id -> onAction(IpaAction.OnSortSelected(IpaSort.valueOf(id))) },
                        onRefresh = { onAction(IpaAction.OnRefresh) },
                        onRetry = { onAction(IpaAction.OnRetry) },
                        onLoadMore = { onAction(IpaAction.OnLoadMore) },
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        empty = {
                            if (state.errorMessage != null) {
                                IpaError(
                                    message = state.errorMessage,
                                    onRetry = { onAction(IpaAction.OnRetry) },
                                )
                            } else {
                                IpaEmpty()
                            }
                        },
                    ) {
                        items(
                            state.items,
                            key = { item -> "ipa_${item.repo.id}" },
                        ) { item ->
                            IpaRepoCard(
                                item = item,
                                onClick = { onAction(IpaAction.OnRepoClick(item.repo.id)) },
                                onDownloadClick = { onAction(IpaAction.OnOpenCandidates(item.repo)) },
                                modifier = Modifier.fillMaxWidth().animateItem(),
                            )
                        }
                    }
                }
            }
        }
    }

    state.candidatesSheet?.let { sheet ->
        IpaCandidatesSheet(
            repoLabel = sheet.repo.fullName,
            candidates = sheet.candidates,
            isLoading = sheet.isLoading,
            errorMessage = sheet.errorMessage,
            onDismiss = { onAction(IpaAction.OnDismissCandidates) },
            onSelect = { candidate -> onAction(IpaAction.OnOpenCandidate(candidate)) },
            onRetry = { onAction(IpaAction.OnRetryCandidates) },
        )
    }
}

@Composable
private fun IpaSignedOutGuide(
    onSignInClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPersonality.current.colors
    Box(
        modifier = modifier.fillMaxSize().padding(horizontal = 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            KomiIcon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(40.dp),
            )
            KomiText(
                text = stringResource(Res.string.ipa_sign_in_title),
                role = KomiTextRole.SectionTitle,
                textAlign = TextAlign.Center,
            )
            KomiText(
                text = stringResource(Res.string.ipa_sign_in_body),
                role = KomiTextRole.Body,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            KomiButton(
                onClick = onSignInClick,
                label = stringResource(Res.string.sign_in_with_github),
                variant = KomiButtonVariant.Primary,
            )
        }
    }
}

@Composable
private fun IpaEmpty() {
    Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = 64.dp),
        contentAlignment = Alignment.Center,
    ) {
        KomiText(
            text = stringResource(Res.string.ipa_empty_title),
            role = KomiTextRole.SectionTitle,
            color = LocalPersonality.current.colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun IpaError(
    message: String,
    onRetry: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 64.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            KomiText(
                text = stringResource(Res.string.ipa_load_failed),
                role = KomiTextRole.SectionTitle,
                textAlign = TextAlign.Center,
            )
            KomiText(
                text = message,
                role = KomiTextRole.Body,
                color = LocalPersonality.current.colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            KomiButton(
                onClick = onRetry,
                label = stringResource(Res.string.home_retry),
                variant = KomiButtonVariant.Outline,
            )
        }
    }
}