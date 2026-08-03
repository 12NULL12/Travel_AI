package com.travel.manager.history;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

@TableName("travel_chat_session")
public class ChatSessionEntity {
    @TableId
    private String id;
    private Long userId;
    private String title;
    private String summary;
    private Long summarizedMessageId;
    private String planningStateJson;
    private Long planningStateVersion;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public Long getSummarizedMessageId() { return summarizedMessageId; }
    public void setSummarizedMessageId(Long summarizedMessageId) { this.summarizedMessageId = summarizedMessageId; }
    public String getPlanningStateJson() { return planningStateJson; }
    public void setPlanningStateJson(String planningStateJson) { this.planningStateJson = planningStateJson; }
    public Long getPlanningStateVersion() { return planningStateVersion; }
    public void setPlanningStateVersion(Long planningStateVersion) { this.planningStateVersion = planningStateVersion; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
