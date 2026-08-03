package com.travel.manager.web;

import com.travel.core.ExpertInvoker;
import com.travel.core.SkillRegistry;
import com.travel.flight.FlightTicketService;
import com.travel.manager.auth.CurrentUser;
import com.travel.manager.config.ManagerAgentConfig;
import com.travel.manager.guide.GuideSearchService;
import com.travel.manager.guide.GuideService;
import com.travel.manager.history.ChatHistoryModels.MessageItem;
import com.travel.manager.history.ChatHistoryService;
import com.travel.manager.history.ConversationSummaryService;
import com.travel.manager.history.ConversationSummaryService.ConversationContext;
import com.travel.manager.intent.RouteDecision;
import com.travel.manager.intent.TravelIntentClassifier;
import com.travel.manager.intent.TravelIntentResult;
import com.travel.manager.intent.TravelRequestRouter;
import com.travel.manager.planning.TravelPlanningState;
import com.travel.manager.planning.TravelPlanningStateService;
import com.travel.manager.profile.ProfileMemoryService;
import com.travel.manager.support.ConversationSession;
import com.travel.train.TrainTicketService;
import io.agentscope.core.ReActAgent;
import io.agentscope.core.agent.StreamOptions;
import io.agentscope.core.message.Msg;
import io.agentscope.core.message.MsgRole;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
public class ChatController {

    private static final Logger log = LoggerFactory.getLogger(ChatController.class);
    private static final ZoneId SHANGHAI_ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter AUTHORITY_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss");

    private final ManagerAgentConfig managerAgentConfig;
    private final ExpertInvoker expertInvoker;
    private final TrainTicketService trainTicketService;
    private final FlightTicketService flightTicketService;
    private final ChatHistoryService chatHistoryService;
    private final ConversationSummaryService conversationSummaryService;
    private final ConversationSession conversationSession;
    private final ProfileMemoryService profileMemoryService;
    private final GuideSearchService guideSearchService;
    private final GuideService guideService;
    private final SkillRegistry skillRegistry;
    private final TravelIntentClassifier intentClassifier;
    private final TravelRequestRouter requestRouter;
    private final TravelPlanningStateService planningStateService;
    private final String apiKey;
    private final String modelName;

    public ChatController(ManagerAgentConfig managerAgentConfig,
                          ExpertInvoker expertInvoker,
                          TrainTicketService trainTicketService,
                          FlightTicketService flightTicketService,
                          ChatHistoryService chatHistoryService,
                          ConversationSummaryService conversationSummaryService,
                          ConversationSession conversationSession,
                          ProfileMemoryService profileMemoryService,
                          GuideSearchService guideSearchService,
                          GuideService guideService,
                          SkillRegistry skillRegistry,
                          TravelIntentClassifier intentClassifier,
                          TravelRequestRouter requestRouter,
                          TravelPlanningStateService planningStateService,
                          @Value("${agentscope.dashscope.api-key}") String apiKey,
                          @Value("${travel.model.name:qwen-plus}") String modelName) {
        this.managerAgentConfig = managerAgentConfig;
        this.expertInvoker = expertInvoker;
        this.trainTicketService = trainTicketService;
        this.flightTicketService = flightTicketService;
        this.chatHistoryService = chatHistoryService;
        this.conversationSummaryService = conversationSummaryService;
        this.conversationSession = conversationSession;
        this.profileMemoryService = profileMemoryService;
        this.guideSearchService = guideSearchService;
        this.guideService = guideService;
        this.skillRegistry = skillRegistry;
        this.intentClassifier = intentClassifier;
        this.requestRouter = requestRouter;
        this.planningStateService = planningStateService;
        this.apiKey = apiKey;
        this.modelName = modelName;
    }

    @PostMapping(value = "/api/chat", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, String>> chat(@RequestBody Map<String, String> body) {
        String message = body.getOrDefault("message", "").trim();
        if (message.isBlank()) {
            return ResponseEntity.ok()
                    .contentType(new MediaType(MediaType.APPLICATION_JSON, StandardCharsets.UTF_8))
                    .body(Map.of("error", "消息不能为空"));
        }
        log.info("收到用户请求：{}", message);
        if (isSimpleGreeting(message)) {
            return ResponseEntity.ok()
                    .contentType(new MediaType(MediaType.APPLICATION_JSON, StandardCharsets.UTF_8))
                    .body(Map.of("reply", greetingReply()));
        }
        try {
            Long userId = CurrentUser.id();
            Msg userMsg = Msg.builder().role(MsgRole.USER).textContent(message).build();
            List<Msg> messages = new ArrayList<>();
            String profileContext = profileMemoryService.recallSystemMessage(userId, message, 5);
            if (!profileContext.isBlank()) messages.add(Msg.builder().role(MsgRole.SYSTEM).textContent(profileContext).build());
            messages.add(authorityTimeMessage());
            RouteDecision routeDecision = addRouteConstraint(messages, intentClassifier.classify(message), null);
            messages.add(userMsg);
            ReActAgent managerAgent = createManagerAgent(routeDecision, status -> { }, chunk -> { });
            Msg resp = managerAgent.call(messages).block();
            String reply = (resp == null || resp.getTextContent() == null) ? "(无响应)" : resp.getTextContent();
            return ResponseEntity.ok()
                    .contentType(new MediaType(MediaType.APPLICATION_JSON, StandardCharsets.UTF_8))
                    .body(Map.of("reply", reply));
        } catch (Exception e) {
            log.error("manager 处理失败", e);
            return ResponseEntity.ok()
                    .contentType(new MediaType(MediaType.APPLICATION_JSON, StandardCharsets.UTF_8))
                    .body(Map.of("error", "处理失败：" + e.getMessage()));
        }
    }

    @PostMapping(value = "/api/chat/stream", produces = "text/event-stream;charset=UTF-8")
    public Flux<ServerSentEvent<String>> chatStream(@RequestBody Map<String, String> body) {
        String message = body.getOrDefault("message", "").trim();
        if (message.isBlank()) {
            return Flux.just(sse("error", "消息不能为空"));
        }

        String requestedSessionId = body.getOrDefault("sessionId", "").trim();
        String sessionId = requestedSessionId.isEmpty() ? UUID.randomUUID().toString() : requestedSessionId;
        Long userId = CurrentUser.id();
        String memorySessionId = userId + ":" + sessionId;
        log.info("收到流式用户请求 [session={}]: {}", sessionId, message);

        ConversationContext context = restoreContext(userId, sessionId, memorySessionId);
        Msg userMsg = Msg.builder().role(MsgRole.USER).textContent(message).build();

        if (isSimpleGreeting(message)) {
            String reply = greetingReply();
            conversationSession.addUserMessage(memorySessionId, userMsg);
            conversationSession.addAssistantMessage(memorySessionId,
                    Msg.builder().role(MsgRole.ASSISTANT).textContent(reply).build());
            chatHistoryService.saveMessage(userId, sessionId, "user", message);
            chatHistoryService.saveMessage(userId, sessionId, "assistant", reply);
            return Flux.just(sse("message", reply));
        }

        TravelIntentResult intent = intentClassifier.classify(message);
        chatHistoryService.saveMessage(userId, sessionId, "user", message);
        TravelPlanningState planningState = planningStateService.update(userId, sessionId, message, intent);

        List<Msg> messages = new ArrayList<>();
        String summaryContext = ConversationSummaryService.summarySystemMessage(context.summary());
        if (!summaryContext.isBlank()) messages.add(Msg.builder().role(MsgRole.SYSTEM).textContent(summaryContext).build());
        messages.addAll(conversationSession.getHistory(memorySessionId));
        String profileContext = profileMemoryService.recallSystemMessage(userId, message, 5);
        if (!profileContext.isBlank()) messages.add(Msg.builder().role(MsgRole.SYSTEM).textContent(profileContext).build());
        messages.add(authorityTimeMessage());
        String planningContext = planningStateService.systemMessage(planningState);
        if (!planningContext.isBlank()) messages.add(Msg.builder().role(MsgRole.SYSTEM).textContent(planningContext).build());
        RouteDecision routeDecision = addRouteConstraint(messages, intent, planningState);
        messages.add(userMsg);
        conversationSession.addUserMessage(memorySessionId, userMsg);

        StringBuilder fullReply = new StringBuilder();
        StringBuilder managerReasoning = new StringBuilder();
        String[] latestManagerDelta = {""};
        Sinks.Many<ServerSentEvent<String>> sideChannel = Sinks.many().unicast().onBackpressureBuffer();

        ReActAgent streamingAgent = createManagerAgent(
                routeDecision,
                status -> sideChannel.tryEmitNext(sse("status", status)),
                chunk -> {
                    fullReply.append(chunk);
                    sideChannel.tryEmitNext(sse("message", chunk));
                });

        Flux<ServerSentEvent<String>> responseFlux = streamingAgent
                .stream(messages, StreamOptions.builder().incremental(true).build())
                .doOnNext(event -> {
                    latestManagerDelta[0] = "";
                    String text = event.getMessage() == null ? null : event.getMessage().getTextContent();
                    if (text != null && !text.isEmpty() && "reasoning".equalsIgnoreCase(event.getType().name())) {
                        latestManagerDelta[0] = reasoningDelta(text, event.isLast(), managerReasoning);
                        fullReply.append(latestManagerDelta[0]);
                    }
                })
                .filter(event -> {
                    String eventType = event.getType().name().toLowerCase();
                    if ("reasoning".equals(eventType)) {
                        return !latestManagerDelta[0].isEmpty();
                    }
                    return "tool_result".equals(eventType)
                            && event.getMessage() != null
                            && event.getMessage().getTextContent() != null
                            && !event.getMessage().getTextContent().isEmpty();
                })
                .map(event -> "reasoning".equalsIgnoreCase(event.getType().name())
                        ? sse("message", latestManagerDelta[0])
                        : sse("status", event.getMessage().getTextContent()))
                .doOnComplete(() -> {
                    if (fullReply.length() > 0) {
                        conversationSession.addAssistantMessage(memorySessionId,
                                Msg.builder().role(MsgRole.ASSISTANT).textContent(fullReply.toString()).build());
                        chatHistoryService.saveMessage(userId, sessionId, "assistant", fullReply.toString());
                    }
                    sideChannel.tryEmitComplete();
                })
                .doOnError(e -> {
                    log.error("manager 流式处理失败", e);
                    sideChannel.tryEmitComplete();
                })
                .onErrorResume(e -> Flux.just(sse("error", "处理失败：" + e.getMessage())));

        return Flux.merge(responseFlux, sideChannel.asFlux());
    }

    private ConversationContext restoreContext(Long userId, String sessionId, String memorySessionId) {
        try {
            ConversationContext context = conversationSummaryService.prepare(userId, sessionId);
            conversationSession.replace(memorySessionId, context.recentMessages().stream()
                    .map(ChatController::toAgentMessage).toList());
            return context;
        } catch (IllegalArgumentException ignored) {
            conversationSession.replace(memorySessionId, List.of());
            return new ConversationContext("", List.of());
        }
    }

    private static Msg toAgentMessage(MessageItem item) {
        MsgRole role = "assistant".equalsIgnoreCase(item.role()) ? MsgRole.ASSISTANT : MsgRole.USER;
        return Msg.builder().role(role).textContent(item.content()).build();
    }

    private RouteDecision addRouteConstraint(List<Msg> messages,
                                              TravelIntentResult intent,
                                              TravelPlanningState state) {
        try {
            RouteDecision decision = state == null ? requestRouter.route(intent) : requestRouter.route(intent, state);
            if (decision.constrained()) {
                messages.add(Msg.builder().role(MsgRole.SYSTEM).textContent(decision.systemMessage()).build());
            }
            return decision;
        } catch (Exception exception) {
            log.warn("意图分类或路由失败，本轮回退现有 Manager 流程", exception);
            return RouteDecision.unconstrained();
        }
    }

    private ReActAgent createManagerAgent(RouteDecision routeDecision,
                                           java.util.function.Consumer<String> statusSink,
                                           java.util.function.Consumer<String> childChunkSink) {
        return managerAgentConfig.createManagerAgent(
                apiKey, modelName, expertInvoker, trainTicketService, flightTicketService,
                guideSearchService, guideService, skillRegistry, routeDecision, statusSink, childChunkSink);
    }

    private static String greetingReply() {
        return "你好！我是 AI 旅游规划助手。告诉我你的出发地、目的地、游玩天数、预算和偏好，我来帮你规划。";
    }

    private static Msg authorityTimeMessage() {
        ZonedDateTime now = ZonedDateTime.now(SHANGHAI_ZONE);
        String text = "当前权威时间：" + AUTHORITY_TIME_FORMATTER.format(now) + "；"
                + "今天=" + now.toLocalDate() + "，"
                + "明天=" + now.toLocalDate().plusDays(1) + "，"
                + "后天=" + now.toLocalDate().plusDays(2) + "；"
                + "时区：Asia/Shanghai。涉及相对日期时必须以此转换为绝对日期。";
        return Msg.builder().role(MsgRole.SYSTEM).textContent(text).build();
    }

    private static boolean isSimpleGreeting(String message) {
        String normalized = message.replaceAll("[\\s，。！？,.!?~～]+", "");
        return normalized.matches("^(你好|您好|嗨|哈喽|hello|hi|hey)$");
    }

    private static String reasoningDelta(String text, boolean last, StringBuilder accumulated) {
        if (!last) {
            accumulated.append(text);
            return text;
        }
        if (accumulated.length() == 0) {
            accumulated.append(text);
            return text;
        }
        String current = accumulated.toString();
        if (text.startsWith(current)) {
            String suffix = text.substring(current.length());
            accumulated.append(suffix);
            return suffix;
        }
        accumulated.setLength(0);
        return "";
    }

    private static ServerSentEvent<String> sse(String event, String data) {
        return ServerSentEvent.<String>builder().event(event).data(data == null ? "" : data).build();
    }
}
