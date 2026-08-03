package com.travel.manager.guide;

import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import java.util.List;

@Document(indexName = "#{@environment.getProperty('travel.guide.index-name', 'travel_guides_v1')}", createIndex = true)
public class GuideDocument {
    @Id private Long id;
    @Field(type = FieldType.Text, analyzer = "standard") private String title;
    @Field(type = FieldType.Text, analyzer = "standard") private String summary;
    @Field(type = FieldType.Text, analyzer = "standard") private String content;
    @Field(type = FieldType.Keyword) private String destination;
    @Field(type = FieldType.Integer) private Integer days;
    @Field(type = FieldType.Keyword) private List<String> tags;
    @Field(type = FieldType.Keyword) private String status;
    @Field(type = FieldType.Long) private Long favoriteCount;
    @Field(type = FieldType.Long) private Long viewCount;
    @Field(type = FieldType.Date) private String publishedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getDestination() { return destination; }
    public void setDestination(String destination) { this.destination = destination; }
    public Integer getDays() { return days; }
    public void setDays(Integer days) { this.days = days; }
    public List<String> getTags() { return tags; }
    public void setTags(List<String> tags) { this.tags = tags; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getFavoriteCount() { return favoriteCount; }
    public void setFavoriteCount(Long favoriteCount) { this.favoriteCount = favoriteCount; }
    public Long getViewCount() { return viewCount; }
    public void setViewCount(Long viewCount) { this.viewCount = viewCount; }
    public String getPublishedAt() { return publishedAt; }
    public void setPublishedAt(String publishedAt) { this.publishedAt = publishedAt; }
}
