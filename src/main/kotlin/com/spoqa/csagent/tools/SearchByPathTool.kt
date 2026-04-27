package com.spoqa.csagent.tools

import ai.koog.agents.core.tools.annotations.LLMDescription
import ai.koog.agents.core.tools.annotations.Tool
import kotlinx.coroutines.runBlocking

@Tool("searchByPath")
@LLMDescription("파일/디렉토리 이름 패턴으로 GitHub 레포 트리를 검색합니다. 특정 파일이 어디 있는지 찾을 때 사용하세요. 대소문자 구분 없음.")
fun searchByPath(
    @LLMDescription("GitHub 소유자")
    owner: String,
    @LLMDescription("레포지토리 이름")
    repo: String,
    @LLMDescription("브랜치명 또는 commit SHA")
    sha: String,
    @LLMDescription("검색할 경로 키워드 (예: 'payment', 'Service', '.kt')")
    query: String,
): String = runBlocking {
    runCatching {
        val tree = githubClient.getTree(owner, repo, sha, recursive = true)
        val lowerQuery = query.lowercase()
        val matches = tree.tree.filter {
            it.path.lowercase().contains(lowerQuery)
        }
        if (matches.isEmpty()) {
            "일치하는 파일 없음: '$query'"
        } else {
            buildString {
                appendLine("'$query' 검색 결과 ${matches.size}건:")
                matches.take(30).forEach { appendLine("  ${it.type.padEnd(4)} ${it.path}  sha=${it.sha}") }
                if (matches.size > 30) appendLine("  ... ${matches.size - 30}건 생략")
            }
        }
    }.getOrElse { "오류: ${it.message}" }
}
