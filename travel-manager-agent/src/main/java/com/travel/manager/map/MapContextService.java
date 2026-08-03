package com.travel.manager.map;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.travel.commons.Prompts;
import com.travel.commons.model.ModelFactory;
import com.travel.manager.history.ChatHistoryModels.MessageItem;
import com.travel.manager.history.ChatHistoryService;
import io.agentscope.core.ReActAgent;
import io.agentscope.core.message.Msg;
import io.agentscope.core.message.MsgRole;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

@Service
public class MapContextService {
    private final ChatHistoryService historyService;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String modelName;

    public MapContextService(ChatHistoryService historyService,
                             ObjectMapper objectMapper,
                             @Value("${agentscope.dashscope.api-key}") String apiKey,
                             @Value("${travel.model.name:qwen-plus}") String modelName) {
        this.historyService = historyService;
        this.objectMapper = objectMapper;
        this.apiKey = apiKey;
        this.modelName = modelName;
    }

    public MapDestinations detectDestinations(Long userId, String sessionId) {
        List<MessageItem> messages = historyService.listMessages(userId, sessionId);
        if (messages.isEmpty()) {
            return new MapDestinations(List.of());
        }
        StringBuilder context = new StringBuilder();
        messages.forEach(item -> context.append(item.role()).append("：").append(item.content()).append('\n'));

        ReActAgent agent = ReActAgent.builder()
                .name("map-destination-detector")
                .sysPrompt(Prompts.agent("map-destination-detector"))
                .model(ModelFactory.build(apiKey, modelName))
                .maxIters(3)
                .build();
        Msg response = agent.call(Msg.builder().role(MsgRole.USER).textContent(context.toString()).build()).block();
        String text = response == null ? "" : response.getTextContent();
        return new MapDestinations(parseDestinations(text));
    }

    private List<String> parseDestinations(String text) {
        try {
            int start = text.indexOf('{');
            int end = text.lastIndexOf('}');
            if (start < 0 || end <= start) return List.of();
            JsonNode destinations = objectMapper.readTree(text.substring(start, end + 1)).path("destinations");
            LinkedHashSet<String> result = new LinkedHashSet<>();
            if (destinations.isArray()) {
                destinations.forEach(item -> {
                    String value = item.asText("").trim();
                    if (!value.isBlank() && value.length() <= 50) result.add(value);
                });
            }
            return new ArrayList<>(result);
        } catch (Exception ignored) {
            return List.of();
        }
    }

    public record MapDestinations(List<String> destinations) {
    }
}
