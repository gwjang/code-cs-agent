package com.spoqa.csagent

import ai.koog.prompt.executor.clients.google.GoogleLLMClient
import ai.koog.prompt.executor.llms.MultiLLMPromptExecutor
import com.spoqa.csagent.agent.CodeQAAgent
import com.spoqa.csagent.cache.InMemoryCacheStore
import com.spoqa.csagent.cache.RedisCacheStore
import com.spoqa.csagent.github.CachedGitHubClient
import com.spoqa.csagent.github.KtorGitHubClient
import com.spoqa.csagent.tools.githubClient
import io.github.crackthecodeabhi.kreds.connection.Endpoint
import io.github.crackthecodeabhi.kreds.connection.newClient
import kotlinx.coroutines.runBlocking
import java.net.URI

fun main() = runBlocking {
    val apiKey = System.getProperty("API_KEY")
        ?: System.getenv("API_KEY")
        ?: error("API_KEY가 설정되지 않았습니다. local.properties에 API_KEY를 추가하세요.")

    val githubToken = System.getProperty("GITHUB_TOKEN")
        ?: System.getenv("GITHUB_TOKEN")
        ?: error("GITHUB_TOKEN이 설정되지 않았습니다. local.properties에 GITHUB_TOKEN을 추가하세요.")

    val redisUrl = System.getProperty("REDIS_URL")
        ?: System.getenv("REDIS_URL")
        ?: "redis://localhost:6379/0"

    val cacheStore = runCatching {
        val uri = URI(redisUrl)
        val redisClient = newClient(Endpoint(uri.host, uri.port.takeIf { it > 0 } ?: 6379))
        RedisCacheStore(redisClient)
    }.getOrElse {
        println("⚠️  Redis 연결 실패 (${it.message}) — 인메모리 캐시로 대체합니다.")
        InMemoryCacheStore()
    }

    githubClient = CachedGitHubClient(
        real = KtorGitHubClient(token = githubToken),
        store = cacheStore,
    )

    val sessionId = java.util.UUID.randomUUID().toString().take(8)
    val executor = MultiLLMPromptExecutor(GoogleLLMClient(apiKey = apiKey))
    val agent = CodeQAAgent(executor, sessionId = sessionId)

    println("GitHub Code Q&A Agent")
    println("=====================")
    println("세션 ID: $sessionId  (대화 기록: .csagent/sessions/$sessionId/)")
    println("사용법: GitHub 레포와 함께 질문을 입력하세요.")
    println("예) spoqa/dodo-cart-service-kotlin 에서 결제 흐름이 어떻게 돼?")
    println("종료: exit 또는 Ctrl+C")
    println()

    while (true) {
        print("You > ")
        val input = readlnOrNull()?.trim() ?: break
        if (input.isEmpty()) continue
        if (input.lowercase() == "exit") {
            println("안녕히 가세요!")
            break
        }

        println()
        val response = agent.ask(input)
        println("\nAssistant > $response\n")
    }
}
