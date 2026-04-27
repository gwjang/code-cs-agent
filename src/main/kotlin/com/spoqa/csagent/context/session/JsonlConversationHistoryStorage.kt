package com.spoqa.csagent.context.session

import ai.koog.prompt.dsl.prompt
import ai.koog.prompt.executor.model.PromptExecutor
import ai.koog.prompt.llm.LLModel
import ai.koog.prompt.message.Message
import ai.koog.prompt.message.RequestMetaInfo
import ai.koog.prompt.message.ResponseMetaInfo
import ai.koog.rag.base.files.JVMFileSystemProvider
import ai.koog.rag.base.files.createDirectory
import ai.koog.rag.base.files.readText
import ai.koog.rag.base.files.writeText
import kotlin.time.Instant
import kotlinx.serialization.json.Json
import java.nio.file.Path
import kotlin.time.Clock.System as KotlinClock

/**
 * JSONL 파일 기반 대화 기록 저장소.
 * - 히스토리: .csagent/sessions/{sessionId}/session.jsonl
 * - 요약: .csagent/sessions/{sessionId}/summary.md
 * - 대화가 COMPRESS_THRESHOLD를 넘으면 앞부분을 LLM으로 요약 압축
 */
class JsonlConversationHistoryStorage(
    private val fs: JVMFileSystemProvider.ReadWrite,
    private val sessionDir: Path,
    private val json: Json = Json {
        ignoreUnknownKeys = true
        prettyPrint = false
    },
) : ConversationHistoryStorage {

    private val historyFile: Path get() = fs.joinPath(sessionDir, "session.jsonl")
    private val summaryFile: Path get() = fs.joinPath(sessionDir, "summary.md")

    private suspend fun ensureDirectory() {
        if (!fs.exists(sessionDir)) fs.createDirectory(sessionDir)
    }

    private suspend fun loadAllMessages(): List<Message> {
        if (!fs.exists(historyFile)) return emptyList()
        return fs.readText(historyFile).lines()
            .filter { it.isNotBlank() }
            .mapNotNull {
                runCatching { json.decodeFromString<JsonlEntry>(it).message }
                    .onFailure { err -> System.err.println("[경고] 대화 기록 파싱 실패: ${err.message}") }
                    .getOrNull()
            }
    }

    override suspend fun addConversation(userMessage: String, assistantMessage: String) {
        ensureDirectory()
        val existing = if (fs.exists(historyFile)) fs.readText(historyFile) else ""
        val newLines = listOf(
            JsonlEntry(Instant.fromEpochMilliseconds(System.currentTimeMillis()), Message.User(userMessage, RequestMetaInfo.create(KotlinClock))),
            JsonlEntry(Instant.fromEpochMilliseconds(System.currentTimeMillis()), Message.Assistant(assistantMessage, ResponseMetaInfo.create(KotlinClock))),
        ).joinToString("\n") { json.encodeToString<JsonlEntry>(it) }

        fs.writeText(historyFile, if (existing.isEmpty()) newLines else "$existing\n$newLines")
    }

    override suspend fun getHistory(): List<Message> = loadAllMessages().takeLast(KEEP_RECENT)

    override suspend fun getSummary(): String? {
        if (!fs.exists(summaryFile)) return null
        return fs.readText(summaryFile).ifBlank { null }
    }

    override suspend fun compressHistory(executor: PromptExecutor, model: LLModel) {
        val allMessages = loadAllMessages()
        if (allMessages.size <= COMPRESS_THRESHOLD) return

        val toSummarize = allMessages.dropLast(KEEP_RECENT)
        val conversationText = buildString {
            getSummary()?.let { appendLine("이전 요약: $it\n") }
            toSummarize.forEach {
                when (it) {
                    is Message.User -> appendLine("User: ${it.content}")
                    is Message.Assistant -> appendLine("Assistant: ${it.content}")
                    else -> {}
                }
            }
        }

        val summarizePrompt = prompt("summarize") {
            system(conversationText)
            user("이 대화를 간결하게 요약하세요:")
        }
        val summary = executor.execute(model = model, prompt = summarizePrompt)
            .firstOrNull()?.content ?: return

        fs.writeText(summaryFile, summary)
    }

    companion object {
        private const val COMPRESS_THRESHOLD = 10
        private const val KEEP_RECENT = 4
    }
}
