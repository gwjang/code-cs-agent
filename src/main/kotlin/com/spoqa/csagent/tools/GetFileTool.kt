package com.spoqa.csagent.tools

import ai.koog.agents.core.tools.annotations.LLMDescription
import ai.koog.agents.core.tools.annotations.Tool
import kotlinx.coroutines.runBlocking

private const val MAX_FILE_CHARS = 20_000

@Tool("getFile")
@LLMDescription("GitHub 파일의 실제 내용을 가져옵니다. getTree 로 blob SHA를 확인한 뒤 사용하세요. 파일이 너무 크면 앞부분만 반환합니다.")
fun getFile(
    @LLMDescription("GitHub 소유자")
    owner: String,
    @LLMDescription("레포지토리 이름")
    repo: String,
    @LLMDescription("파일의 blob SHA (getTree 결과에서 확인)")
    blobSha: String,
): String = runBlocking {
    runCatching {
        val content = githubClient.getFile(owner, repo, blobSha)
        if (content.length > MAX_FILE_CHARS) {
            content.take(MAX_FILE_CHARS) + "\n\n... [파일이 너무 큽니다. 앞 ${MAX_FILE_CHARS}자만 표시]"
        } else {
            content
        }
    }.getOrElse { "오류: ${it.message}" }
}
