package com.dsdexdev.pllm.core.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Objects for PLLM Database
 */

@Dao
interface ModelDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(model: ModelEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(models: List<ModelEntity>)

    @Update
    suspend fun update(model: ModelEntity): Int

    @Delete
    suspend fun delete(model: ModelEntity): Int

    @Query("DELETE FROM models WHERE id = :id")
    suspend fun deleteById(id: String): Int

    @Query("SELECT * FROM models WHERE id = :id")
    suspend fun getById(id: String): ModelEntity?

    @Query("SELECT * FROM models WHERE id = :id")
    fun getByIdFlow(id: String): Flow<ModelEntity?>

    @Query("SELECT * FROM models ORDER BY dateAdded DESC")
    suspend fun getAll(): List<ModelEntity>

    @Query("SELECT * FROM models ORDER BY dateAdded DESC")
    fun getAllFlow(): Flow<List<ModelEntity>>

    @Query("SELECT * FROM models WHERE isDownloaded = 1 ORDER BY lastUsed DESC")
    suspend fun getDownloaded(): List<ModelEntity>

    @Query("SELECT * FROM models WHERE isDownloaded = 1 ORDER BY lastUsed DESC")
    fun getDownloadedFlow(): Flow<List<ModelEntity>>

    @Query("SELECT * FROM models WHERE isFavorite = 1 ORDER BY dateAdded DESC")
    suspend fun getFavorites(): List<ModelEntity>

    @Query("SELECT * FROM models WHERE isFavorite = 1 ORDER BY dateAdded DESC")
    fun getFavoritesFlow(): Flow<List<ModelEntity>>

    @Query("SELECT * FROM models WHERE architecture = :architecture ORDER BY dateAdded DESC")
    suspend fun getByArchitecture(architecture: String): List<ModelEntity>

    @Query("SELECT * FROM models WHERE author = :author ORDER BY dateAdded DESC")
    suspend fun getByAuthor(author: String): List<ModelEntity>

    @Query("SELECT * FROM models WHERE name LIKE :query OR author LIKE :query OR tags LIKE :query ORDER BY dateAdded DESC")
    suspend fun search(query: String): List<ModelEntity>

    @Query("SELECT * FROM models WHERE downloadStatus = :status")
    suspend fun getByDownloadStatus(status: String): List<ModelEntity>

    @Query("UPDATE models SET downloadProgress = :progress, downloadStatus = :status WHERE id = :id")
    suspend fun updateDownloadProgress(id: String, progress: Float, status: String): Int

    @Query("UPDATE models SET isDownloaded = 1, localPath = :path, downloadStatus = 'COMPLETED', downloadProgress = 1.0, lastUsed = :now WHERE id = :id")
    suspend fun markDownloaded(id: String, path: String, now: Long): Int

    @Query("UPDATE models SET isLoaded = 1, lastUsed = :now WHERE id = :id")
    suspend fun markLoaded(id: String, now: Long): Int

    @Query("UPDATE models SET isLoaded = 0 WHERE isLoaded = 1")
    suspend fun unloadAll(): Int

    @Query("UPDATE models SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean): Int

    @Query("DELETE FROM models WHERE isDownloaded = 0 AND downloadStatus = 'FAILED'")
    suspend fun deleteFailedDownloads(): Int

    @Query("SELECT COUNT(*) FROM models WHERE isDownloaded = 1")
    suspend fun getDownloadedCount(): Int

    @Query("SELECT SUM(fileSize) FROM models WHERE isDownloaded = 1")
    suspend fun getTotalDownloadedSize(): Long?
}

@Dao
interface ConversationDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(conversation: ConversationEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(conversations: List<ConversationEntity>)

    @Update
    suspend fun update(conversation: ConversationEntity): Int

    @Delete
    suspend fun delete(conversation: ConversationEntity): Int

    @Query("DELETE FROM conversations WHERE id = :id")
    suspend fun deleteById(id: String): Int

    @Query("SELECT * FROM conversations WHERE id = :id")
    suspend fun getById(id: String): ConversationEntity?

    @Query("SELECT * FROM conversations WHERE id = :id")
    fun getByIdFlow(id: String): Flow<ConversationEntity?>

    @Query("SELECT * FROM conversations ORDER BY updatedAt DESC")
    suspend fun getAll(): List<ConversationEntity>

    @Query("SELECT * FROM conversations ORDER BY updatedAt DESC")
    fun getAllFlow(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE modelId = :modelId ORDER BY updatedAt DESC")
    suspend fun getByModelId(modelId: String): List<ConversationEntity>

    @Query("SELECT * FROM conversations WHERE isPinned = 1 ORDER BY updatedAt DESC")
    suspend fun getPinned(): List<ConversationEntity>

    @Query("UPDATE conversations SET title = :title, updatedAt = :now WHERE id = :id")
    suspend fun updateTitle(id: String, title: String, now: Long): Int

    @Query("UPDATE conversations SET isPinned = :pinned, updatedAt = :now WHERE id = :id")
    suspend fun setPinned(id: String, pinned: Boolean, now: Long): Int

    @Query("UPDATE conversations SET messageCount = :count, totalTokens = :tokens, updatedAt = :now WHERE id = :id")
    suspend fun updateStats(id: String, count: Int, tokens: Long, now: Long): Int
}

@Dao
interface MessageDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: MessageEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(messages: List<MessageEntity>)

    @Update
    suspend fun update(message: MessageEntity): Int

    @Delete
    suspend fun delete(message: MessageEntity): Int

    @Query("DELETE FROM messages WHERE id = :id")
    suspend fun deleteById(id: String): Int

    @Query("DELETE FROM messages WHERE conversationId = :conversationId")
    suspend fun deleteByConversationId(conversationId: String): Int

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY timestamp ASC")
    suspend fun getByConversationId(conversationId: String): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY timestamp ASC")
    fun getByConversationIdFlow(conversationId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE id = :id")
    suspend fun getById(id: String): MessageEntity?

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentByConversationId(conversationId: String, limit: Int): List<MessageEntity>
}

@Dao
interface ServerConfigDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(config: ServerConfigEntity): Long

    @Update
    suspend fun update(config: ServerConfigEntity): Int

    @Query("SELECT * FROM server_config WHERE id = 'default'")
    suspend fun getConfig(): ServerConfigEntity?

    @Query("SELECT * FROM server_config WHERE id = 'default'")
    fun getConfigFlow(): Flow<ServerConfigEntity?>

    @Query("UPDATE server_config SET apiKey = :apiKey, updatedAt = :now WHERE id = 'default'")
    suspend fun updateApiKey(apiKey: String, now: Long): Int

    @Query("UPDATE server_config SET port = :port, bindAddress = :bindAddress, updatedAt = :now WHERE id = 'default'")
    suspend fun updateNetworkConfig(port: Int, bindAddress: String, now: Long): Int
}

@Dao
interface ClientConnectionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(connection: ClientConnectionEntity): Long

    @Update
    suspend fun update(connection: ClientConnectionEntity): Int

    @Delete
    suspend fun delete(connection: ClientConnectionEntity): Int

    @Query("SELECT * FROM client_connections WHERE id = :id")
    suspend fun getById(id: String): ClientConnectionEntity?

    @Query("SELECT * FROM client_connections ORDER BY lastSeen DESC")
    suspend fun getAll(): List<ClientConnectionEntity>

    @Query("SELECT * FROM client_connections ORDER BY lastSeen DESC")
    fun getAllFlow(): Flow<List<ClientConnectionEntity>>

    @Query("SELECT * FROM client_connections WHERE isActive = 1 ORDER BY lastSeen DESC")
    suspend fun getActive(): List<ClientConnectionEntity>

    @Query("SELECT * FROM client_connections WHERE isActive = 1 ORDER BY lastSeen DESC")
    fun getActiveFlow(): Flow<List<ClientConnectionEntity>>

    @Query("SELECT * FROM client_connections WHERE clientId = :clientId")
    suspend fun getByClientId(clientId: String): ClientConnectionEntity?

    @Query("UPDATE client_connections SET lastSeen = :now, totalRequests = totalRequests + 1, successfulRequests = successfulRequests + :success WHERE id = :id")
    suspend fun recordRequest(id: String, now: Long, success: Int): Int

    @Query("UPDATE client_connections SET isActive = 0 WHERE lastSeen < :threshold")
    suspend fun markStaleInactive(threshold: Long): Int
}

@Dao
interface BenchmarkDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(benchmark: BenchmarkEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(benchmarks: List<BenchmarkEntity>)

    @Query("SELECT * FROM benchmarks WHERE modelId = :modelId ORDER BY timestamp DESC")
    suspend fun getByModelId(modelId: String): List<BenchmarkEntity>

    @Query("SELECT * FROM benchmarks WHERE modelId = :modelId ORDER BY timestamp DESC")
    fun getByModelIdFlow(modelId: String): Flow<List<BenchmarkEntity>>

    @Query("SELECT * FROM benchmarks WHERE benchmarkType = :type ORDER BY timestamp DESC")
    suspend fun getByType(type: String): List<BenchmarkEntity>

    @Query("SELECT * FROM benchmarks ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecent(limit: Int): List<BenchmarkEntity>

    @Query("SELECT * FROM benchmarks ORDER BY timestamp DESC")
    fun getAllFlow(): Flow<List<BenchmarkEntity>>
}

@Dao
interface DownloadHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(history: DownloadHistoryEntity): Long

    @Update
    suspend fun update(history: DownloadHistoryEntity): Int

    @Query("SELECT * FROM download_history WHERE modelId = :modelId ORDER BY startedAt DESC")
    suspend fun getByModelId(modelId: String): List<DownloadHistoryEntity>

    @Query("SELECT * FROM download_history ORDER BY startedAt DESC LIMIT :limit")
    suspend fun getRecent(limit: Int): List<DownloadHistoryEntity>

    @Query("SELECT * FROM download_history ORDER BY startedAt DESC")
    fun getAllFlow(): Flow<List<DownloadHistoryEntity>>
}

@Dao
interface AutomationRuleDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: AutomationRuleEntity): Long

    @Update
    suspend fun update(rule: AutomationRuleEntity): Int

    @Delete
    suspend fun delete(rule: AutomationRuleEntity): Int

    @Query("SELECT * FROM automation_rules WHERE id = :id")
    suspend fun getById(id: String): AutomationRuleEntity?

    @Query("SELECT * FROM automation_rules ORDER BY createdAt DESC")
    suspend fun getAll(): List<AutomationRuleEntity>

    @Query("SELECT * FROM automation_rules ORDER BY createdAt DESC")
    fun getAllFlow(): Flow<List<AutomationRuleEntity>>

    @Query("SELECT * FROM automation_rules WHERE isEnabled = 1 ORDER BY createdAt DESC")
    suspend fun getEnabled(): List<AutomationRuleEntity>

    @Query("SELECT * FROM automation_rules WHERE isEnabled = 1 ORDER BY createdAt DESC")
    fun getEnabledFlow(): Flow<List<AutomationRuleEntity>>

    @Query("UPDATE automation_rules SET lastTriggered = :now, triggerCount = triggerCount + 1 WHERE id = :id")
    suspend fun recordTrigger(id: String, now: Long): Int

    @Query("UPDATE automation_rules SET isEnabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: String, enabled: Boolean): Int
}

@Dao
interface ActivityLogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: ActivityLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<ActivityLogEntity>)

    @Query("SELECT * FROM activity_log ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecent(limit: Int): List<ActivityLogEntity>

    @Query("SELECT * FROM activity_log ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentFlow(limit: Int): Flow<List<ActivityLogEntity>>

    @Query("SELECT * FROM activity_log WHERE modelId = :modelId ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getByModelId(modelId: String, limit: Int): List<ActivityLogEntity>

    @Query("SELECT * FROM activity_log WHERE type = :type ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getByType(type: String, limit: Int): List<ActivityLogEntity>

    @Query("DELETE FROM activity_log WHERE timestamp < :threshold")
    suspend fun deleteOlderThan(threshold: Long): Int
}

@Dao
interface UserPreferencesDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(pref: UserPreferencesEntity): Long

    @Update
    suspend fun update(pref: UserPreferencesEntity): Int

    @Delete
    suspend fun delete(pref: UserPreferencesEntity): Int

    @Query("SELECT * FROM user_preferences WHERE key = :key")
    suspend fun get(key: String): UserPreferencesEntity?

    @Query("SELECT * FROM user_preferences")
    suspend fun getAll(): List<UserPreferencesEntity>

    @Query("SELECT value FROM user_preferences WHERE key = :key")
    suspend fun getValue(key: String): String?

    @Query("DELETE FROM user_preferences WHERE key = :key")
    suspend fun deleteByKey(key: String): Int
}