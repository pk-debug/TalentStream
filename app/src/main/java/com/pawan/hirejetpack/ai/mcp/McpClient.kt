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
    /**
     * Passes the request directly to the server without using a network.
     *
     * @param request JSON-RPC request to handle.
     * @return Response produced by the in-process server.
     */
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

    /**
     * Negotiates a session with the server and returns its advertised name.
     *
     * The client remembers successful initialization so later requests do
     * not repeat the handshake.
     *
     * @return Server name, or a default name if the response omits it.
     * @throws IllegalStateException if the server responds with an MCP error.
     */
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

    /**
     * Requests the server's available tools, initializing the session if needed.
     *
     * @return Tool definitions, including each tool's input schema.
     * @throws IllegalStateException if the server returns a protocol error.
     */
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

    /**
     * Calls one named tool and combines its returned text blocks.
     *
     * Protocol errors and empty responses are returned as error results rather
     * than thrown exceptions.
     *
     * @param name Name of the tool to invoke.
     * @param arguments Values supplied to the tool, if any.
     * @return Text output and the tool's error flag.
     */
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
