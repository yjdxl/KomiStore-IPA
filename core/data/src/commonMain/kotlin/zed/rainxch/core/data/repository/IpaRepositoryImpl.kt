package zed.rainxch.core.data.repository

import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import zed.rainxch.core.data.cache.CacheManager
import zed.rainxch.core.data.cache.CacheManager.CacheTtl.RELEASES
import zed.rainxch.core.data.cache.CacheManager.CacheTtl.SEARCH_RESULTS
import zed.rainxch.core.data.dto.AssetNetwork
import zed.rainxch.core.data.dto.GithubRepoNetworkModel
import zed.rainxch.core.data.dto.GithubRepoSearchResponse
import zed.rainxch.core.data.dto.IpaTreeResponse
import zed.rainxch.core.data.dto.ReleaseNetwork
import zed.rainxch.core.data.mappers.toSummary
import zed.rainxch.core.data.network.GitHubClientProvider
import zed.rainxch.core.data.network.executeRequest
import zed.rainxch.core.domain.logging.KomiStoreLogger
import zed.rainxch.core.domain.model.error.RateLimitException
import zed.rainxch.core.domain.model.ipa.IpaCandidate
import zed.rainxch.core.domain.model.ipa.IpaPage
import zed.rainxch.core.domain.model.ipa.IpaRepoItem
import zed.rainxch.core.domain.model.ipa.IpaSort
import zed.rainxch.core.domain.model.ipa.IpaSource
import zed.rainxch.core.domain.model.repository.DiscoveryPlatform
import zed.rainxch.core.domain.repository.IpaRepository
import zed.rainxch.core.domain.utils.buildIpaSearchParams
import zed.rainxch.core.domain.utils.encodePathSegments
import zed.rainxch.core.domain.utils.extractIpaLinksFromMarkdown
import zed.rainxch.core.domain.utils.githubRawFileUrl
import zed.rainxch.core.domain.utils.ipaFileNameFromUrl
import zed.rainxch.core.domain.utils.isIpaFileName

class IpaRepositoryImpl(
    private val clientProvider: GitHubClientProvider,
    private val cacheManager: CacheManager,
    private val logger: KomiStoreLogger,
) : IpaRepository {
    private val httpClient get() = clientProvider.client

    override suspend fun getRepos(
        query: String,
        sort: IpaSort,
        page: Int,
        forceRefresh: Boolean,
    ): Result<IpaPage> {
        val keyword = query.trim()
        val cacheKey = "ipa:repos:v1:${sort.name}:${keyword.lowercase()}:$page"
        if (!forceRefresh) {
            cacheManager.get<IpaPage>(cacheKey)?.let { return Result.success(it) }
        }
        return try {
            val result = fetchReposPage(keyword, sort, page)
            cacheManager.put(cacheKey, result, SEARCH_RESULTS)
            Result.success(result)
        } catch (e: RateLimitException) {
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.error("IPA repo search failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    override suspend fun getCandidates(
        owner: String,
        repo: String,
        defaultBranch: String,
        includeSecondarySources: Boolean,
    ): List<IpaCandidate> {
        val cacheKey = candidatesCacheKey(owner, repo, defaultBranch, includeSecondarySources)
        cacheManager.get<List<IpaCandidate>>(cacheKey)?.let { return it }
        val candidates =
            try {
                collectCandidates(owner, repo, defaultBranch, includeSecondarySources)
            } catch (e: CancellationException) {
                throw e
            } catch (e: RateLimitException) {
                throw e
            } catch (e: Exception) {
                logger.error("IPA candidate probe failed for $owner/$repo: ${e.message}", e)
                return emptyList()
            }
        cacheManager.put(cacheKey, candidates, RELEASES)
        return candidates
    }

    private suspend fun fetchReposPage(
        keyword: String,
        sort: IpaSort,
        page: Int,
    ): IpaPage {
        val params = buildIpaSearchParams(keyword, sort)
        var currentPage = page.coerceAtLeast(1)
        var scanned = 0
        val collected = ArrayList<IpaRepoItem>()
        var nextPage: Int? = null
        var totalCount: Int? = null

        while (scanned < MAX_SCANNED_PAGES && currentPage <= MAX_RESULT_PAGE) {
            currentCoroutineContext().ensureActive()
            val response =
                httpClient
                    .executeRequest<GithubRepoSearchResponse> {
                        get("/search/repositories") {
                            parameter("q", params.query)
                            parameter("sort", params.sort)
                            parameter("order", params.order)
                            parameter("per_page", SEARCH_PAGE_SIZE)
                            parameter("page", currentPage)
                        }
                    }.getOrThrow()

            totalCount = response.totalCount
            if (response.items.isEmpty()) {
                nextPage = null
                break
            }

            val verified = verifySearchPage(response.items)
            collected.addAll(verified)

            val pageHasMore =
                currentPage < MAX_RESULT_PAGE && currentPage * SEARCH_PAGE_SIZE < response.totalCount
            nextPage = if (pageHasMore) currentPage + 1 else null
            if (verified.isNotEmpty() || !pageHasMore) break

            currentPage++
            scanned++
        }

        return IpaPage(
            items = collected,
            page = page,
            nextPage = nextPage,
            totalCount = totalCount,
        )
    }

    private suspend fun verifySearchPage(items: List<GithubRepoNetworkModel>): List<IpaRepoItem> =
        coroutineScope {
            val semaphore = Semaphore(VERIFY_CONCURRENCY)
            val checks =
                items.map { repo ->
                    async {
                        semaphore.withPermit {
                            withTimeoutOrNull(PER_REPO_TIMEOUT_MS) {
                                probeSearchItem(repo)
                            }
                        }
                    }
                }
            checks.awaitAll().filterNotNull()
        }

    private suspend fun probeSearchItem(repo: GithubRepoNetworkModel): IpaRepoItem? {
        val owner = repo.owner.login
        val name = repo.name
        val cacheKey = candidatesCacheKey(owner, name, repo.defaultBranch, includeSecondarySources = false)
        var candidates = cacheManager.get<List<IpaCandidate>>(cacheKey)
        if (candidates == null) {
            candidates = collectCandidates(owner, name, repo.defaultBranch, includeSecondarySources = false)
            cacheManager.put(cacheKey, candidates, RELEASES)
        }
        if (candidates.isEmpty()) return null
        val sources = candidates.map { it.source }.distinct()
        return IpaRepoItem(
            repo =
                repo.toSummary().copy(
                    availablePlatforms = listOf(DiscoveryPlatform.Ios),
                ),
            sources = sources,
        )
    }

    private suspend fun collectCandidates(
        owner: String,
        repo: String,
        defaultBranch: String,
        includeSecondarySources: Boolean,
    ): List<IpaCandidate> {
        val result = ArrayList<IpaCandidate>()
        result.addAll(fetchReleaseCandidates(owner, repo))
        if (includeSecondarySources || result.isEmpty()) {
            result.addAll(fetchTreeCandidates(owner, repo, defaultBranch))
            result.addAll(fetchReadmeCandidates(owner, repo, defaultBranch))
        }
        return result.distinctBy { it.downloadUrl }
    }

    private suspend fun fetchReleaseCandidates(
        owner: String,
        repo: String,
    ): List<IpaCandidate> {
        val releases =
            withTimeoutOrNull(SOURCE_TIMEOUT_MS) {
                httpClient
                    .executeRequest<List<ReleaseNetwork>> {
                        get("/repos/$owner/$repo/releases") {
                            parameter("per_page", RELEASES_PER_REPO)
                        }
                    }.getOrNull()
            } ?: return emptyList()

        return releases
            .filterNot { it.draft == true }
            .flatMap { release ->
                release.assets
                    .filter { isIpaFileName(it.name) }
                    .map { asset -> asset.toIpaCandidate(release) }
            }
    }

    private suspend fun fetchTreeCandidates(
        owner: String,
        repo: String,
        defaultBranch: String,
    ): List<IpaCandidate> {
        if (defaultBranch.isBlank()) return emptyList()
        val tree =
            withTimeoutOrNull(SOURCE_TIMEOUT_MS) {
                httpClient
                    .executeRequest<IpaTreeResponse> {
                        get("/repos/$owner/$repo/git/trees/${encodePathSegments(defaultBranch)}") {
                            parameter("recursive", "1")
                        }
                    }.getOrNull()
            } ?: return emptyList()

        return tree.tree
            .asSequence()
            .filter { it.type == "blob" && isIpaFileName(it.path) }
            .take(MAX_TREE_CANDIDATES)
            .map { entry ->
                IpaCandidate(
                    source = IpaSource.SourceTree,
                    fileName = entry.path.substringAfterLast('/'),
                    downloadUrl = githubRawFileUrl(owner, repo, defaultBranch, entry.path),
                    version = null,
                    sizeBytes = entry.size,
                    publishedAt = null,
                )
            }.toList()
    }

    private suspend fun fetchReadmeCandidates(
        owner: String,
        repo: String,
        defaultBranch: String,
    ): List<IpaCandidate> {
        val markdown =
            withTimeoutOrNull(SOURCE_TIMEOUT_MS) {
                val response =
                    httpClient.get("/repos/$owner/$repo/readme") {
                        header(HttpHeaders.Accept, "application/vnd.github.raw+json")
                    }
                if (response.status.isSuccess()) response.bodyAsText() else null
            } ?: return emptyList()
        if (".ipa" !in markdown.lowercase()) return emptyList()

        return extractIpaLinksFromMarkdown(markdown, owner, repo, defaultBranch)
            .take(MAX_README_CANDIDATES)
            .mapNotNull { url ->
                val fileName = ipaFileNameFromUrl(url) ?: return@mapNotNull null
                IpaCandidate(
                    source = IpaSource.Readme,
                    fileName = fileName,
                    downloadUrl = url,
                    version = null,
                    sizeBytes = null,
                    publishedAt = null,
                )
            }
    }

    private fun AssetNetwork.toIpaCandidate(release: ReleaseNetwork): IpaCandidate =
        IpaCandidate(
            source = IpaSource.Release,
            fileName = name,
            downloadUrl = downloadUrl,
            version = release.tagName,
            sizeBytes = size,
            publishedAt = release.publishedAt,
        )

    private fun candidatesCacheKey(
        owner: String,
        repo: String,
        defaultBranch: String,
        includeSecondarySources: Boolean,
    ): String = "ipa:candidates:v1:$owner/$repo:$defaultBranch:$includeSecondarySources"

    private companion object {
        const val SEARCH_PAGE_SIZE = 30
        const val MAX_RESULT_PAGE = 1000 / SEARCH_PAGE_SIZE
        const val MAX_SCANNED_PAGES = MAX_RESULT_PAGE
        const val VERIFY_CONCURRENCY = 10
        const val PER_REPO_TIMEOUT_MS = 9_000L
        const val SOURCE_TIMEOUT_MS = 6_500L
        const val RELEASES_PER_REPO = 10
        const val MAX_TREE_CANDIDATES = 10
        const val MAX_README_CANDIDATES = 10
    }
}