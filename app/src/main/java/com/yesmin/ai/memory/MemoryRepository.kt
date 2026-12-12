package com.yesmin.ai.memory

import com.yesmin.ai.settings.SecureSettingsRepository
import kotlinx.coroutines.flow.Flow

class MemoryRepository(
    private val dao: MemoryDao,
    private val settings: SecureSettingsRepository
) {
    val memories: Flow<List<MemoryEntity>> = dao.observeAll()

    fun isMemoryEnabled(): Boolean = settings.isMemoryEnabled()

    fun setMemoryEnabled(enabled: Boolean) {
        settings.setMemoryEnabled(enabled)
    }

    suspend fun getActiveMemories(): List<MemoryEntity> =
        if (isMemoryEnabled()) dao.getRecent() else emptyList()

    suspend fun saveFact(category: String, content: String) {
        if (!isMemoryEnabled() || content.isBlank()) return
        dao.insert(MemoryEntity(category = category, content = content.trim()))
    }

    suspend fun deleteMemory(id: Long) = dao.deleteById(id)

    suspend fun clearAll() = dao.clearAll()
}
