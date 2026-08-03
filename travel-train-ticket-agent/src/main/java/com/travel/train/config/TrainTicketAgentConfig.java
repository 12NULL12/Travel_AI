package com.travel.train.config;

import com.travel.train.TrainTicketService;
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
public class TrainTicketAgentConfig {

    private static final Logger log = LoggerFactory.getLogger(TrainTicketAgentConfig.class);

    @Bean(destroyMethod = "close")
    public TrainTicketService trainTicketService(
            @Value("${travel.train.mcp-enabled:true}") boolean mcpEnabled,
            @Value("${travel.train.mcp-initialization-timeout:120s}") Duration initializationTimeout) {
        if (!mcpEnabled) {
            throw new IllegalStateException("12306-mcp 查询服务已禁用，无法查询真实铁路票务数据");
        }
        try {
            boolean windows = System.getProperty("os.name").toLowerCase().contains("win");
            McpClientBuilder builder = McpClientBuilder.create("12306-mcp")
                    .stdioTransport(
                            windows ? "cmd.exe" : "npx",
                            windows
                                    ? List.of("/c", "npx.cmd", "-y", "12306-mcp")
                                    : List.of("-y", "12306-mcp"),
                            Map.of())
                    .initializationTimeout(initializationTimeout);
            McpClientWrapper client = builder.buildAsync().block();
            if (client == null) {
                throw new IllegalStateException("12306-mcp 客户端初始化结果为空");
            }
            client.initialize().block();
            log.info("12306-mcp 社区查询客户端初始化成功 (tools={})", client.listTools().block());
            return new TrainTicketService(client);
        } catch (Exception e) {
            throw new IllegalStateException("12306-mcp 社区查询服务初始化失败，无法查询真实铁路票务数据", e);
        }
    }
}
