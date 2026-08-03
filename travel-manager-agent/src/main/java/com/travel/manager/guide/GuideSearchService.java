package com.travel.manager.guide;

import co.elastic.clients.elasticsearch._types.SortOrder;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@Service
public class GuideSearchService {
    private static final Logger log = LoggerFactory.getLogger(GuideSearchService.class);
    private final GuideMapper guideMapper;
    private final ElasticsearchOperations operations;
    private final GuideIndexService indexService;

    public GuideSearchService(GuideMapper guideMapper, ElasticsearchOperations operations, GuideIndexService indexService) {
        this.guideMapper = guideMapper;
        this.operations = operations;
        this.indexService = indexService;
    }

    public SearchResult search(String keyword, String destination, Integer days, String tags, String sort, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 50);
        if (indexService.enabled()) {
            try {
                indexService.ensureIndex();
                return searchElasticsearch(clean(keyword), clean(destination), days, clean(tags), sort, safePage, safeSize);
            } catch (RuntimeException exception) {
                log.warn("Elasticsearch 攻略搜索失败，降级至 MySQL LIKE", exception);
            }
        }
        return searchMySql(clean(keyword), clean(destination), days, clean(tags), sort, safePage, safeSize);
    }

    private SearchResult searchElasticsearch(String keyword, String destination, Integer days, String tags,
                                             String sort, int page, int size) {
        NativeQuery query = NativeQuery.builder()
                .withQuery(q -> q.bool(b -> {
                    b.filter(f -> f.term(t -> t.field("status").value("PUBLISHED")));
                    if (!destination.isBlank()) b.filter(f -> f.term(t -> t.field("destination").value(destination)));
                    if (days != null) b.filter(f -> f.term(t -> t.field("days").value(days)));
                    for (String tag : parseTags(tags)) b.filter(f -> f.term(t -> t.field("tags").value(tag)));
                    if (!keyword.isBlank()) b.must(m -> m.multiMatch(mm -> mm.query(keyword)
                            .fields("title^4", "summary^2", "content")));
                    return b;
                }))
                .withPageable(PageRequest.of(page - 1, size))
                .withSort(s -> {
                    String normalized = normalizeSort(sort);
                    if ("latest".equals(normalized)) return s.field(f -> f.field("publishedAt").order(SortOrder.Desc));
                    if ("favorites".equals(normalized)) return s.field(f -> f.field("favoriteCount").order(SortOrder.Desc));
                    if ("views".equals(normalized)) return s.field(f -> f.field("viewCount").order(SortOrder.Desc));
                    return s.score(sc -> sc.order(SortOrder.Desc));
                }).build();
        var hits = operations.search(query, GuideDocument.class);
        List<Long> ids = hits.getSearchHits().stream().map(hit -> hit.getContent().getId()).toList();
        return new SearchResult(ids, hits.getTotalHits(), page, size);
    }

    private SearchResult searchMySql(String keyword, String destination, Integer days, String tags,
                                     String sort, int page, int size) {
        LambdaQueryWrapper<GuideEntity> query = Wrappers.<GuideEntity>lambdaQuery()
                .eq(GuideEntity::getStatus, "PUBLISHED");
        if (!destination.isBlank()) query.like(GuideEntity::getDestination, destination);
        if (days != null) query.eq(GuideEntity::getDays, days);
        for (String tag : parseTags(tags)) query.like(GuideEntity::getTags, tag);
        if (!keyword.isBlank()) query.and(q -> q.like(GuideEntity::getTitle, keyword)
                .or().like(GuideEntity::getSummary, keyword).or().like(GuideEntity::getContent, keyword));
        switch (normalizeSort(sort)) {
            case "favorites" -> query.orderByDesc(GuideEntity::getFavoriteCount).orderByDesc(GuideEntity::getPublishedAt);
            case "views" -> query.orderByDesc(GuideEntity::getViewCount).orderByDesc(GuideEntity::getPublishedAt);
            default -> query.orderByDesc(GuideEntity::getPublishedAt);
        }
        List<Long> allIds = guideMapper.selectList(query).stream().map(GuideEntity::getId).toList();
        int from = Math.min((page - 1) * size, allIds.size());
        int to = Math.min(from + size, allIds.size());
        return new SearchResult(allIds.subList(from, to), allIds.size(), page, size);
    }

    public static List<String> parseTags(String value) {
        if (value == null || value.isBlank()) return Collections.emptyList();
        return Arrays.stream(value.split("[,，]"))
                .map(String::trim).filter(item -> !item.isBlank()).distinct().limit(20).toList();
    }

    private static String clean(String value) { return value == null ? "" : value.trim(); }
    private static String normalizeSort(String sort) {
        return List.of("relevance", "latest", "favorites", "views").contains(sort) ? sort : "relevance";
    }

    public record SearchResult(List<Long> ids, long total, int page, int size) {}
}
