package com.travel.route.config;

import com.travel.commons.Prompts;
import com.travel.commons.TravelConstants;
import com.travel.commons.model.ModelFactory;
import com.travel.core.ExpertAgent;
import com.travel.route.expert.RouteExpertAgent;
import com.travel.route.mcp.AmapMcpClient;
import io.agentscope.core.ReActAgent;
import io.agentscope.core.tool.Toolkit;
import io.agentscope.core.tool.mcp.McpClientBuilder;
import io.agentscope.core.tool.mcp.McpClientWrapper;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RouteAgentConfig {

    private static final Logger log = LoggerFactory.getLogger(RouteAgentConfig.class);

    @Bean(destroyMethod = "close")
    public AmapMcpClient amapMcpClient(
            @Value("${amap.api-key:}") String amapKey,
            @Value("${amap.mcp-transport:http}") String configuredTransport,
            @Value("${amap.mcp-initialization-timeout:120s}") Duration initializationTimeout) {
        String transport = normalizeTransport(configuredTransport);
        if (amapKey == null || amapKey.isBlank()) {
            log.warn("未配置 amap.api-key，高德地图 MCP 不可用");
            return AmapMcpClient.unavailable(transport, "未配置高德地图 API Key");
        }

        McpClientWrapper client = null;
        try {
            McpClientBuilder builder = McpClientBuilder.create("amap")
                    .initializationTimeout(initializationTimeout);
            configureTransport(builder, transport, amapKey.trim());
            client = builder.buildAsync().block();
            if (client == null) {
                throw new IllegalStateException("高德地图 MCP 客户端初始化结果为空");
            }
            client.initialize().block();
            log.info("高德地图 MCP 应用级客户端初始化成功 (transport={}, tools={})",
                    transport, client.listTools().block());
            return AmapMcpClient.available(client, transport);
        } catch (Exception e) {
            if (client != null) {
                client.close();
            }
            log.error("高德地图 MCP 初始化失败，路线规划智能体将以无地图工具模式运行", e);
            return AmapMcpClient.unavailable(transport, "高德地图 MCP 初始化失败：" + e.getMessage());
        }
    }

    @Bean
    public ExpertAgent routeExpertAgent(
            @Value("${agentscope.dashscope.api-key}") String apiKey,
            @Value("${travel.model.name:qwen-plus}") String modelName,
            AmapMcpClient amapMcpClient) {
        return new RouteExpertAgent(this, apiKey, modelName, amapMcpClient);
    }

    public ReActAgent createRouteAgent(
            String apiKey,
            String modelName,
            AmapMcpClient amapMcpClient) {
        Toolkit toolkit = new Toolkit();
        amapMcpClient.registerTools(toolkit);
        return ReActAgent.builder()
                .name(TravelConstants.ROUTE_PLANNER)
                .sysPrompt(Prompts.agent(TravelConstants.ROUTE_PLANNER))
                .model(ModelFactory.build(apiKey, modelName))
                .toolkit(toolkit)
                .maxIters(15)
                .build();
    }

    private static String normalizeTransport(String transport) {
        String normalized = transport == null ? "http" : transport.trim().toLowerCase();
        if (!"stdio".equals(normalized) && !"http".equals(normalized)) {
            throw new IllegalArgumentException(
                    "amap.mcp-transport 只支持 stdio 或 http，当前值：" + transport);
        }
        return normalized;
    }

    private static void configureTransport(
            McpClientBuilder builder,
            String transport,
            String amapKey) {
        if ("stdio".equals(transport)) {
            boolean windows = System.getProperty("os.name").toLowerCase().contains("win");
            builder.stdioTransport(
                    windows ? "cmd.exe" : "npx",
                    windows
                            ? List.of("/c", "npx.cmd", "-y", "@amap/amap-maps-mcp-server")
                            : List.of("-y", "@amap/amap-maps-mcp-server"),
                    Map.of("AMAP_MAPS_API_KEY", amapKey));
            return;
        }
        builder.streamableHttpTransport(TravelConstants.AMAP_MCP_HTTP_URL + amapKey)
                .header("Accept", "application/json, text/event-stream");
    }
}
