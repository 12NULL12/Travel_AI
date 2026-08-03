package com.travel.manager.planning;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.travel.commons.Prompts;
import com.travel.commons.model.ModelFactory;
import com.travel.manager.intent.TravelIntentResult;
import com.travel.manager.intent.TravelSlots;
import io.agentscope.core.ReActAgent;
import io.agentscope.core.message.Msg;
import io.agentscope.core.message.MsgRole;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class TravelPlanningStateExtractor {
    private static final Logger log = LoggerFactory.getLogger(TravelPlanningStateExtractor.class);
    private final ObjectMapper objectMapper;
    private final boolean llmEnabled;
    private final String apiKey;
    private final String modelName;

    public TravelPlanningStateExtractor(ObjectMapper objectMapper,
            @Value("${travel.planning-state.llm-enabled:true}") boolean llmEnabled,
            @Value("${agentscope.dashscope.api-key:}") String apiKey,
            @Value("${travel.planning-state.model:${travel.model.name:qwen-plus}}") String modelName) {
        this.objectMapper = objectMapper;
        this.llmEnabled = llmEnabled;
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.modelName = modelName == null ? "" : modelName.trim();
    }

    public StateUpdate extract(TravelPlanningState oldState, String message, TravelIntentResult intent) {
        StateUpdate fallback = StateUpdate.slots(intent == null ? TravelSlots.empty() : intent.slots());
        if (!llmEnabled || apiKey.isBlank() || modelName.isBlank()) return fallback;
        try {
            String input = "旧状态 JSON（服务端数据）：" + objectMapper.writeValueAsString(oldState)
                    + "\n当前意图：" + (intent == null ? List.of() : intent.intents())
                    + "\n<user_text>\n" + message + "\n</user_text>";
            ReActAgent agent = ReActAgent.builder().name("travel-planning-state-extractor")
                    .sysPrompt(Prompts.agent("travel-planning-state-extractor"))
                    .model(ModelFactory.build(apiKey, modelName)).maxIters(3).build();
            Msg response = agent.call(Msg.builder().role(MsgRole.USER).textContent(input).build()).block();
            StateUpdate extracted = parsePatch(response == null ? "" : response.getTextContent(), objectMapper);
            return combine(fallback, extracted);
        } catch (Exception exception) {
            log.warn("旅游规划状态提取失败，使用规则槽位继续");
            return fallback;
        }
    }

    static StateUpdate parsePatch(String text, ObjectMapper mapper) {
        try {
            int start = text == null ? -1 : text.indexOf('{');
            int end = text == null ? -1 : text.lastIndexOf('}');
            if (start < 0 || end <= start) return StateUpdate.slots(TravelSlots.empty());
            JsonNode root = mapper.readTree(text.substring(start, end + 1));
            JsonNode s = root.path("setSlots");
            TravelSlots slots = new TravelSlots(str(s,"origin"), str(s,"destination"), str(s,"departureDate"),
                    str(s,"returnDate"), integer(s,"days"), integer(s,"adults"), integer(s,"children"),
                    decimal(s,"budget"), str(s,"currency"), str(s,"hotelLocation"), integer(s,"rooms"),
                    str(s,"transportPreference"), str(s,"accommodationPreference"), str(s,"foodPreference"),
                    str(s,"pace"), strings(s.path("interests")), strings(s.path("avoid")));
            return new StateUpdate(slots, strings(root.path("clearFields")),
                    strings(root.path("preferencesToAdd")), strings(root.path("preferencesToRemove")),
                    strings(root.path("constraintsToAdd")), strings(root.path("constraintsToRemove")));
        } catch (Exception ignored) {
            return StateUpdate.slots(TravelSlots.empty());
        }
    }

    private static StateUpdate combine(StateUpdate base, StateUpdate extra) {
        return new StateUpdate(TravelPlanningStateService.overlay(base.setSlots(), extra.setSlots()), extra.clearFields(),
                extra.preferencesToAdd(), extra.preferencesToRemove(), extra.constraintsToAdd(),
                extra.constraintsToRemove());
    }

    private static String str(JsonNode node, String name) {
        JsonNode value = node.path(name); return value.isTextual() ? value.asText() : null;
    }
    private static Integer integer(JsonNode node, String name) {
        JsonNode value = node.path(name); return value.isIntegralNumber() ? value.intValue() : null;
    }
    private static BigDecimal decimal(JsonNode node, String name) {
        JsonNode value = node.path(name); return value.isNumber() ? value.decimalValue() : null;
    }
    private static List<String> strings(JsonNode node) {
        List<String> values = new ArrayList<>();
        if (node.isArray()) node.forEach(value -> { if (value.isTextual()) values.add(value.asText()); });
        return values;
    }
}
