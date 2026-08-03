package com.travel.manager.profile;

import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import java.time.Instant;
import java.util.List;

@Document(indexName = "#{@environment.getProperty('travel.profile.index-name', 'travel_user_profile_memories_v1')}", createIndex = false)
public class ProfileMemoryDocument {
    @Id private String id;
    @Field(type = FieldType.Long) private Long userId;
    @Field(type = FieldType.Keyword) private String category;
    @Field(type = FieldType.Keyword) private String key;
    @Field(type = FieldType.Text, analyzer = "standard") private String value;
    @Field(type = FieldType.Text, analyzer = "standard") private String searchableText;
    @Field(type = FieldType.Keyword) private List<String> keywords;
    private List<Double> embedding;
    @Field(type = FieldType.Double) private double confidence;
    @Field(type = FieldType.Keyword) private String sourceType;
    @Field(type = FieldType.Keyword) private String sourceId;
    @Field(type = FieldType.Text, analyzer = "standard") private String evidence;
    @Field(type = FieldType.Keyword) private String status;
    @Field(type = FieldType.Date) private Instant createdAt;
    @Field(type = FieldType.Date) private Instant updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getKey() { return key; }
    public void setKey(String key) { this.key = key; }
    public String getValue() { return value; }
    public void setValue(String value) { this.value = value; }
    public String getSearchableText() { return searchableText; }
    public void setSearchableText(String searchableText) { this.searchableText = searchableText; }
    public List<String> getKeywords() { return keywords; }
    public void setKeywords(List<String> keywords) { this.keywords = keywords; }
    public List<Double> getEmbedding() { return embedding; }
    public void setEmbedding(List<Double> embedding) { this.embedding = embedding; }
    public double getConfidence() { return confidence; }
    public void setConfidence(double confidence) { this.confidence = confidence; }
    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }
    public String getSourceId() { return sourceId; }
    public void setSourceId(String sourceId) { this.sourceId = sourceId; }
    public String getEvidence() { return evidence; }
    public void setEvidence(String evidence) { this.evidence = evidence; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
