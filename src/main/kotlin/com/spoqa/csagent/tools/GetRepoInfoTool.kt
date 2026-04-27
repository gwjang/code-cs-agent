package com.spoqa.csagent.tools

import ai.koog.agents.core.tools.annotations.LLMDescription
import ai.koog.agents.core.tools.annotations.Tool
import com.spoqa.csagent.github.GitHubClient
import kotlinx.coroutines.runBlocking

lateinit var githubClient: GitHubClient

@Tool("getRepoInfo")
@LLMDescription("GitHub 레포지토리의 기본 정보(default 브랜치, 최신 commit SHA)를 가져옵니다. 코드 탐색의 첫 단계로 사용하세요.")
fun getRepoInfo(
    @LLMDescription("GitHub 소유자 (사용자명 또는 조직명)")
    owner: String,
    @LLMDescription("레포지토리 이름")
    repo: String,
): String = runBlocking {
    runCatching {
        val info = githubClient.getRepoInfo(owner, repo)
        "default_branch=${info.defaultBranch} latest_sha=${info.latestSha}"
    }.getOrElse { "오류: ${it.message}" }
}
