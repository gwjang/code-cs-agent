package com.spoqa.csagent.cache

import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration

class InMemoryCacheStore : CacheStore {
    private val store = ConcurrentHashMap<String, String>()

    override suspend fun get(key: String): String? = store[key]

    override suspend fun set(key: String, value: String, ttl: Duration?) {
        store[key] = value
    }
}
