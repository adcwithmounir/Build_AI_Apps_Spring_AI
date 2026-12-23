package com.studywithbobby;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.server.transport.DefaultServerTransportSecurityValidator;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.mcp.McpToolFilter;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.mcp.ToolContextToMcpMetaConverter;
import org.springframework.ai.mcp.customizer.McpServerCustomizer;
import org.springframework.ai.mcp.server.webmvc.transport.WebMvcStreamableServerTransportProvider;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class McpConfig {

    private static final Logger log = LoggerFactory.getLogger(McpConfig.class);

    private static final Set<String> READ_ONLY = Set.of("list_allowed_directories", "list_directory", "read_text_file");

    @Bean
    public ApplicationRunner logMcpTools(List<McpSyncClient> clients, SyncMcpToolCallbackProvider mcpTools) {
        return args -> {
            clients.forEach(client -> log.info("MCP server: {} {}",
                    client.getServerInfo().name(), client.getServerInfo().version()));
            for (ToolCallback tool : mcpTools.getToolCallbacks()) {
                log.info("MCP tool: {}", tool.getToolDefinition().name());
            }
        };
    }

    @Bean
    public McpToolFilter readOnlyTools() {
        return (connection, tool) -> READ_ONLY.contains(tool.name());
    }

    @Bean
    public ToolContextToMcpMetaConverter keepToolContextInTheApp() {
        return ToolContextToMcpMetaConverter.noOp();
    }

    @Bean
    public McpServerCustomizer<WebMvcStreamableServerTransportProvider.Builder> localOriginsOnly() {
        return builder -> builder.securityValidator(DefaultServerTransportSecurityValidator.builder()
                .allowedOrigin("http://localhost:5173")
                .build());
    }
}
