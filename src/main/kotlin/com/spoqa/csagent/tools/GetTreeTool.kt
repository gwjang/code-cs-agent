package com.spoqa.csagent.tools

import ai.koog.agents.core.tools.annotations.LLMDescription
import ai.koog.agents.core.tools.annotations.Tool
import kotlinx.coroutines.runBlocking

@Tool("getTree")
@LLMDescription("GitHub 레포지토리의 파일 트리 구조를 가져옵니다. 어떤 파일이 어디에 있는지 파악할 때 사용하세요. recursive=true 로 하면 전체 구조를 한 번에 받습니다.")
fun getTree(
    @LLMDescription("GitHub 소유자")
    owner: String,
    @LLMDescription("레포지토리 이름")
    repo: String,
    @LLMDescription("브랜치명 또는 commit SHA")
    sha: String,
    @LLMDescription("하위 디렉토리 포함 여부 (기본값: false)")
    recursive: Boolean = false,
): String = runBlocking {
    runCatching {
        val tree = githubClient.getTree(owner, repo, sha, recursive)
        buildString {
            appendLine("total ${tree.tree.size} entries (truncated=${tree.truncated})")
            tree.tree.forEach { entry ->
                appendLine("${entry.type.padEnd(4)} ${entry.path}  sha=${entry.sha}")
            }
        }
    }.getOrElse { "오류: ${it.message}" }
}
