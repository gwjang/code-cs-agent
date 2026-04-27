package com.spoqa.csagent.tools

import ai.koog.agents.core.tools.annotations.LLMDescription
import ai.koog.agents.core.tools.annotations.Tool
import kotlinx.coroutines.runBlocking

@Tool("searchByCode")
@LLMDescription("GitHub Code Search API로 레포 내 코드를 검색합니다. 특정 함수명, 변수명, 키워드가 어디에 있는지 찾을 때 사용하세요.")
fun searchByCode(
    @LLMDescription("GitHub 소유자")
    owner: String,
    @LLMDescription("레포지토리 이름")
    repo: String,
    @LLMDescription("검색 키워드 (예: 'calculateDiscount', 'fun processPayment')")
    query: String,
): String = runBlocking {
    runCatching {
        val results = githubClient.searchCode(owner, repo, query)
        if (results.isEmpty()) {
            "검색 결과 없음: '$query'"
        } else {
            buildString {
                appendLine("'$query' 코드 검색 결과 ${results.size}건:")
                results.forEach { appendLine("  ${it.path}  sha=${it.sha}") }
            }
        }
    }.getOrElse { "오류: ${it.message}" }
}
