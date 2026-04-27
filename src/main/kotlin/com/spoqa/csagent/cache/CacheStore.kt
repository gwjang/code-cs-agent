package com.spoqa.csagent.cache

import kotlin.time.Duration

interface CacheStore {
    suspend fun get(key: String): String?
    suspend fun set(key: String, value: String, ttl: Duration? = null)
}
