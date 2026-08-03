package com.travel.manager.guide;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.stereotype.Service;

@Service
public class GuideIndexService {
    private static final Logger log = LoggerFactory.getLogger(GuideIndexService.class);
    private final ElasticsearchOperations operations;
    private final boolean enabled;

    public GuideIndexService(ElasticsearchOperations operations,
                             @Value("${travel.guide.elasticsearch-enabled:false}") boolean enabled) {
        this.operations = operations;
        this.enabled = enabled;
    }

    public boolean enabled() { return enabled; }

    public void ensureIndex() {
        if (!enabled) return;
        var indexOperations = operations.indexOps(GuideDocument.class);
        if (!indexOperations.exists()) {
            indexOperations.createWithMapping();
        }
    }

    public void sync(GuideEntity guide) {
        if (!enabled) return;
        try {
            ensureIndex();
            if (!"PUBLISHED".equals(guide.getStatus())) {
                operations.delete(String.valueOf(guide.getId()), GuideDocument.class);
                return;
            }
            GuideDocument document = new GuideDocument();
            document.setId(guide.getId());
            document.setTitle(guide.getTitle());
            document.setSummary(guide.getSummary());
            document.setContent(guide.getContent());
            document.setDestination(guide.getDestination());
            document.setDays(guide.getDays());
            document.setTags(GuideSearchService.parseTags(guide.getTags()));
            document.setStatus(guide.getStatus());
            document.setFavoriteCount(guide.getFavoriteCount());
            document.setViewCount(guide.getViewCount());
            document.setPublishedAt(guide.getPublishedAt() == null ? null : guide.getPublishedAt().toString());
            operations.save(document);
        } catch (RuntimeException exception) {
            log.warn("攻略同步 Elasticsearch 失败，MySQL 数据已保留: guideId={}", guide.getId(), exception);
        }
    }
}
