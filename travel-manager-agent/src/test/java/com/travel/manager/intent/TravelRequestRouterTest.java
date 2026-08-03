package com.travel.manager.intent;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.travel.core.SkillDescriptor;
import com.travel.core.SkillRegistry;
import com.travel.manager.planning.PlanningStage;
import com.travel.manager.planning.TravelPlanningState;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TravelRequestRouterTest {

    @Test
    void constrainsSingleIntentToBackendMappedSkill() {
        RouteDecision decision = decide(result(List.of(TravelIntent.TRAIN_QUERY), 1, RouteSource.RULE), allAvailable());
        assertThat(decision.constrained()).isTrue();
        assertThat(decision.allowedSkillIds()).containsExactly("train");
        assertThat(decision.systemMessage()).contains("服务端可信路由决策", "[train]", "不得调用其他能力");
    }

    @Test
    void allowsMappedSetForMultipleIntents() {
        RouteDecision decision = decide(result(List.of(TravelIntent.TRAIN_QUERY, TravelIntent.ITINERARY_PLAN),
                0.9, RouteSource.LLM), allAvailable());
        assertThat(decision.allowedSkillIds()).containsExactly("train", "itinerary");
    }

    @Test
    void removesUnavailableCapabilityAndRequiresTruthfulDisclosure() {
        SkillRegistry registry = new SkillRegistry(List.of(
                available("train"), unavailable("flight", "未配置 API Key")));
        RouteDecision decision = decide(result(List.of(TravelIntent.TRAIN_QUERY, TravelIntent.FLIGHT_QUERY),
                1, RouteSource.RULE), registry);
        assertThat(decision.allowedSkillIds()).containsExactly("train");
        assertThat(decision.unavailableSkillIds()).containsExactly("flight");
        assertThat(decision.systemMessage()).contains("不得尝试调用或虚构结果");
    }

    @Test
    void doesNotConstrainLowConfidenceUnknownOrFallback() {
        assertThat(decide(result(List.of(TravelIntent.HOTEL_QUERY), 0.64, RouteSource.LLM), allAvailable()).constrained()).isFalse();
        assertThat(decide(TravelIntentResult.fallback(), allAvailable()).constrained()).isFalse();
    }

    @Test
    void planFinalizeDoesNotClaimPersistence() {
        RouteDecision decision = decide(result(List.of(TravelIntent.PLAN_FINALIZE), 1, RouteSource.RULE), allAvailable());
        assertThat(decision.constrained()).isTrue();
        assertThat(decision.allowedSkillIds()).isEmpty();
        assertThat(decision.systemMessage()).contains("没有 Manager 入库工具", "不得声称已经生成、修改或保存入库");
    }

    @Test
    void fullPlanAllowsAllAvailableRelevantSkills() {
        RouteDecision decision = decide(result(List.of(TravelIntent.FULL_TRAVEL_PLAN), 1, RouteSource.RULE), allAvailable());
        assertThat(decision.allowedSkillIds()).containsExactly("itinerary", "route", "train", "flight", "hotel", "guide");
    }

    @Test
    void onlyValidatedSlotSchemaCanEnterConstraint() {
        TravelSlots slots = new TravelSlots("北京", "上海", "2026-08-01", "bad", 3, 2, 0,
                new BigDecimal("5000"), "CNY", "外滩");
        TravelIntentResult result = new TravelIntentResult(List.of(TravelIntent.TRAIN_QUERY), TravelIntent.TRAIN_QUERY,
                1, slots, List.of(), RouteSource.RULE, false);
        RouteDecision decision = TravelRequestRouter.decide(result, allAvailable(), true, 0.65, new ObjectMapper());
        assertThat(decision.systemMessage()).contains("\"origin\":\"北京\"", "\"days\":3")
                .doesNotContain("toolName", "\"returnDate\"");
    }

    @Test
    void planningStateBlocksOnlyMissingFieldsAndAllowsCompletePlans() {
        TravelIntentResult train = result(List.of(TravelIntent.TRAIN_QUERY), 1, RouteSource.RULE);
        TravelPlanningState missing = state(List.of(TravelIntent.TRAIN_QUERY), List.of("departureDate"), PlanningStage.COLLECTING_REQUIREMENTS);
        RouteDecision blocked = TravelRequestRouter.decide(train, missing, allAvailable(), true, 0.65, new ObjectMapper());
        assertThat(blocked.allowedSkillIds()).isEmpty();
        assertThat(blocked.systemMessage()).contains("只追问这些缺失字段", "不授权调用任何工具能力");

        TravelPlanningState completeTrain = state(List.of(TravelIntent.TRAIN_QUERY), List.of(), PlanningStage.READY);
        assertThat(TravelRequestRouter.decide(train, completeTrain, allAvailable(), true, 0.65, new ObjectMapper()).allowedSkillIds())
                .containsExactly("train");

        TravelIntentResult full = result(List.of(TravelIntent.FULL_TRAVEL_PLAN), 1, RouteSource.RULE);
        TravelPlanningState ready = state(List.of(TravelIntent.FULL_TRAVEL_PLAN), List.of(), PlanningStage.READY);
        assertThat(TravelRequestRouter.decide(full, ready, allAvailable(), true, 0.65, new ObjectMapper()).allowedSkillIds())
                .containsExactly("itinerary", "route", "train", "flight", "hotel", "guide");
    }

    private static TravelPlanningState state(List<TravelIntent> intents, List<String> missing, PlanningStage stage) {
        return new TravelPlanningState("s", 1, intents.get(0), intents, TravelSlots.empty(), List.of(), List.of(),
                missing, stage, LocalDateTime.now());
    }

    private static RouteDecision decide(TravelIntentResult result, SkillRegistry registry) {
        return TravelRequestRouter.decide(result, registry, true, 0.65, new ObjectMapper());
    }

    private static TravelIntentResult result(List<TravelIntent> intents, double confidence, RouteSource source) {
        return new TravelIntentResult(intents, intents.get(0), confidence, TravelSlots.empty(), List.of(), source, false);
    }

    private static SkillRegistry allAvailable() {
        return new SkillRegistry(List.of(available("route"), available("itinerary"), available("train"),
                available("flight"), available("hotel"), available("guide")));
    }

    private static SkillDescriptor available(String id) {
        return SkillDescriptor.available(id, id, id, SkillDescriptor.Type.TOOL, "call_" + id);
    }

    private static SkillDescriptor unavailable(String id, String reason) {
        return SkillDescriptor.unavailable(id, id, id, SkillDescriptor.Type.TOOL, "call_" + id, reason);
    }
}
