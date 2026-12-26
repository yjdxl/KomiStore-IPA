package zed.rainxch.core.presentation.components.ipa

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import zed.rainxch.core.domain.model.ipa.IpaCandidate
import zed.rainxch.core.domain.model.ipa.IpaSource
import zed.rainxch.core.presentation.components.buttons.KomiButton
import zed.rainxch.core.presentation.components.buttons.KomiButtonVariant
import zed.rainxch.core.presentation.components.chips.KomiChip
import zed.rainxch.core.presentation.components.chips.KomiChipKind
import zed.rainxch.core.presentation.components.chips.KomiChipSize
import zed.rainxch.core.presentation.components.dividers.KomiHorizontalDivider
import zed.rainxch.core.presentation.components.icon.KomiIcon
import zed.rainxch.core.presentation.components.overlays.KomiSheet
import zed.rainxch.core.presentation.components.overlays.KomiSheetPlacement
import zed.rainxch.core.presentation.components.progress.KomiCircularProgress
import zed.rainxch.core.presentation.components.text.KomiText
import zed.rainxch.core.presentation.components.text.KomiTextRole
import zed.rainxch.core.presentation.locals.LocalPersonality
import zed.rainxch.core.presentation.utils.formatFileSize
import zed.rainxch.githubstore.core.presentation.res.Res
import zed.rainxch.githubstore.core.presentation.res.home_retry
import zed.rainxch.githubstore.core.presentation.res.ipa_candidates_empty
import zed.rainxch.githubstore.core.presentation.res.ipa_candidates_hint
import zed.rainxch.githubstore.core.presentation.res.ipa_candidates_loading
import zed.rainxch.githubstore.core.presentation.res.ipa_candidates_title
import zed.rainxch.githubstore.core.presentation.res.ipa_source_readme
import zed.rainxch.githubstore.core.presentation.res.ipa_source_release
import zed.rainxch.githubstore.core.presentation.res.ipa_source_tree

@Composable
fun IpaSource.toLabel(): String =
    stringResource(
        when (this) {
            IpaSource.Release -> Res.string.ipa_source_release
            IpaSource.SourceTree -> Res.string.ipa_source_tree
            IpaSource.Readme -> Res.string.ipa_source_readme
        },
    )

@Composable
fun IpaSourceChip(
    source: IpaSource,
    modifier: Modifier = Modifier,
) {
    KomiChip(
        label = source.toLabel(),
        modifier = modifier,
        kind = KomiChipKind.Info,
        size = KomiChipSize.Sm,
        tilt = false,
    )
}

fun ipaCandidateMeta(candidate: IpaCandidate): String =
    buildList {
        candidate.version?.takeIf { it.isNotBlank() }?.let { add(it) }
        candidate.sizeBytes?.takeIf { it > 0L }?.let { add(formatFileSize(it)) }
    }.joinToString(" · ")

@Composable
fun IpaCandidatesSheet(
    repoLabel: String,
    candidates: List<IpaCandidate>,
    isLoading: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSelect: (IpaCandidate) -> Unit,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
) {
    val colors = LocalPersonality.current.colors
    KomiSheet(
        onDismiss = onDismiss,
        modifier = modifier,
        placement = KomiSheetPlacement.Bottom,
        title = stringResource(Res.string.ipa_candidates_title),
    ) {
        KomiText(
            text = repoLabel,
            role = KomiTextRole.Caption,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        KomiText(
            text = stringResource(Res.string.ipa_candidates_hint),
            role = KomiTextRole.Caption,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp),
        )
        Spacer(Modifier.size(12.dp))

        when {
            isLoading -> {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    KomiCircularProgress(modifier = Modifier.size(22.dp))
                    KomiText(
                        text = stringResource(Res.string.ipa_candidates_loading),
                        role = KomiTextRole.Body,
                        color = colors.onSurfaceVariant,
                    )
                }
            }

            errorMessage != null -> {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    KomiText(
                        text = errorMessage,
                        role = KomiTextRole.Body,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    if (onRetry != null) {
                        KomiButton(
                            onClick = onRetry,
                            label = stringResource(Res.string.home_retry),
                            variant = KomiButtonVariant.Outline,
                        )
                    }
                }
            }

            candidates.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    KomiText(
                        text = stringResource(Res.string.ipa_candidates_empty),
                        role = KomiTextRole.Body,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            else -> {
                candidates.forEachIndexed { index, candidate ->
                    if (index > 0) KomiHorizontalDivider()
                    IpaCandidateRow(
                        candidate = candidate,
                        onSelect = onSelect,
                    )
                }
            }
        }
        Spacer(Modifier.size(8.dp))
    }
}

@Composable
private fun IpaCandidateRow(
    candidate: IpaCandidate,
    onSelect: (IpaCandidate) -> Unit,
) {
    val colors = LocalPersonality.current.colors
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable { onSelect(candidate) }
                .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            KomiText(
                text = candidate.fileName,
                role = KomiTextRole.Body,
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IpaSourceChip(source = candidate.source)
                val meta = ipaCandidateMeta(candidate)
                if (meta.isNotEmpty()) {
                    KomiText(
                        text = meta,
                        role = KomiTextRole.Caption,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        KomiIcon(
            imageVector = Icons.Outlined.Download,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(22.dp),
        )
    }
}