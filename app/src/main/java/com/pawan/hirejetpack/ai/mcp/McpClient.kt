package com.pawan.hirejetpack.ai.mcp

import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicInteger

/**
 * [InProcessMcpTransport] — routes MCP JSON-RPC 2.0 requests directly to
 * [TalentStreamMcpServer] without network serialization overhead.
 */
class InProcessMcpTransport(
    private val server: TalentStreamMcpServer
) : McpTransport {
    override suspend fun send(request: McpJsonRpcRequest): McpJsonRpcResponse {
        return server.handleRequest(request)
    }
}

/**
 * [McpClient] — Model Context Protocol client used by [com.pawan.hirejetpack.ai.agent.AgentOrchestrator]
 * to initialize a session, discover available tools (`tools/list`), and execute tool calls (`tools/call`).
 */
class McpClient(
    private val transport: McpTransport
) {
    private val idCounter = AtomicInteger(1)
    private var initialized = false

    suspend fun initialize(): String {
        val response = transport.send(
            McpJsonRpcRequest(
                id = idCounter.getAndIncrement().toString(),
                method = "initialize",
                params = JSONObject().apply {
                    put("protocolVersion", "2025-03-26")
                    put("clientInfo", JSONObject().put("name", "TalentStream-Android").put("version", "1.0"))
                }
            )
        )
        if (response.error != null) {
            throw IllegalStateException("MCP initialize failed: ${response.error.message}")
        }
        initialized = true
        val serverInfo = response.result?.optJSONObject("serverInfo")
        return serverInfo?.optString("name", "mcp-server") ?: "mcp-server"
    }

    suspend fun listTools(): List<McpToolDefinition> {
        if (!initialized) initialize()
        val response = transport.send(
            McpJsonRpcRequest(
                id = idCounter.getAndIncrement().toString(),
                method = "tools/list"
            )
        )
        if (response.error != null) {
            throw IllegalStateException("MCP tools/list failed: ${response.error.message}")
        }
        val toolsArray = response.result?.optJSONArray("tools") ?: JSONArray()
        val result = mutableListOf<McpToolDefinition>()
        for (i in 0 until toolsArray.length()) {
            val obj = toolsArray.getJSONObject(i)
            result.add(
                McpToolDefinition(
                    name = obj.optString("name"),
                    description = obj.optString("description"),
                    inputSchema = obj.optJSONObject("inputSchema") ?: JSONObject()
                )
            )
        }
        return result
    }

    suspend fun callTool(name: String, arguments: Map<String, Any?> = emptyMap()): McpToolResult {
        if (!initialized) initialize()
        val argsJson = JSONObject()
        arguments.forEach { (k, v) -> argsJson.put(k, v) }

        val response = transport.send(
            McpJsonRpcRequest(
                id = idCounter.getAndIncrement().toString(),
                method = "tools/call",
                params = JSONObject().apply {
                    put("name", name)
                    put("arguments", argsJson)
                }
            )
        )
        if (response.error != null) {
            return McpToolResult(text = response.error.message, isError = true)
        }
        val resultObj = response.result ?: return McpToolResult(text = "Empty MCP result", isError = true)
        val isError = resultObj.optBoolean("isError", false)
        val contentArr = resultObj.optJSONArray("content") ?: JSONArray()
        val text = buildString {
            for (i in 0 until contentArr.length()) {
                if (i > 0) append("\n")
                append(contentArr.getJSONObject(i).optString("text"))
            }
        }
        return McpToolResult(text = text, isError = isError)
    }
}
