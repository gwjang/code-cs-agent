package com.spoqa.csagent.context.session

import ai.koog.prompt.executor.model.PromptExecutor
import ai.koog.prompt.llm.LLModel
import ai.koog.prompt.message.Message

interface ConversationHistoryStorage {
    suspend fun addConversation(userMessage: String, assistantMessage: String)
    suspend fun getHistory(): List<Message>
    suspend fun getSummary(): String?
    suspend fun compressHistory(executor: PromptExecutor, model: LLModel)
}
