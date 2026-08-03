package com.travel.manager.history;

import java.time.LocalDateTime;

public final class ChatHistoryModels {
    private ChatHistoryModels() {
    }

    public record SessionSummary(String id, String title, LocalDateTime createdAt, LocalDateTime updatedAt) {
    }

    public record MessageItem(Long id, String role, String content, LocalDateTime createdAt) {
    }
}
