package com.spoqa.csagent.github

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class RepoInfo(
    val defaultBranch: String,
    val latestSha: String,
)

@Serializable
data class TreeEntry(
    val path: String,
    val type: String,
    val sha: String,
    val size: Int? = null,
)

@Serializable
data class TreeResponse(
    val sha: String,
    val tree: List<TreeEntry>,
    @SerialName("truncated") val truncated: Boolean = false,
)

interface GitHubClient {
    suspend fun getRepoInfo(owner: String, repo: String): RepoInfo
    suspend fun getTree(owner: String, repo: String, sha: String, recursive: Boolean = false): TreeResponse
    suspend fun getFile(owner: String, repo: String, blobSha: String): String
    suspend fun searchCode(owner: String, repo: String, query: String): List<TreeEntry>
}

class KtorGitHubClient(
    private val token: String,
) : GitHubClient {

    private val http = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    private fun HttpRequestBuilder.github() {
        header("Authorization", "Bearer $token")
        header("Accept", "application/vnd.github+json")
        header("X-GitHub-Api-Version", "2022-11-28")
    }

    override suspend fun getRepoInfo(owner: String, repo: String): RepoInfo {
        @Serializable
        data class BranchResponse(@SerialName("default_branch") val defaultBranch: String)

        @Serializable
        data class CommitRef(val sha: String)

        @Serializable
        data class BranchDetail(val commit: CommitRef)

        val branch = http.get("https://api.github.com/repos/$owner/$repo") { github() }
            .body<BranchResponse>()
        val detail = http.get("https://api.github.com/repos/$owner/$repo/branches/${branch.defaultBranch}") { github() }
            .body<BranchDetail>()
        return RepoInfo(defaultBranch = branch.defaultBranch, latestSha = detail.commit.sha)
    }

    override suspend fun getTree(owner: String, repo: String, sha: String, recursive: Boolean): TreeResponse {
        val recursiveParam = if (recursive) "?recursive=1" else ""
        return http.get("https://api.github.com/repos/$owner/$repo/git/trees/$sha$recursiveParam") { github() }
            .body()
    }

    override suspend fun getFile(owner: String, repo: String, blobSha: String): String {
        @Serializable
        data class BlobResponse(val content: String, val encoding: String)

        val blob = http.get("https://api.github.com/repos/$owner/$repo/git/blobs/$blobSha") { github() }
            .body<BlobResponse>()
        return if (blob.encoding == "base64") {
            java.util.Base64.getMimeDecoder().decode(blob.content).toString(Charsets.UTF_8)
        } else {
            blob.content
        }
    }

    override suspend fun searchCode(owner: String, repo: String, query: String): List<TreeEntry> {
        @Serializable
        data class SearchItem(val path: String, val sha: String)

        @Serializable
        data class SearchResponse(
            @SerialName("total_count") val totalCount: Int,
            val items: List<SearchItem>,
        )

        val result = http.get("https://api.github.com/search/code") {
            github()
            parameter("q", "$query repo:$owner/$repo")
            parameter("per_page", 20)
        }.body<SearchResponse>()

        return result.items.map { TreeEntry(path = it.path, type = "blob", sha = it.sha) }
    }
}
