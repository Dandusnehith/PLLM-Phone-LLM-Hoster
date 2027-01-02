package com.dsdexdev.pllm.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * PLLM Room Database
 */
@Database(
    entities = [
        ModelEntity::class,
        ConversationEntity::class,
        MessageEntity::class,
        ServerConfigEntity::class,
        ClientConnectionEntity::class,
        BenchmarkEntity::class,
        DownloadHistoryEntity::class,
        AutomationRuleEntity::class,
        ActivityLogEntity::class,
        UserPreferencesEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class PLLMDatabase : RoomDatabase() {
    abstract fun modelDao(): ModelDao
    abstract fun conversationDao(): ConversationDao
    abstract fun messageDao(): MessageDao
    abstract fun serverConfigDao(): ServerConfigDao
    abstract fun clientConnectionDao(): ClientConnectionDao
    abstract fun benchmarkDao(): BenchmarkDao
    abstract fun downloadHistoryDao(): DownloadHistoryDao
    abstract fun automationRuleDao(): AutomationRuleDao
    abstract fun activityLogDao(): ActivityLogDao
    abstract fun userPreferencesDao(): UserPreferencesDao

    companion object {
        @Volatile
        private var INSTANCE: PLLMDatabase? = null

        fun getInstance(context: Context): PLLMDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    PLLMDatabase::class.java,
                    "pllm_database"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }

        // Migration example for future versions
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Future migrations will go here
            }
        }
    }
}

/**
 * Database repository for common operations
 */
class DatabaseRepository(private val database: PLLMDatabase) {

    // Model operations
    val models = database.modelDao().getAllFlow()
    val downloadedModels = database.modelDao().getDownloadedFlow()
    val favoriteModels = database.modelDao().getFavoritesFlow()

    suspend fun getModel(id: String) = database.modelDao().getById(id)
    suspend fun insertModel(model: ModelEntity) = database.modelDao().insert(model)
    suspend fun updateModel(model: ModelEntity) = database.modelDao().update(model)
    suspend fun deleteModel(id: String) = database.modelDao().deleteById(id)
    suspend fun markModelDownloaded(id: String, path: String) = database.modelDao().markDownloaded(id, path, System.currentTimeMillis())
    suspend fun setModelFavorite(id: String, favorite: Boolean) = database.modelDao().setFavorite(id, favorite)
    suspend fun searchModels(query: String) = database.modelDao().search("%$query%")

    // Conversation operations
    val conversations = database.conversationDao().getAllFlow()

    suspend fun getConversation(id: String) = database.conversationDao().getById(id)
    suspend fun insertConversation(conversation: ConversationEntity) = database.conversationDao().insert(conversation)
    suspend fun updateConversation(conversation: ConversationEntity) = database.conversationDao().update(conversation)
    suspend fun deleteConversation(id: String) = database.conversationDao().deleteById(id)
    suspend fun updateConversationTitle(id: String, title: String) = database.conversationDao().updateTitle(id, title, System.currentTimeMillis())

    // Message operations
    suspend fun getMessages(conversationId: String) = database.messageDao().getByConversationId(conversationId)
    val messagesFlow: (String) -> kotlinx.coroutines.flow.Flow<List<MessageEntity>> = { conversationId ->
        database.messageDao().getByConversationIdFlow(conversationId)
    }
    suspend fun insertMessage(message: MessageEntity) = database.messageDao().insert(message)
    suspend fun insertMessages(messages: List<MessageEntity>) = database.messageDao().insertAll(messages)
    suspend fun deleteMessages(conversationId: String) = database.messageDao().deleteByConversationId(conversationId)

    // Server config
    val serverConfig = database.serverConfigDao().getConfigFlow()
    suspend fun getServerConfig() = database.serverConfigDao().getConfig()
    suspend fun updateServerConfig(config: ServerConfigEntity) = database.serverConfigDao().update(config)
    suspend fun updateApiKey(apiKey: String) = database.serverConfigDao().updateApiKey(apiKey, System.currentTimeMillis())

    // Client connections
    val clientConnections = database.clientConnectionDao().getAllFlow()
    val activeConnections = database.clientConnectionDao().getActiveFlow()

    suspend fun insertConnection(connection: ClientConnectionEntity) = database.clientConnectionDao().insert(connection)
    suspend fun updateConnection(connection: ClientConnectionEntity) = database.clientConnectionDao().update(connection)
    suspend fun recordClientRequest(id: String, success: Boolean) = database.clientConnectionDao().recordRequest(id, System.currentTimeMillis(), if (success) 1 else 0)

    // Benchmarks
    val benchmarks = database.benchmarkDao().getAllFlow()

    suspend fun insertBenchmark(benchmark: BenchmarkEntity) = database.benchmarkDao().insert(benchmark)
    suspend fun getBenchmarksForModel(modelId: String) = database.benchmarkDao().getByModelId(modelId)
    suspend fun getRecentBenchmarks(limit: Int = 50) = database.benchmarkDao().getRecent(limit)

    // Download history
    val downloadHistory = database.downloadHistoryDao().getAllFlow()

    suspend fun insertDownloadHistory(history: DownloadHistoryEntity) = database.downloadHistoryDao().insert(history)
    suspend fun updateDownloadHistory(history: DownloadHistoryEntity) = database.downloadHistoryDao().update(history)
    suspend fun getDownloadHistoryForModel(modelId: String) = database.downloadHistoryDao().getByModelId(modelId)

    // Automation rules
    val automationRules = database.automationRuleDao().getAllFlow()
    val enabledRules = database.automationRuleDao().getEnabledFlow()

    suspend fun insertAutomationRule(rule: AutomationRuleEntity) = database.automationRuleDao().insert(rule)
    suspend fun updateAutomationRule(rule: AutomationRuleEntity) = database.automationRuleDao().update(rule)
    suspend fun deleteAutomationRule(rule: AutomationRuleEntity) = database.automationRuleDao().delete(rule)
    suspend fun setAutomationEnabled(id: String, enabled: Boolean) = database.automationRuleDao().setEnabled(id, enabled)

    // Activity log
    val recentActivity = database.activityLogDao().getRecentFlow(100)

    suspend fun logActivity(log: ActivityLogEntity) = database.activityLogDao().insert(log)
    suspend fun logActivities(logs: List<ActivityLogEntity>) = database.activityLogDao().insertAll(logs)
    suspend fun getRecentActivity(limit: Int = 100) = database.activityLogDao().getRecent(limit)

    // User preferences
    suspend fun getPreference(key: String) = database.userPreferencesDao().getValue(key)
    suspend fun setPreference(key: String, value: String) = database.userPreferencesDao().insert(UserPreferencesEntity(key, value))
    suspend fun deletePreference(key: String) = database.userPreferencesDao().deleteByKey(key)
}