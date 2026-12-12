package com.studywithbobby;

import io.modelcontextprotocol.server.McpSyncServer;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/mcp")
@CrossOrigin(origins = "http://localhost:5173")
public class McpController {

    private final SyncMcpToolCallbackProvider mcpTools;
    private final McpSyncServer mcpServer;

    public McpController(SyncMcpToolCallbackProvider mcpTools, McpSyncServer mcpServer) {
        this.mcpTools = mcpTools;
        this.mcpServer = mcpServer;
    }

    @GetMapping("/tools")
    public List<String> tools() {
        return Arrays.stream(mcpTools.getToolCallbacks())
                .map(tool -> tool.getToolDefinition().name())
                .toList();
    }

    @GetMapping("/server")
    public List<String> server() {
        return Stream.of(
                mcpServer.listTools().stream().map(tool -> "tool " + tool.name()),
                mcpServer.listResourceTemplates().stream().map(resource -> "resource " + resource.uriTemplate()),
                mcpServer.listPrompts().stream().map(prompt -> "prompt " + prompt.name()))
                .flatMap(names -> names)
                .toList();
    }
}
