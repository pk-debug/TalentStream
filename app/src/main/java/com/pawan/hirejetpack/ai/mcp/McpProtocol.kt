package com.pawan.hirejetpack.ai.mcp

import org.json.JSONObject

/**
 * One JSON-RPC request sent to an MCP server.
 *
 * This file's protocol models support MCP lifecycle methods such as
 * `initialize`, `tools/list`, and `tools/call`.
 *
 * @property id Request identifier echoed in the response.
 * @property method MCP method name, such as `tools/list`.
 * @property params JSON object containing optional method arguments.
 * @property jsonrpc JSON-RPC protocol version.
 */
data class McpJsonRpcRequest(
    val id: String,
    val method: String,
    val params: JSONObject = JSONObject(),
    val jsonrpc: String = "2.0"
)

/**
 * Error details returned when an MCP request cannot be handled.
 *
 * @property code Numeric JSON-RPC error code.
 * @property message Human-readable explanation.
 */
data class McpError(
    val code: Int,
    val message: String
)

/**
 * Result or error paired with the ID of an MCP request.
 *
 * @property id Identifier of the request this response answers.
 * @property result Successful response payload, when present.
 * @property error Error details, when the request failed.
 * @property jsonrpc JSON-RPC protocol version.
 */
data class McpJsonRpcResponse(
    val id: String,
    val result: JSONObject? = null,
    val error: McpError? = null,
    val jsonrpc: String = "2.0"
)

/**
 * Description of an MCP tool that a client can discover and call.
 *
 * @property name Tool identifier used in calls.
 * @property description Plain-language summary of the tool.
 * @property inputSchema JSON schema describing accepted arguments.
 */
data class McpToolDefinition(
    val name: String,
    val description: String,
    val inputSchema: JSONObject
)

/**
 * Text returned by an MCP tool call.
 *
 * @property text Tool output or error description.
 * @property isError Whether the tool reported that execution failed.
 */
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
    /**
     * Sends one request and waits for its response.
     *
     * @param request JSON-RPC request to send.
     * @return The server's response for that request.
     */
    suspend fun send(request: McpJsonRpcRequest): McpJsonRpcResponse
}
