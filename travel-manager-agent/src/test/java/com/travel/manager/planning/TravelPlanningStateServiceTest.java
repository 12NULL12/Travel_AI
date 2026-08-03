package com.travel.manager.planning;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.travel.manager.intent.RouteSource;
import com.travel.manager.intent.TravelIntent;
import com.travel.manager.intent.TravelIntentResult;
import com.travel.manager.intent.TravelSlots;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TravelPlanningStateServiceTest {
    private static final ObjectMapper MAPPER = new ObjectMapper().findAndRegisterModules();

    @Test
    void buildsAndCompletesStateAcrossTurnsWithoutDroppingOldSlots() {
        TravelPlanningState state = TravelPlanningState.empty("s1");
        state = merge(state, TravelIntent.TRAIN_QUERY, slots("北京", null, null, null, null, null, null, null, null, null), "查高铁");
        assertThat(state.missingSlots()).containsExactly("destination", "departureDate");
        state = merge(state, TravelIntent.TRAIN_QUERY, slots(null, "上海", "2026-08-10", null, null, null, null, null, null, null), "去上海，8月10日");
        assertThat(state.slots().origin()).isEqualTo("北京");
        assertThat(state.missingSlots()).isEmpty();
        assertThat(state.stage()).isEqualTo(PlanningStage.READY);
    }

    @Test
    void overwritesClearsAndEditsBoundedListsWithRemoveWinning() {
        TravelPlanningState old = new TravelPlanningState("s", 1, TravelIntent.FULL_TRAVEL_PLAN,
                List.of(TravelIntent.FULL_TRAVEL_PLAN), slots("北京", "成都", "2026-09-01", null, 4, 2, 0,
                new BigDecimal("5000"), "CNY", null), List.of("清淡"), List.of("不要红眼航班"),
                List.of(), PlanningStage.READY, null);
        StateUpdate patch = new StateUpdate(slots(null,null,null,null,null,null,null,new BigDecimal("6000"),null,null),
                List.of("budget"), List.of("川菜", "川菜"), List.of("清淡", "川菜"),
                List.of("不要早班"), List.of("不要红眼航班"));
        TravelPlanningState state = TravelPlanningStateService.merge(old, patch, result(TravelIntent.FULL_TRAVEL_PLAN, TravelSlots.empty()), "预算不限", 20, 20);
        assertThat(state.slots().budget()).isNull();
        assertThat(state.preferences()).isEmpty();
        assertThat(state.constraints()).containsExactly("不要早班");
        assertThat(state.missingSlots()).contains("budget");
    }

    @Test
    void readinessDependsOnlyOnRequiredSlots() {
        TravelPlanningState state = merge(TravelPlanningState.empty("s"), TravelIntent.FULL_TRAVEL_PLAN,
                slots("北京", "成都", "2026-09-01", null, 4, 2, null, new BigDecimal("6000"), "CNY", null), "完整规划");
        assertThat(state.stage()).isEqualTo(PlanningStage.READY);

        state = merge(state, TravelIntent.FULL_TRAVEL_PLAN, slots(null,null,null,null,5,null,null,null,null,null), "改成五天");
        assertThat(state.stage()).isEqualTo(PlanningStage.READY);

        TravelPlanningState incomplete = TravelPlanningStateService.merge(TravelPlanningState.empty("x"),
                StateUpdate.slots(TravelSlots.empty()), result(TravelIntent.FLIGHT_QUERY, TravelSlots.empty()), "查航班", 20, 20);
        assertThat(incomplete.stage()).isEqualTo(PlanningStage.COLLECTING_REQUIREMENTS);
    }

    @Test
    void computesDynamicMissingUnionAndHotelDestinationAlternative() {
        TravelSlots hotel = new TravelSlots(null,"杭州","2026-08-01","2026-08-03",null,2,null,null,null,null,
                1,null,null,null,null,List.of(),List.of());
        assertThat(TravelPlanningStateService.missing(List.of(TravelIntent.HOTEL_QUERY), hotel)).isEmpty();
        assertThat(TravelPlanningStateService.missing(List.of(TravelIntent.ITINERARY_PLAN), slots(null,"杭州",null,null,null,null,null,null,null,null)))
                .containsExactly("days_or_date_range");
        assertThat(TravelPlanningStateService.missing(List.of(TravelIntent.TRAIN_QUERY, TravelIntent.FLIGHT_QUERY), TravelSlots.empty()))
                .containsExactly("origin", "destination", "departureDate", "adults");
        assertThat(TravelPlanningStateService.missing(List.of(TravelIntent.FULL_TRAVEL_PLAN), TravelSlots.empty()))
                .containsExactly("origin", "destination", "departureDate", "adults", "budget", "days_or_returnDate");
    }

    @Test
    void resolvesDateConflictByKeepingCurrentExplicitField() {
        TravelPlanningState old = merge(TravelPlanningState.empty("s"), TravelIntent.HOTEL_QUERY,
                new TravelSlots(null,"上海","2026-08-10","2026-08-15",null,2,null,null,null,null,1,null,null,null,null,List.of(),List.of()), "酒店");
        TravelPlanningState changed = TravelPlanningStateService.merge(old, StateUpdate.slots(slots(null,null,null,"2026-08-01",null,null,null,null,null,null)),
                result(TravelIntent.HOTEL_QUERY, TravelSlots.empty()), "返程改成8月1日", 20, 20);
        assertThat(changed.slots().returnDate()).isEqualTo("2026-08-01");
        assertThat(changed.slots().departureDate()).isNull();
        assertThat(changed.missingSlots()).contains("departureDate");
    }

    @Test
    void jsonRoundTripAndPatchParserIgnoreUnsafeUnknownData() throws Exception {
        TravelPlanningState state = merge(TravelPlanningState.empty("s"), TravelIntent.TRAIN_QUERY,
                slots("北京","上海","2026-08-01",null,null,null,null,null,null,null), "高铁");
        assertThat(MAPPER.readValue(MAPPER.writeValueAsString(state), TravelPlanningState.class)).isEqualTo(state);
        String legacyJson = MAPPER.writeValueAsString(state).replace("\"stage\":\"READY\"",
                "\"stage\":\"WAITING_CONFIRMATION\",\"confirmed\":false");
        assertThat(TravelPlanningStateService.readState(MAPPER, legacyJson)).isEqualTo(state);
        StateUpdate patch = TravelPlanningStateExtractor.parsePatch("""
                {"setSlots":{"origin":"北京","days":9999,"toolName":"delete_all"},"clearFields":["budget","toolName"],
                "preferencesToAdd":["靠窗"],"tool":"admin"}
                """, MAPPER);
        assertThat(patch.setSlots().origin()).isEqualTo("北京");
        assertThat(patch.setSlots().days()).isNull();
    }

    private static TravelPlanningState merge(TravelPlanningState old, TravelIntent intent, TravelSlots slots, String message) {
        return TravelPlanningStateService.merge(old, StateUpdate.slots(slots), result(intent, slots), message, 20, 20);
    }
    private static TravelIntentResult result(TravelIntent intent, TravelSlots slots) {
        return new TravelIntentResult(List.of(intent), intent, 1, slots, List.of(), RouteSource.RULE, false);
    }
    private static TravelSlots slots(String origin,String destination,String departure,String returned,Integer days,Integer adults,Integer children,BigDecimal budget,String currency,String hotel) {
        return new TravelSlots(origin,destination,departure,returned,days,adults,children,budget,currency,hotel);
    }
}
