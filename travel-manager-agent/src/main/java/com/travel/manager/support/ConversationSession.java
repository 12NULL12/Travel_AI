package com.travel.manager.support;

import io.agentscope.core.message.Msg;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class ConversationSession {
    private final Map<String, List<Msg>> sessions = new ConcurrentHashMap<>();
    private final int windowSize;

    public ConversationSession(@Value("${travel.conversation-summary.window-size:20}") int windowSize) {
        this.windowSize = Math.max(4, windowSize);
    }

    public void addUserMessage(String sessionId, Msg msg) { add(sessionId, msg); }
    public void addAssistantMessage(String sessionId, Msg msg) { add(sessionId, msg); }

    public List<Msg> getHistory(String sessionId) {
        List<Msg> history = sessions.get(sessionId);
        if (history == null) return List.of();
        synchronized (history) { return new ArrayList<>(history); }
    }

    public void replace(String sessionId, List<Msg> messages) {
        List<Msg> replacement = trimmedCopy(messages);
        sessions.put(sessionId, replacement);
    }

    public void clear(String sessionId) { sessions.remove(sessionId); }

    public int windowSize() { return windowSize; }

    private void add(String sessionId, Msg msg) {
        sessions.compute(sessionId, (ignored, current) -> {
            List<Msg> history = current == null ? new ArrayList<>() : current;
            synchronized (history) {
                history.add(msg);
                while (history.size() > windowSize) history.remove(0);
            }
            return history;
        });
    }

    private List<Msg> trimmedCopy(List<Msg> messages) {
        int from = Math.max(0, messages.size() - windowSize);
        return new ArrayList<>(messages.subList(from, messages.size()));
    }
}
