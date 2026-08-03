package com.travel.manager.tools;

import com.travel.manager.guide.GuideEntity;
import com.travel.manager.guide.GuideSearchService;
import com.travel.manager.guide.GuideService;
import io.agentscope.core.tool.Tool;
import io.agentscope.core.tool.ToolParam;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.List;

public class GuideTools {
    private final GuideSearchService searchService;
    private final GuideService guideService;

    public GuideTools(GuideSearchService searchService, GuideService guideService) {
        this.searchService = searchService;
        this.guideService = guideService;
    }

    @Tool(name = "search_travel_guides", description = "搜索平台用户已发布的旅行攻略。适合查找目的地玩法、行程灵感和经验；不提供实时票价或实时交通信息。")
    public Mono<String> searchTravelGuides(
            @ToolParam(name = "keyword", description = "关键词，无则传空字符串") String keyword,
            @ToolParam(name = "destination", description = "目的地，无则传空字符串") String destination,
            @ToolParam(name = "days", description = "游玩天数，不限传0") int days,
            @ToolParam(name = "tags", description = "逗号分隔标签，无则传空字符串") String tags,
            @ToolParam(name = "limit", description = "返回数量，1到10") int limit) {
        return Mono.fromCallable(() -> {
            int safeLimit = Math.min(Math.max(limit, 1), 10);
            var result = searchService.search(keyword, destination, days > 0 ? days : null, tags, "relevance", 1, safeLimit);
            List<GuideEntity> guides = guideService.authoritativePublished(result.ids());
            if (guides.isEmpty()) return "未搜索到符合条件的已发布攻略。请如实告知用户无结果，不要虚构攻略。";
            StringBuilder text = new StringBuilder("已发布攻略搜索结果（非实时票价/交通信息）：\n");
            for (GuideEntity guide : guides) {
                text.append("- id=").append(guide.getId()).append("；标题=").append(guide.getTitle())
                        .append("；摘要=").append(guide.getSummary()).append("；目的地=").append(guide.getDestination())
                        .append("；天数=").append(guide.getDays()).append("；标签=").append(guide.getTags())
                        .append("；收藏数=").append(guide.getFavoriteCount()).append('\n');
            }
            return text.toString();
        }).subscribeOn(Schedulers.boundedElastic());
    }
}
