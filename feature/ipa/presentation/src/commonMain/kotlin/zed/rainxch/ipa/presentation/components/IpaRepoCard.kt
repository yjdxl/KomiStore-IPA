package zed.rainxch.ipa.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import zed.rainxch.core.domain.model.repository.DiscoveryPlatform
import zed.rainxch.core.presentation.components.GitHubStoreImage
import zed.rainxch.core.presentation.components.buttons.KomiButtonVariant
import zed.rainxch.core.presentation.components.buttons.KomiIconButton
import zed.rainxch.core.presentation.components.buttons.KomiIconButtonSize
import zed.rainxch.core.presentation.components.dividers.KomiHorizontalDivider
import zed.rainxch.core.presentation.components.icon.KomiIcon
import zed.rainxch.core.presentation.components.ipa.IpaSourceChip
import zed.rainxch.core.presentation.components.surfaces.KomiScreentone
import zed.rainxch.core.presentation.components.surfaces.KomiSurface
import zed.rainxch.core.presentation.components.surfaces.KomiSurfaceElevation
import zed.rainxch.core.presentation.components.text.KomiText
import zed.rainxch.core.presentation.components.text.KomiTextRole
import zed.rainxch.core.presentation.locals.LocalPersonality
import zed.rainxch.core.presentation.utils.formatCompactCount
import zed.rainxch.core.presentation.utils.formatReleasedAgo
import zed.rainxch.core.presentation.utils.toIcon
import zed.rainxch.core.presentation.utils.toLabel
import zed.rainxch.githubstore.core.presentation.res.Res
import zed.rainxch.githubstore.core.presentation.res.ipa_download_ipa
import zed.rainxch.ipa.presentation.IpaRepoItemUi

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IpaRepoCard(
    item: IpaRepoItemUi,
    onClick: () -> Unit,
    onDownloadClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPersonality.current.colors
    val repo = item.repo

    KomiSurface(
        modifier = modifier.fillMaxWidth(),
        elevation = KomiSurfaceElevation.Card,
        screentone = KomiScreentone.Corner,
        onClick = onClick,
        contentPadding = PaddingValues(15.dp),
    ) {
        Column {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                IpaAvatar(
                    imageUrl = repo.owner.avatarUrl,
                    colors = colors,
                )
                Column(modifier = Modifier.weight(1f)) {
                    KomiText(
                        text = repo.name,
                        role = KomiTextRole.CardTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        modifier = Modifier.padding(top = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        KomiText(
                            text = "@${repo.owner.login}",
                            role = KomiTextRole.Caption,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        val language = repo.language
                        if (!language.isNullOrBlank()) {
                            KomiText(
                                text = language,
                                role = KomiTextRole.Caption,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
                DiscoveryPlatform.Ios.toIcon()?.let { icon ->
                    KomiIcon(
                        imageVector = icon,
                        contentDescription = DiscoveryPlatform.Ios.toLabel(),
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            val description = repo.description
            if (!description.isNullOrBlank()) {
                KomiText(
                    text = description,
                    role = KomiTextRole.Body,
                    color = colors.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 11.dp),
                )
            }

            FlowRow(
                modifier = Modifier.padding(top = 11.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                item.sources.forEach { source ->
                    IpaSourceChip(source = source)
                }
            }

            KomiHorizontalDivider(
                modifier = Modifier.padding(top = 12.dp),
                thickness = 2.dp,
                color = colors.divider,
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 11.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f, fill = false),
                ) {
                    IpaStat(
                        icon = Icons.Filled.Star,
                        value = formatCompactCount(repo.stargazersCount),
                        tint = colors.onSurface,
                    )
                    formatReleasedAgo(repo.updatedAt)?.let { ago ->
                        IpaStat(
                            icon = Icons.Outlined.Schedule,
                            value = ago,
                            tint = colors.onSurface,
                        )
                    }
                }
                KomiIconButton(
                    icon = Icons.Outlined.Download,
                    contentDescription = stringResource(Res.string.ipa_download_ipa),
                    onClick = onDownloadClick,
                    variant = KomiButtonVariant.Tonal,
                    size = KomiIconButtonSize.Md,
                )
            }
        }
    }
}

@Composable
private fun IpaAvatar(
    imageUrl: String?,
    colors: zed.rainxch.core.presentation.personality.model.PersonalityColors,
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier =
            Modifier
                .size(56.dp)
                .clip(shape)
                .background(colors.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (!imageUrl.isNullOrBlank()) {
            GitHubStoreImage(
                imageModel = { imageUrl },
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

@Composable
private fun IpaStat(
    icon: ImageVector,
    value: String,
    tint: androidx.compose.ui.graphics.Color,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KomiIcon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(15.dp),
        )
        KomiText(
            text = value,
            role = KomiTextRole.LabelSmall,
            color = tint,
            maxLines = 1,
        )
    }
}