package com.nitinjugal.sutraveda.engine

import com.nitinjugal.sutraveda.model.LocalBridgeConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URI

data class BridgeHealthReport(
    val ollamaReachable: Boolean,
    val ollamaModels: List<String>,
    val chromaReachable: Boolean,
    val mcpReachable: Boolean,
    val summary: String
)

/**
 * Optional local-LAN HTTP bridge for users hosting Ollama (qwen2.5-vl / nomic-embed-text),
 * ChromaDB local disk server, or LibreJyotish MCP server on their own machine.
 * Zero cloud endpoints are ever contacted; all calls fail gracefully to on-device engines.
 */
object LocalLanBridgeClient {

    private fun isValidHttpUrl(raw: String): Boolean {
        return runCatching {
            val uri = URI(raw.trim())
            val scheme = uri.scheme?.lowercase()
            (scheme == "http" || scheme == "https") && !uri.host.isNullOrBlank()
        }.getOrDefault(false)
    }

    suspend fun probeHealth(config: LocalBridgeConfig): BridgeHealthReport = withContext(Dispatchers.IO) {
        val ollamaModels = mutableListOf<String>()
        var ollamaOk = false
        var chromaOk = false
        var mcpOk = false

        if (isValidHttpUrl(config.ollamaBaseUrl)) {
            runCatching {
                val base = config.ollamaBaseUrl.trimEnd('/')
                val body = httpGet("$base/api/tags", timeoutMs = 2200)
                if (body != null) {
                    ollamaOk = true
                    val arr = JSONObject(body).optJSONArray("models")
                    if (arr != null) {
                        for (i in 0 until arr.length().coerceAtMost(8)) {
                            ollamaModels.add(arr.getJSONObject(i).optString("name"))
                        }
                    }
                }
            }
        }

        if (isValidHttpUrl(config.chromaBaseUrl)) {
            runCatching {
                val base = config.chromaBaseUrl.trimEnd('/')
                chromaOk = httpGet("$base/api/v1/heartbeat", timeoutMs = 1800) != null
            }
        }

        if (isValidHttpUrl(config.mcpServerUrl)) {
            runCatching {
                val ping = JSONObject()
                    .put("jsonrpc", "2.0")
                    .put("id", 1)
                    .put("method", "tools/list")
                    .toString()
                mcpOk = httpPostJson(config.mcpServerUrl.trim(), ping, timeoutMs = 1800) != null
            }
        }

        val status = buildString {
            append("Ollama: ${if (ollamaOk) "Online (${ollamaModels.size} models)" else "Offline"}")
            append(" • Chroma: ${if (chromaOk) "Online" else "Offline"}")
            append(" • MCP: ${if (mcpOk) "Online" else "Local in-app"}")
        }
        BridgeHealthReport(ollamaOk, ollamaModels, chromaOk, mcpOk, status)
    }

    suspend fun fetchOllamaEmbedding(config: LocalBridgeConfig, text: String): FloatArray? =
        withContext(Dispatchers.IO) {
            if (!config.bridgeEnabled || !isValidHttpUrl(config.ollamaBaseUrl)) return@withContext null
            runCatching {
                val payload = JSONObject()
                    .put("model", config.ollamaEmbedModel.ifBlank { "nomic-embed-text" })
                    .put("prompt", text)
                    .toString()
                val resp = httpPostJson("${config.ollamaBaseUrl.trimEnd('/')}/api/embeddings", payload, 4000)
                    ?: return@withContext null
                val arr = JSONObject(resp).optJSONArray("embedding") ?: return@withContext null
                FloatArray(arr.length()) { i -> arr.getDouble(i).toFloat() }
            }.getOrNull()
        }

    suspend fun generateOllamaSynthesis(
        config: LocalBridgeConfig,
        systemPrompt: String,
        userPrompt: String
    ): String? = withContext(Dispatchers.IO) {
        if (!config.bridgeEnabled || !isValidHttpUrl(config.ollamaBaseUrl)) return@withContext null
        runCatching {
            val payload = JSONObject().apply {
                put("model", config.ollamaChatModel.ifBlank { "qwen2.5-vl:7b" })
                put("stream", false)
                put("messages", JSONArray().apply {
                    put(JSONObject().put("role", "system").put("content", systemPrompt))
                    put(JSONObject().put("role", "user").put("content", userPrompt))
                })
            }.toString()
            val resp = httpPostJson("${config.ollamaBaseUrl.trimEnd('/')}/api/chat", payload, 12000)
                ?: return@withContext null
            JSONObject(resp).optJSONObject("message")?.optString("content")?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    suspend fun callRemoteMcpTool(
        config: LocalBridgeConfig,
        requestJson: String
    ): String? = withContext(Dispatchers.IO) {
        if (!config.bridgeEnabled || !isValidHttpUrl(config.mcpServerUrl)) return@withContext null
        runCatching {
            httpPostJson(config.mcpServerUrl.trim(), requestJson, 4500)
        }.getOrNull()
    }

    private fun httpGet(urlStr: String, timeoutMs: Int): String? {
        val conn = (URI(urlStr).toURL().openConnection() as HttpURLConnection)
        return try {
            conn.requestMethod = "GET"
            conn.connectTimeout = timeoutMs
            conn.readTimeout = timeoutMs
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use(BufferedReader::readText)
            } else null
        } finally {
            conn.disconnect()
        }
    }

    private fun httpPostJson(urlStr: String, jsonBody: String, timeoutMs: Int): String? {
        val conn = (URI(urlStr).toURL().openConnection() as HttpURLConnection)
        return try {
            conn.requestMethod = "POST"
            conn.connectTimeout = timeoutMs
            conn.readTimeout = timeoutMs
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json")
            OutputStreamWriter(conn.outputStream).use { it.write(jsonBody) }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use(BufferedReader::readText)
            } else null
        } finally {
            conn.disconnect()
        }
    }
}
