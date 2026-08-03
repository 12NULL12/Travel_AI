package com.travel.flight.config;

import com.travel.flight.FlightTicketService;
import io.agentscope.core.tool.mcp.McpClientBuilder;
import io.agentscope.core.tool.mcp.McpClientWrapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Configuration
public class FlightTicketConfig {

    private static final Logger log = LoggerFactory.getLogger(FlightTicketConfig.class);

    @Bean(destroyMethod = "close")
    public FlightTicketService flightTicketService(
            @Value("${travel.flight.mcp-enabled:true}") boolean mcpEnabled,
            @Value("${travel.flight.api-key:}") String apiKey,
            @Value("${travel.flight.mcp-initialization-timeout:120s}") Duration initializationTimeout) {
        if (!mcpEnabled) {
            log.warn("飞常准 MCP 已禁用，航班查询功能不可用");
            return FlightTicketService.unavailable("飞常准 MCP 已禁用");
        }
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("未配置 VARIFLIGHT_API_KEY，航班查询功能不可用");
            return FlightTicketService.unavailable("未配置飞常准 API Key");
        }
        try {
            boolean windows = System.getProperty("os.name").toLowerCase().contains("win");
            McpClientBuilder builder = McpClientBuilder.create("variflight-mcp")
                    .stdioTransport(
                            windows ? "cmd.exe" : "npx",
                            windows
                                    ? List.of("/c", "npx.cmd", "-y", "@variflight-ai/variflight-mcp@1.0.3")
                                    : List.of("-y", "@variflight-ai/variflight-mcp@1.0.3"),
                            Map.of("VARIFLIGHT_API_KEY", apiKey.trim()))
                    .initializationTimeout(initializationTimeout);
            McpClientWrapper client = builder.buildAsync().block();
            if (client == null) {
                throw new IllegalStateException("飞常准 MCP 客户端初始化结果为空");
            }
            client.initialize().block();
            log.info("飞常准 MCP 客户端初始化成功 (tools={})", client.listTools().block());
            return new FlightTicketService(client);
        } catch (Exception e) {
            log.error("飞常准 MCP 初始化失败，航班查询功能不可用", e);
            return FlightTicketService.unavailable("飞常准 MCP 初始化失败：" + e.getMessage());
        }
    }
}
