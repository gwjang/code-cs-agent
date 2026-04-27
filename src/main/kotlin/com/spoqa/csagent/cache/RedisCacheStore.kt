package com.spoqa.csagent.cache

import io.github.crackthecodeabhi.kreds.connection.KredsClient
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlin.time.Duration  // TTL parameter reserved for future use

private val logger = KotlinLogging.logger {}

class RedisCacheStore(
    private val client: KredsClient,
) : CacheStore {

    override suspend fun get(key: String): String? {
        val value = client.get(key)
        if (value == null) logger.debug { "cache miss: key=$key" }
        return value
    }

    override suspend fun set(key: String, value: String, ttl: Duration?) {
        // TODO: TTL 지원 — Kreds SetOption API 확인 후 추가
        // 현재는 TTL 없이 영구 저장 (repo-meta는 세션 재시작 시 자동 갱신)
        client.set(key, value)
    }
}
