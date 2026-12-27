package com.suiyingcode.feature.agent.domain.repository
import com.suiyingcode.feature.agent.domain.model.TodoItem
import kotlinx.coroutines.flow.Flow

interface TodoRepository {
    fun observeBySession(sessionId: String): Flow<List<TodoItem>>
    suspend fun getBySessionOnce(sessionId: String): List<TodoItem>
    suspend fun deleteBySession(sessionId: String)
    suspend fun upsertAll(items: List<TodoItem>)
}
