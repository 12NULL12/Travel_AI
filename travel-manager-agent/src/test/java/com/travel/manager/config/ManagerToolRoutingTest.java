package com.travel.manager.config;

import com.travel.core.SkillDescriptor;
import com.travel.core.SkillRegistry;
import com.travel.manager.intent.RouteDecision;
import com.travel.manager.tools.DelegationTools;
import com.travel.manager.tools.GuideTools;
import io.agentscope.core.tool.Toolkit;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ManagerToolRoutingTest {

    private final SkillRegistry registry = new SkillRegistry(List.of(
            skill("route", "call_route_planner"),
            skill("itinerary", "call_itinerary_planner"),
            skill("train", "call_train_ticket_planner"),
            skill("flight", "call_flight_ticket_planner"),
            skill("hotel", "call_hotel_search_link"),
            skill("guide", "search_travel_guides")));

    @Test
    void constrainedTrainRouteRegistersOnlyTrainTool() {
        RouteDecision decision = new RouteDecision(true, List.of("train"), List.of(), "");

        Set<String> skillIds = ManagerAgentConfig.effectiveSkillIds(registry, decision);
        Toolkit toolkit = toolkit(skillIds);

        assertThat(skillIds).containsExactly("train");
        assertThat(toolkit.getToolNames()).containsExactly("call_train_ticket_planner");
    }

    @Test
    void constrainedEmptyRouteRegistersNoBusinessTools() {
        RouteDecision decision = new RouteDecision(true, List.of(), List.of(), "");

        Set<String> skillIds = ManagerAgentConfig.effectiveSkillIds(registry, decision);
        Toolkit toolkit = toolkit(skillIds);

        assertThat(skillIds).isEmpty();
        assertThat(toolkit.getToolNames()).isEmpty();
    }

    @Test
    void unconstrainedRouteRegistersAllAvailableTools() {
        Set<String> skillIds = ManagerAgentConfig.effectiveSkillIds(registry, RouteDecision.unconstrained());
        Toolkit toolkit = toolkit(skillIds);

        assertThat(toolkit.getToolNames()).containsExactlyInAnyOrder(
                "call_route_planner", "call_itinerary_planner", "call_train_ticket_planner",
                "call_flight_ticket_planner", "call_hotel_search_link", "search_travel_guides");
    }

    private Toolkit toolkit(Set<String> skillIds) {
        Toolkit toolkit = new Toolkit();
        ManagerAgentConfig.registerTools(toolkit, skillIds,
                new DelegationTools(null, null, null, ignored -> { }, ignored -> { }),
                new GuideTools(null, null));
        registry.validateToolNames(skillIds, toolkit.getToolNames());
        return toolkit;
    }

    private static SkillDescriptor skill(String id, String toolName) {
        return SkillDescriptor.available(id, id, id, SkillDescriptor.Type.TOOL, toolName);
    }
}
