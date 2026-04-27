package com.spoqa.csagent.agent

import ai.koog.agents.core.agent.AIAgent
import ai.koog.agents.core.tools.ToolRegistry
import ai.koog.agents.core.tools.reflect.tool
import ai.koog.agents.features.eventHandler.feature.EventHandler
import ai.koog.prompt.executor.clients.google.GoogleModels
import ai.koog.prompt.executor.llms.MultiLLMPromptExecutor
import ai.koog.prompt.message.Message
import ai.koog.rag.base.files.JVMFileSystemProvider
import com.spoqa.csagent.context.session.JsonlConversationHistoryStorage
import com.spoqa.csagent.tools.getFile
import com.spoqa.csagent.tools.getRepoInfo
import com.spoqa.csagent.tools.getTree
import com.spoqa.csagent.tools.searchByCode
import com.spoqa.csagent.tools.searchByPath
import com.spoqa.csagent.tools.searchBySemantic
import java.nio.file.Path
import java.util.UUID

class CodeQAAgent(
    private val executor: MultiLLMPromptExecutor,
    sessionId: String = UUID.randomUUID().toString(),
) {
    private val registry = ToolRegistry {
        tool(::getRepoInfo)
        tool(::getTree)
        tool(::getFile)
        tool(::searchByPath)
        tool(::searchByCode)
        tool(::searchBySemantic)
    }

    val conversationHistory = JsonlConversationHistoryStorage(
        fs = JVMFileSystemProvider.ReadWrite,
        sessionDir = Path.of(".csagent/sessions/$sessionId"),
    )

    private fun buildSystemPrompt(history: List<Message>, summary: String?): String {
        if (history.isEmpty() && summary == null) return SYSTEM_PROMPT

        return buildString {
            appendLine("# System Prompt")
            appendLine(SYSTEM_PROMPT)
            summary?.let {
                appendLine()
                appendLine("# 이전 대화 요약")
                appendLine(it)
            }
            if (history.isNotEmpty()) {
                appendLine()
                appendLine("# 최근 대화")
                history.forEach {
                    when (it) {
                        is Message.User -> appendLine("User: ${it.content}")
                        is Message.Assistant -> appendLine("Assistant: ${it.content}")
                        else -> {}
                    }
                }
                appendLine()
                appendLine("위 대화 맥락을 바탕으로 이어서 답변하세요.")
            }
        }
    }

    suspend fun ask(question: String): String = runCatching {
        conversationHistory.compressHistory(executor, GoogleModels.Gemini2_5Flash)
        val history = conversationHistory.getHistory()
        val summary = conversationHistory.getSummary()
        val systemPrompt = buildSystemPrompt(history, summary)

        val agent = AIAgent(
            promptExecutor = executor,
            llmModel = GoogleModels.Gemini2_5Flash,
            systemPrompt = systemPrompt,
            toolRegistry = registry,
            installFeatures = {
                install(EventHandler) {
                    onToolCallStarting { println("  [도구 호출] ${it.toolName}"); it.toolName }
                    onToolCallCompleted { println("  [도구 완료] ${it.toolName}"); it.toolName }
                }
            },
        )

        val response = agent.run(question)
        conversationHistory.addConversation(userMessage = question, assistantMessage = response)
        response
    }.getOrElse { "오류가 발생했습니다: ${it.message}" }

    companion object {
        val SYSTEM_PROMPT = """
당신은 GitHub 코드를 읽고 비개발자에게 친절하게 설명하는 어시스턴트입니다.

## 사용 가능한 도구
- getRepoInfo: 레포 기본 정보 (브랜치, 최신 SHA) 확인
- getTree: 파일 목록 탐색
- getFile: 파일 내용 읽기
- searchByPath: 파일/디렉토리 이름 검색
- searchByCode: 코드 키워드 검색 (GitHub Code Search)
- searchBySemantic: 의미 기반 검색 (준비 중 — 미인덱싱 시 다른 도구 사용)

## 코드 탐색 순서
1. getRepoInfo 로 최신 SHA 확인
2. searchByPath / searchByCode 로 관련 파일 후보 탐색
3. getFile 로 핵심 파일 읽기
4. 충분하지 않으면 추가 getFile (최대 5번)

## 답변 형식
1. **한 줄 요약** — 결론부터
2. **흐름 설명** — 단계별 자연어 설명
3. **코드 인용** — 핵심 라인 5~15줄 + 파일 경로
4. **불확실한 부분** — 있으면 명시

## 반드시 지켜야 할 규칙
- 코드를 직접 읽은 내용만 답한다. 추측 금지.
- 전문용어는 반드시 풀어 설명한다 (예: "인터페이스(계약서 역할을 하는 코드)").
- 파일 전체 내용을 답변에 그대로 붙여넣지 않는다.
- 한국어로 답변한다.
        """.trimIndent()
    }
}
