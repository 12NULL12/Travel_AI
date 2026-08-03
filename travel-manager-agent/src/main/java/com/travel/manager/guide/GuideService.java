package com.travel.manager.guide;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.travel.manager.guide.GuideModels.GuideDetail;
import com.travel.manager.guide.GuideModels.GuideItem;
import com.travel.manager.guide.GuideModels.PageResult;
import com.travel.manager.guide.GuideModels.SaveRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class GuideService {
    private final GuideMapper guideMapper;
    private final GuideFavoriteMapper favoriteMapper;
    private final GuideSearchService searchService;
    private final GuideIndexService indexService;

    public GuideService(GuideMapper guideMapper, GuideFavoriteMapper favoriteMapper,
                        GuideSearchService searchService, GuideIndexService indexService) {
        this.guideMapper = guideMapper;
        this.favoriteMapper = favoriteMapper;
        this.searchService = searchService;
        this.indexService = indexService;
    }

    public PageResult search(Long userId, String keyword, String destination, Integer days, String tags,
                             String sort, int page, int size) {
        var result = searchService.search(keyword, destination, days, tags, sort, page, size);
        return pageFromIds(userId, result.ids(), result.total(), result.page(), result.size());
    }

    public GuideDetail detail(Long userId, Long id) {
        GuideEntity guide = requireGuide(id);
        boolean owner = userId.equals(guide.getAuthorId());
        if (!"PUBLISHED".equals(guide.getStatus()) && !owner) throw new IllegalArgumentException("攻略不存在");
        if ("PUBLISHED".equals(guide.getStatus())) {
            guideMapper.incrementViews(id);
            guide.setViewCount(guide.getViewCount() + 1);
        }
        return detailDto(guide, isFavorited(userId, id), owner);
    }

    @Transactional
    public GuideDetail create(Long userId, SaveRequest request) {
        LocalDateTime now = LocalDateTime.now();
        GuideEntity guide = new GuideEntity();
        guide.setAuthorId(userId);
        apply(guide, request);
        guide.setViewCount(0L);
        guide.setFavoriteCount(0L);
        guide.setCreatedAt(now);
        guide.setUpdatedAt(now);
        if ("PUBLISHED".equals(guide.getStatus())) guide.setPublishedAt(now);
        guideMapper.insert(guide);
        afterCommitSync(guide);
        return detailDto(guide, false, true);
    }

    @Transactional
    public GuideDetail update(Long userId, Long id, SaveRequest request) {
        GuideEntity guide = requireOwned(userId, id);
        boolean wasPublished = "PUBLISHED".equals(guide.getStatus());
        apply(guide, request);
        guide.setUpdatedAt(LocalDateTime.now());
        if (!wasPublished && "PUBLISHED".equals(guide.getStatus())) guide.setPublishedAt(LocalDateTime.now());
        guideMapper.updateById(guide);
        afterCommitSync(guide);
        return detailDto(guide, isFavorited(userId, id), true);
    }

    @Transactional
    public GuideDetail publish(Long userId, Long id) {
        GuideEntity guide = requireOwned(userId, id);
        guide.setStatus("PUBLISHED");
        guide.setUpdatedAt(LocalDateTime.now());
        if (guide.getPublishedAt() == null) guide.setPublishedAt(LocalDateTime.now());
        guideMapper.updateById(guide);
        afterCommitSync(guide);
        return detailDto(guide, isFavorited(userId, id), true);
    }

    public PageResult mine(Long userId, int page, int size) {
        List<Long> ids = guideMapper.selectList(Wrappers.<GuideEntity>lambdaQuery()
                .eq(GuideEntity::getAuthorId, userId).orderByDesc(GuideEntity::getUpdatedAt))
                .stream().map(GuideEntity::getId).toList();
        return pageList(userId, ids, page, size);
    }

    public PageResult favorites(Long userId, int page, int size) {
        List<Long> ids = favoriteMapper.selectList(Wrappers.<GuideFavoriteEntity>lambdaQuery()
                        .eq(GuideFavoriteEntity::getUserId, userId).orderByDesc(GuideFavoriteEntity::getCreatedAt))
                .stream().map(GuideFavoriteEntity::getGuideId)
                .filter(id -> { GuideEntity guide = guideMapper.selectById(id); return guide != null && "PUBLISHED".equals(guide.getStatus()); })
                .toList();
        return pageList(userId, ids, page, size);
    }

    @Transactional
    public void favorite(Long userId, Long id) {
        GuideEntity guide = requireGuide(id);
        if (!"PUBLISHED".equals(guide.getStatus())) throw new IllegalArgumentException("只能收藏已发布攻略");
        if (favoriteMapper.insertIgnore(userId, id) > 0) {
            guideMapper.incrementFavorites(id);
            guide.setFavoriteCount(guide.getFavoriteCount() + 1);
            afterCommitSync(guide);
        }
    }

    @Transactional
    public void unfavorite(Long userId, Long id) {
        int deleted = favoriteMapper.delete(Wrappers.<GuideFavoriteEntity>lambdaQuery()
                .eq(GuideFavoriteEntity::getUserId, userId).eq(GuideFavoriteEntity::getGuideId, id));
        if (deleted > 0) {
            guideMapper.decrementFavorites(id);
            GuideEntity guide = guideMapper.selectById(id);
            if (guide != null) { guide.setFavoriteCount(Math.max(0, guide.getFavoriteCount() - 1)); afterCommitSync(guide); }
        }
    }

    public List<GuideEntity> authoritativePublished(List<Long> ids) {
        if (ids.isEmpty()) return List.of();
        Map<Long, GuideEntity> guides = guideMapper.selectBatchIds(ids).stream()
                .filter(item -> "PUBLISHED".equals(item.getStatus()))
                .collect(Collectors.toMap(GuideEntity::getId, Function.identity()));
        return ids.stream().map(guides::get).filter(java.util.Objects::nonNull).toList();
    }

    private PageResult pageList(Long userId, List<Long> ids, int page, int size) {
        int safePage = Math.max(page, 1), safeSize = Math.min(Math.max(size, 1), 50);
        int from = Math.min((safePage - 1) * safeSize, ids.size());
        return pageFromIds(userId, ids.subList(from, Math.min(from + safeSize, ids.size())), ids.size(), safePage, safeSize);
    }

    private PageResult pageFromIds(Long userId, List<Long> ids, long total, int page, int size) {
        List<GuideEntity> guides = ids.isEmpty() ? List.of() : guideMapper.selectBatchIds(ids);
        Map<Long, GuideEntity> byId = guides.stream().collect(Collectors.toMap(GuideEntity::getId, Function.identity()));
        Set<Long> favorites = favoriteIds(userId, ids);
        List<GuideItem> items = new ArrayList<>();
        for (Long id : ids) {
            GuideEntity guide = byId.get(id);
            if (guide != null) items.add(itemDto(guide, favorites.contains(id), userId.equals(guide.getAuthorId())));
        }
        return new PageResult(items, total, page, size, (int) Math.ceil((double) total / size));
    }

    private Set<Long> favoriteIds(Long userId, List<Long> ids) {
        if (ids.isEmpty()) return Set.of();
        return new HashSet<>(favoriteMapper.selectList(Wrappers.<GuideFavoriteEntity>lambdaQuery()
                .eq(GuideFavoriteEntity::getUserId, userId).in(GuideFavoriteEntity::getGuideId, ids))
                .stream().map(GuideFavoriteEntity::getGuideId).toList());
    }
    private boolean isFavorited(Long userId, Long id) { return !favoriteIds(userId, List.of(id)).isEmpty(); }
    private GuideEntity requireGuide(Long id) { GuideEntity guide = guideMapper.selectById(id); if (guide == null) throw new IllegalArgumentException("攻略不存在"); return guide; }
    private GuideEntity requireOwned(Long userId, Long id) { GuideEntity guide = requireGuide(id); if (!userId.equals(guide.getAuthorId())) throw new IllegalArgumentException("无权操作该攻略"); return guide; }

    private static void apply(GuideEntity guide, SaveRequest request) {
        guide.setTitle(request.title().trim()); guide.setSummary(request.summary().trim()); guide.setContent(request.content().trim());
        guide.setDestination(request.destination().trim()); guide.setDays(request.days());
        guide.setTags(String.join(",", GuideSearchService.parseTags(request.tags())));
        guide.setCoverUrl(request.coverUrl() == null || request.coverUrl().isBlank() ? null : request.coverUrl().trim());
        guide.setStatus(request.status());
    }
    private static GuideItem itemDto(GuideEntity g, boolean favorited, boolean owner) { return new GuideItem(g.getId(), g.getAuthorId(), g.getTitle(), g.getSummary(), g.getDestination(), g.getDays(), GuideSearchService.parseTags(g.getTags()), g.getCoverUrl(), g.getStatus(), g.getViewCount(), g.getFavoriteCount(), g.getCreatedAt(), g.getUpdatedAt(), g.getPublishedAt(), favorited, owner); }
    private static GuideDetail detailDto(GuideEntity g, boolean favorited, boolean owner) { return new GuideDetail(g.getId(), g.getAuthorId(), g.getTitle(), g.getSummary(), g.getContent(), g.getDestination(), g.getDays(), GuideSearchService.parseTags(g.getTags()), g.getCoverUrl(), g.getStatus(), g.getViewCount(), g.getFavoriteCount(), g.getCreatedAt(), g.getUpdatedAt(), g.getPublishedAt(), favorited, owner); }
    private void afterCommitSync(GuideEntity guide) { indexService.sync(guide); }
}
