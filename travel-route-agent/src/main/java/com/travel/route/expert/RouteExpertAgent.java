package com.travel.route.expert;

import com.travel.commons.TravelConstants;
import com.travel.core.ExpertAgent;
import com.travel.core.ExpertEvent;
import com.travel.route.config.RouteAgentConfig;
import com.travel.route.mcp.AmapMcpClient;
import io.agentscope.core.ReActAgent;
import io.agentscope.core.agent.EventType;
import io.agentscope.core.agent.StreamOptions;
import io.agentscope.core.message.Msg;
import java.util.List;
import reactor.core.publisher.Flux;

public class RouteExpertAgent implements ExpertAgent {

    private final RouteAgentConfig config;
    private final String apiKey;
    private final String modelName;
    private final AmapMcpClient amapMcpClient;

    public RouteExpertAgent(
            RouteAgentConfig config,
            String apiKey,
            String modelName,
            AmapMcpClient amapMcpClient) {
        this.config = config;
        this.apiKey = apiKey;
        this.modelName = modelName;
        this.amapMcpClient = amapMcpClient;
    }

    @Override
    public String name() {
        return TravelConstants.ROUTE_PLANNER;
    }

    @Override
    public Flux<ExpertEvent> invoke(String task) {
        return Flux.defer(() -> {
            ReActAgent agent = config.createRouteAgent(apiKey, modelName, amapMcpClient);
            StringBuilder content = new StringBuilder();
            return agent.stream(
                            List.of(Msg.builder().textContent(task).build()),
                            StreamOptions.builder()
                                    .eventTypes(
                                            EventType.REASONING,
                                            EventType.TOOL_RESULT,
                                            EventType.AGENT_RESULT)
                                    .incremental(true)
                                    .includeActingChunk(true)
                                    .build())
                    .concatMap(event -> {
                        String text = event.getMessage() == null
                                ? null
                                : event.getMessage().getTextContent();
                        if (text == null || text.isEmpty()) {
                            return Flux.empty();
                        }
                        if (event.getType() == EventType.REASONING) {
                            String delta = delta(text, event.isLast(), content);
                            return delta.isEmpty()
                                    ? Flux.empty()
                                    : Flux.just(ExpertEvent.content(delta));
                        }
                        if (event.getType() == EventType.TOOL_RESULT) {
                            return Flux.just(ExpertEvent.status(text));
                        }
                        if (event.getType() == EventType.AGENT_RESULT && content.length() == 0) {
                            content.append(text);
                            return Flux.just(ExpertEvent.content(text));
                        }
                        return Flux.empty();
                    });
        });
    }

    private static String delta(String text, boolean last, StringBuilder content) {
        if (!last) {
            content.append(text);
            return text;
        }
        if (content.length() == 0) {
            content.append(text);
            return text;
        }
        String accumulated = content.toString();
        if (text.startsWith(accumulated)) {
            String suffix = text.substring(accumulated.length());
            content.append(suffix);
            return suffix;
        }
        return "";
    }
}
