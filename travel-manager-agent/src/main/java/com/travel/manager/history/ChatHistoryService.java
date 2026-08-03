package com.travel.manager.history;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.travel.manager.history.ChatHistoryModels.MessageItem;
import com.travel.manager.history.ChatHistoryModels.SessionSummary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class ChatHistoryService {
    private final ChatSessionMapper sessionMapper;
    private final ChatMessageMapper messageMapper;

    public ChatHistoryService(ChatSessionMapper sessionMapper, ChatMessageMapper messageMapper) {
        this.sessionMapper = sessionMapper;
        this.messageMapper = messageMapper;
    }

    public List<SessionSummary> listSessions(Long userId) {
        return sessionMapper.selectList(Wrappers.<ChatSessionEntity>lambdaQuery()
                        .eq(ChatSessionEntity::getUserId, userId)
                        .orderByDesc(ChatSessionEntity::getUpdatedAt))
                .stream().map(item -> new SessionSummary(item.getId(), item.getTitle(), item.getCreatedAt(), item.getUpdatedAt())).toList();
    }

    public List<MessageItem> listMessages(Long userId, String sessionId) {
        requireSession(userId, sessionId);
        return toItems(messageMapper.selectList(Wrappers.<ChatMessageEntity>lambdaQuery()
                .eq(ChatMessageEntity::getSessionId, sessionId).orderByAsc(ChatMessageEntity::getId)));
    }

    public SessionState getSessionState(Long userId, String sessionId) {
        ChatSessionEntity session = requireSession(userId, sessionId);
        return state(session);
    }

    public List<MessageItem> listRecentMessages(Long userId, String sessionId, int limit) {
        requireSession(userId, sessionId);
        if (limit <= 0) return List.of();
        List<ChatMessageEntity> descending = messageMapper.selectList(Wrappers.<ChatMessageEntity>lambdaQuery()
                .eq(ChatMessageEntity::getSessionId, sessionId).orderByDesc(ChatMessageEntity::getId).last("LIMIT " + limit));
        List<MessageItem> items = new ArrayList<>(toItems(descending));
        Collections.reverse(items);
        return items;
    }

    public List<MessageItem> listMessagesToSummarize(Long userId, String sessionId,
                                                      Long summarizedMessageId, Long oldestRetainedMessageId) {
        requireSession(userId, sessionId);
        if (oldestRetainedMessageId == null) return List.of();
        return toItems(messageMapper.selectList(Wrappers.<ChatMessageEntity>lambdaQuery()
                .eq(ChatMessageEntity::getSessionId, sessionId)
                .gt(summarizedMessageId != null, ChatMessageEntity::getId, summarizedMessageId)
                .lt(ChatMessageEntity::getId, oldestRetainedMessageId)
                .orderByAsc(ChatMessageEntity::getId)));
    }

    public boolean updateSummary(Long userId, String sessionId, Long expectedCursor,
                                 String summary, Long newCursor) {
        var update = Wrappers.<ChatSessionEntity>lambdaUpdate()
                .eq(ChatSessionEntity::getId, sessionId).eq(ChatSessionEntity::getUserId, userId)
                .eq(expectedCursor != null, ChatSessionEntity::getSummarizedMessageId, expectedCursor)
                .isNull(expectedCursor == null, ChatSessionEntity::getSummarizedMessageId)
                .set(ChatSessionEntity::getSummary, summary)
                .set(ChatSessionEntity::getSummarizedMessageId, newCursor);
        return sessionMapper.update(null, update) == 1;
    }

    public void renameSession(Long userId, String sessionId, String title) {
        ChatSessionEntity session = requireSession(userId, sessionId);
        String normalizedTitle = title == null ? "" : title.trim();
        if (normalizedTitle.isBlank() || normalizedTitle.length() > 100) throw new IllegalArgumentException("会话名称应为1到100个字符");
        sessionMapper.update(null, Wrappers.<ChatSessionEntity>lambdaUpdate()
                .eq(ChatSessionEntity::getId, sessionId).eq(ChatSessionEntity::getUserId, userId)
                .set(ChatSessionEntity::getTitle, normalizedTitle)
                .set(ChatSessionEntity::getUpdatedAt, LocalDateTime.now()));
    }

    @Transactional
    public void deleteSession(Long userId, String sessionId) {
        requireSession(userId, sessionId);
        messageMapper.delete(Wrappers.<ChatMessageEntity>lambdaQuery().eq(ChatMessageEntity::getSessionId, sessionId));
        sessionMapper.delete(Wrappers.<ChatSessionEntity>lambdaQuery().eq(ChatSessionEntity::getId, sessionId).eq(ChatSessionEntity::getUserId, userId));
    }

    @Transactional
    public void saveMessage(Long userId, String sessionId, String role, String content) {
        if (sessionId == null || sessionId.isBlank() || content == null || content.isBlank()) return;
        LocalDateTime now = LocalDateTime.now();
        ChatSessionEntity session = sessionMapper.selectById(sessionId);
        if (session == null) {
            session = new ChatSessionEntity(); session.setId(sessionId); session.setUserId(userId);
            session.setTitle(titleFrom(content)); session.setPlanningStateVersion(0L);
            session.setCreatedAt(now); session.setUpdatedAt(now); sessionMapper.insert(session);
        } else {
            if (!userId.equals(session.getUserId())) throw new IllegalArgumentException("会话不存在");
            session.setUpdatedAt(now); sessionMapper.updateById(session);
        }
        ChatMessageEntity message = new ChatMessageEntity(); message.setSessionId(sessionId); message.setRole(role);
        message.setContent(content); message.setCreatedAt(now); messageMapper.insert(message);
    }

    private ChatSessionEntity requireSession(Long userId, String sessionId) {
        ChatSessionEntity session = sessionMapper.selectOne(Wrappers.<ChatSessionEntity>lambdaQuery()
                .eq(ChatSessionEntity::getId, sessionId).eq(ChatSessionEntity::getUserId, userId));
        if (session == null) throw new IllegalArgumentException("会话不存在");
        return session;
    }

    private static List<MessageItem> toItems(List<ChatMessageEntity> entities) {
        return entities.stream().map(item -> new MessageItem(item.getId(), item.getRole(), item.getContent(), item.getCreatedAt())).toList();
    }

    private static SessionState state(ChatSessionEntity session) {
        return new SessionState(session.getSummary(), session.getSummarizedMessageId());
    }

    private static String titleFrom(String content) {
        String title = content.replaceAll("\\s+", " ").trim();
        return title.length() <= 30 ? title : title.substring(0, 30) + "…";
    }

    public record SessionState(String summary, Long summarizedMessageId) { }
}
