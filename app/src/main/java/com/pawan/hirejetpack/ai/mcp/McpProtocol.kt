package com.pawan.hirejetpack.ai.mcp

import org.json.JSONObject

/**
 * MCP (Model Context Protocol) JSON-RPC 2.0 wire & domain models.
 *
 * Implements the standard MCP lifecycle & capability primitives:
 * - `initialize` (capability negotiation)
 * - `tools/list` (dynamic tool discovery with JSON Schema)
 * - `tools/call` (structured tool invocation)
 * - `resources/list` & `resources/read` (read-only context resources)
 */
data class McpJsonRpcRequest(
    val id: String,
    val method: String,
    val params: JSONObject = JSONObject(),
    val jsonrpc: String = "2.0"
)

data class McpError(
    val code: Int,
    val message: String
)

data class McpJsonRpcResponse(
    val id: String,
    val result: JSONObject? = null,
    val error: McpError? = null,
    val jsonrpc: String = "2.0"
)

data class McpToolDefinition(
    val name: String,
    val description: String,
    val inputSchema: JSONObject
)

data class McpToolResult(
    val text: String,
    val isError: Boolean = false
)

/**
 * [McpTransport] — transport abstraction for MCP JSON-RPC messages.
 * Can be backed by an in-process Android server ([InProcessMcpTransport])
 * or a remote HTTP/SSE MCP server.
 */
interface McpTransport {
    suspend fun send(request: McpJsonRpcRequest): McpJsonRpcResponse
}
