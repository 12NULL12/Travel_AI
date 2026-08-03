package com.travel.manager.guide;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public final class GuideModels {
    private GuideModels() {}

    public record SaveRequest(
            @NotBlank(message = "标题不能为空") @Size(max = 100, message = "标题不能超过100个字符") String title,
            @NotBlank(message = "摘要不能为空") @Size(max = 300, message = "摘要不能超过300个字符") String summary,
            @NotBlank(message = "正文不能为空") @Size(max = 100000, message = "正文不能超过100000个字符") String content,
            @NotBlank(message = "目的地不能为空") @Size(max = 80, message = "目的地不能超过80个字符") String destination,
            @NotNull(message = "天数不能为空") @Min(value = 1, message = "天数至少为1天") @Max(value = 365, message = "天数不能超过365天") Integer days,
            @NotBlank(message = "标签不能为空") @Size(max = 500, message = "标签不能超过500个字符") String tags,
            @Size(max = 1000, message = "封面URL不能超过1000个字符") String coverUrl,
            @NotBlank(message = "状态不能为空") @Pattern(regexp = "DRAFT|PUBLISHED", message = "状态只允许DRAFT或PUBLISHED") String status) {}

    public record GuideItem(Long id, Long authorId, String title, String summary, String destination, Integer days,
                            List<String> tags, String coverUrl, String status, long viewCount, long favoriteCount,
                            LocalDateTime createdAt, LocalDateTime updatedAt, LocalDateTime publishedAt,
                            boolean favorited, boolean owner) {}

    public record GuideDetail(Long id, Long authorId, String title, String summary, String content,
                              String destination, Integer days, List<String> tags, String coverUrl, String status,
                              long viewCount, long favoriteCount, LocalDateTime createdAt, LocalDateTime updatedAt,
                              LocalDateTime publishedAt, boolean favorited, boolean owner) {}

    public record PageResult(List<GuideItem> items, long total, int page, int size, int totalPages) {}
}
