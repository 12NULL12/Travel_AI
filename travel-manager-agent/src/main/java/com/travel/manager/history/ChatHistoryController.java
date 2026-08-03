package com.travel.manager.history;

import com.travel.manager.auth.CurrentUser;
import com.travel.manager.history.ChatHistoryModels.MessageItem;
import com.travel.manager.history.ChatHistoryModels.SessionSummary;
import com.travel.manager.planning.TravelPlanningStateService;
import com.travel.manager.support.ConversationSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chat/sessions")
public class ChatHistoryController {
    private final ChatHistoryService historyService;
    private final ConversationSession conversationSession;
    private final TravelPlanningStateService planningStateService;

    public ChatHistoryController(ChatHistoryService historyService, ConversationSession conversationSession,
                                 TravelPlanningStateService planningStateService) {
        this.historyService = historyService;
        this.conversationSession = conversationSession;
        this.planningStateService = planningStateService;
    }

    @GetMapping
    public List<SessionSummary> listSessions() {
        return historyService.listSessions(CurrentUser.id());
    }

    @GetMapping("/{sessionId}/messages")
    public List<MessageItem> listMessages(@PathVariable String sessionId) {
        return historyService.listMessages(CurrentUser.id(), sessionId);
    }

    @GetMapping("/{sessionId}/planning-state")
    public Object planningState(@PathVariable String sessionId) {
        if (!planningStateService.enabled()) return Map.of("enabled", false, "state", "disabled");
        return planningStateService.get(CurrentUser.id(), sessionId);
    }

    @PutMapping("/{sessionId}")
    public ResponseEntity<Void> renameSession(@PathVariable String sessionId,
                                              @RequestBody Map<String, String> body) {
        historyService.renameSession(CurrentUser.id(), sessionId, body.get("title"));
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{sessionId}")
    public ResponseEntity<Void> deleteSession(@PathVariable String sessionId) {
        Long userId = CurrentUser.id();
        historyService.deleteSession(userId, sessionId);
        conversationSession.clear(userId + ":" + sessionId);
        return ResponseEntity.noContent().build();
    }
}
