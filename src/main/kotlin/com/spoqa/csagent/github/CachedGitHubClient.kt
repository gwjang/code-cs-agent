package com.spoqa.csagent.github

import com.spoqa.csagent.cache.CacheStore
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.time.Duration.Companion.hours

private const val PREFIX = "csagent:v1"
private val json = Json { ignoreUnknownKeys = true }

class CachedGitHubClient(
    private val real: GitHubClient,
    private val store: CacheStore,
) : GitHubClient {

    override suspend fun getRepoInfo(owner: String, repo: String): RepoInfo {
        val key = "$PREFIX:repo-meta:$owner/$repo"
        return store.get(key)
            ?.let { json.decodeFromString<RepoInfo>(it) }
            ?: real.getRepoInfo(owner, repo).also { store.set(key, json.encodeToString(it), ttl = 24.hours) }
    }

    override suspend fun getTree(owner: String, repo: String, sha: String, recursive: Boolean): TreeResponse {
        val key = "$PREFIX:tree:$owner/$repo@$sha"
        return store.get(key)
            ?.let { json.decodeFromString<TreeResponse>(it) }
            ?: real.getTree(owner, repo, sha, recursive).also { store.set(key, json.encodeToString(it)) }
    }

    override suspend fun getFile(owner: String, repo: String, blobSha: String): String {
        val key = "$PREFIX:blob:$blobSha"
        return store.get(key)
            ?: real.getFile(owner, repo, blobSha).also { store.set(key, it) }
    }

    override suspend fun searchCode(owner: String, repo: String, query: String): List<TreeEntry> =
        real.searchCode(owner, repo, query)
}
