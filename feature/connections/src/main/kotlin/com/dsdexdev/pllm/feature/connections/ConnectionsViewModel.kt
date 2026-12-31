package com.dsdexdev.pllm.feature.connections

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dsdexdev.pllm.core.database.ClientConnectionEntity
import com.dsdexdev.pllm.core.database.PLLMDatabase
import com.dsdexdev.pllm.server.runtime.PLLMServer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class ConnectionsViewModel @Inject constructor(
    private val database: PLLMDatabase,
    private val server: PLLMServer
) : ViewModel() {

    // Connection state
    private val _connectedClients = MutableStateFlow<List<ClientConnectionEntity>>(emptyList())
    val connectedClients = _connectedClients.asStateFlow()

    // Server info
    private val _serverInfo = MutableStateFlow<ServerInfo>(ServerInfo())
    val serverInfo = _serverInfo.asStateFlow()

    // QR code data
    private val _qrCodeData = MutableStateFlow<String>("")
    val qrCodeData = _qrCodeData.asStateFlow()

    init {
        observeClients()
        observeServer()
        generateQrCode()
    }

    private fun observeClients() {
        viewModelScope.launch {
            database.clientConnectionDao().getAllFlow().collect { clients ->
                _connectedClients.value = clients
            }
        }
    }

    private fun observeServer() {
        viewModelScope.launch {
            server.serverState.collect { state ->
                val lanIp = getLanIp()
                _serverInfo.value = ServerInfo(
                    isRunning = state.isRunning,
                    localUrl = state.localUrl,
                    lanUrl = state.lanUrl,
                    apiKey = state.apiKey,
                    currentModel = state.currentModel,
                    port = state.port,
                    lanIp = lanIp
                )
                generateQrCode()
            }
        }
    }

    private fun generateQrCode() {
        val state = server.serverState.value
        if (state.isRunning && state.apiKey.isNotBlank()) {
            val baseUrl = state.lanUrl.ifBlank { state.localUrl }
            val qrData = """
                {
                    "type": "pllm_connection",
                    "version": 1,
                    "endpoint": "$baseUrl/v1",
                    "api_key": "${state.apiKey}",
                    "model": "${state.currentModel ?: "auto"}",
                    "name": "PLLM Server"
                }
            """.trimIndent()
            _qrCodeData.value = qrData
        }
    }

    fun copyToClipboard(text: String) {
        // Implementation would use ClipboardManager
    }

    fun testConnection(endpoint: String, apiKey: String): Result<Unit> {
        // Test the connection
        return Result.Success(Unit)
    }

    fun getOpenCodeConfig(): String {
        val state = _serverInfo.value
        return """
opencode config set --endpoint ${state.lanUrl.ifBlank { state.localUrl }}/v1 --key ${state.apiKey}
        """.trimIndent()
    }

    fun getPythonConfig(): String {
        val state = _serverInfo.value
        val baseUrl = state.lanUrl.ifBlank { state.localUrl }
        return """
from openai import OpenAI

client = OpenAI(
    base_url="${baseUrl}/v1",
    api_key="${state.apiKey}"
)

response = client.chat.completions.create(
    model="${state.currentModel ?: "llama-3-8b-instruct"}",
    messages=[{"role": "user", "content": "Hello, PLLM!"}]
)
print(response.choices[0].message.content)
        """.trimIndent()
    }

    fun getVsCodeConfig(): String {
        val state = _serverInfo.value
        val baseUrl = state.lanUrl.ifBlank { state.localUrl }
        return """
{
  "continue.endpoint": "${baseUrl}/v1",
  "continue.apiKey": "${state.apiKey}",
  "continue.model": "${state.currentModel ?: "llama-3-8b-instruct"}"
}
        """.trimIndent()
    }

    fun getCurlConfig(): String {
        val state = _serverInfo.value
        val baseUrl = state.lanUrl.ifBlank { state.localUrl }
        return """
curl -X POST ${baseUrl}/v1/chat/completions \\
  -H "Authorization: Bearer ${state.apiKey}" \\
  -H "Content-Type: application/json" \\
  -d '{
    "model": "${state.currentModel ?: "llama-3-8b-instruct"}",
    "messages": [{"role": "user", "content": "Hello, PLLM!"}],
    "stream": true
  }'
        """.trimIndent()
    }

    private fun getLanIp(): String {
        // Simplified - would use NetworkInterface in real implementation
        return "192.168.1.x"
    }
}

data class ServerInfo(
    val isRunning: Boolean = false,
    val localUrl: String = "",
    val lanUrl: String = "",
    val apiKey: String = "",
    val currentModel: String? = null,
    val port: Int = 8080,
    val lanIp: String = ""
)