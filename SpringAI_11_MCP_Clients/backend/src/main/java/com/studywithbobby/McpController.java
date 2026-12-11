package com.studywithbobby;

import java.util.Arrays;
import java.util.List;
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

    public McpController(SyncMcpToolCallbackProvider mcpTools) {
        this.mcpTools = mcpTools;
    }

    @GetMapping("/tools")
    public List<String> tools() {
        return Arrays.stream(mcpTools.getToolCallbacks())
                .map(tool -> tool.getToolDefinition().name())
                .toList();
    }
}
