package com.travel.route.mcp;

import io.agentscope.core.tool.Toolkit;
import io.agentscope.core.tool.mcp.McpClientWrapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AmapMcpClient implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(AmapMcpClient.class);

    private final McpClientWrapper client;
    private final String transport;
    private final String unavailableReason;

    private AmapMcpClient(
            McpClientWrapper client,
            String transport,
            String unavailableReason) {
        this.client = client;
        this.transport = transport;
        this.unavailableReason = unavailableReason;
    }

    public static AmapMcpClient available(McpClientWrapper client, String transport) {
        return new AmapMcpClient(client, transport, "");
    }

    public static AmapMcpClient unavailable(String transport, String reason) {
        return new AmapMcpClient(null, transport, reason);
    }

    public void registerTools(Toolkit toolkit) {
        if (client == null) {
            log.warn("高德地图 MCP 不可用，路线规划智能体以无地图工具模式运行：{}", unavailableReason);
            return;
        }
        toolkit.registerMcpClient(client).block();
        log.debug("已向路线规划智能体注册高德地图 MCP 工具 (transport={}, tools={})",
                transport, toolkit.getToolNames());
    }

    public String transport() {
        return transport;
    }

    @Override
    public void close() {
        if (client != null) {
            client.close();
            log.info("高德地图 MCP 客户端已关闭 (transport={})", transport);
        }
    }
}
