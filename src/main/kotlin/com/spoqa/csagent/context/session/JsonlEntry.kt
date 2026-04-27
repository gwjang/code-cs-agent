package com.spoqa.csagent.context.session

import ai.koog.prompt.message.Message
import kotlin.time.Instant
import kotlinx.serialization.Serializable

@Serializable
data class JsonlEntry(
    val timeStamp: Instant,
    val message: Message,
)
