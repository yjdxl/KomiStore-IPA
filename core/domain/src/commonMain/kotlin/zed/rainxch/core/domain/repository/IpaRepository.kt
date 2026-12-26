package zed.rainxch.core.domain.repository

import zed.rainxch.core.domain.model.ipa.IpaCandidate
import zed.rainxch.core.domain.model.ipa.IpaPage
import zed.rainxch.core.domain.model.ipa.IpaSort

interface IpaRepository {
    suspend fun getRepos(
        query: String,
        sort: IpaSort,
        page: Int,
        forceRefresh: Boolean = false,
    ): Result<IpaPage>

    suspend fun getCandidates(
        owner: String,
        repo: String,
        defaultBranch: String,
        includeSecondarySources: Boolean = true,
    ): List<IpaCandidate>
}