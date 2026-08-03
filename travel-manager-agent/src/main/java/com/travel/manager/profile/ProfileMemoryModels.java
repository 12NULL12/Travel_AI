package com.travel.manager.profile;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class ProfileMemoryModels {
    private ProfileMemoryModels() {}

    public enum Category { FACT, PREFERENCE, BEHAVIOR, CONSTRAINT }
    public enum SourceType { MANUAL, CONVERSATION }
    public enum Status { ACTIVE, SUPERSEDED }

    public record SaveRequest(
            @NotNull Category category,
            @NotBlank @Size(max = 80) String key,
            @NotBlank @Size(max = 500) String value,
            @Size(max = 20) List<@NotBlank @Size(max = 50) String> keywords,
            @DecimalMin("0.0") @DecimalMax("1.0") Double confidence,
            @Size(max = 1000) String evidence) {}

    public record MemoryView(String id, Category category, String key, String value, List<String> keywords,
                             double confidence, SourceType sourceType, String sourceId, String evidence,
                             Status status, Instant createdAt, Instant updatedAt) {}

    public record PageResult(List<MemoryView> items, long total, int page, int size) {}
    public record SearchItem(MemoryView memory, double fusedScore) {}
    public record ExtractionResult(int accepted, int rejected, List<MemoryView> items) {}
    record Candidate(Category category, String key, String value, double confidence, String evidence) {}
}
