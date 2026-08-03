package com.travel.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SkillRegistryTest {

    @Test
    void registersAndReturnsDescriptors() {
        SkillDescriptor route = SkillDescriptor.available(
                "route", "路线规划", "道路路线查询", SkillDescriptor.Type.EXPERT, "call_route_planner");
        SkillDescriptor flight = SkillDescriptor.unavailable(
                "flight", "航班票务", "航班报价查询", SkillDescriptor.Type.TOOL,
                "call_flight_ticket_planner", "未配置 API Key");

        SkillRegistry registry = new SkillRegistry(List.of(route, flight));

        assertThat(registry.get("route")).isEqualTo(route);
        assertThat(registry.descriptors()).containsExactly(flight, route);
        assertThat(registry.get("flight").unavailableReason()).isEqualTo("未配置 API Key");
    }

    @Test
    void rejectsDuplicateIds() {
        SkillDescriptor first = SkillDescriptor.available(
                "route", "路线规划", "道路路线查询", SkillDescriptor.Type.EXPERT, "call_route_planner");
        SkillDescriptor duplicate = SkillDescriptor.available(
                "route", "另一路线能力", "重复能力", SkillDescriptor.Type.TOOL, "other_route_tool");

        assertThatThrownBy(() -> new SkillRegistry(List.of(first, duplicate)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void validatesRegisteredToolsAgainstRuntimeTools() {
        SkillRegistry registry = new SkillRegistry(List.of(
                SkillDescriptor.available(
                        "route", "路线规划", "道路路线查询",
                        SkillDescriptor.Type.EXPERT, "call_route_planner"),
                SkillDescriptor.available(
                        "hotel", "酒店查询", "酒店入口",
                        SkillDescriptor.Type.TOOL, "call_hotel_search_link")));

        registry.validateToolNames(List.of("call_hotel_search_link", "call_route_planner"));

        assertThatThrownBy(() -> registry.validateToolNames(List.of("call_route_planner")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Skill 注册与 Manager 工具不一致");
    }

    @Test
    void validatesHardRoutedToolSubset() {
        SkillRegistry registry = new SkillRegistry(List.of(
                SkillDescriptor.available("train", "铁路票务", "铁路查询",
                        SkillDescriptor.Type.TOOL, "call_train_ticket_planner"),
                SkillDescriptor.available("hotel", "酒店查询", "酒店入口",
                        SkillDescriptor.Type.TOOL, "call_hotel_search_link")));

        registry.validateToolNames(List.of("train"), List.of("call_train_ticket_planner"));
        registry.validateToolNames(List.of(), List.of());

        assertThatThrownBy(() -> registry.validateToolNames(
                List.of("train"), List.of("call_train_ticket_planner", "call_hotel_search_link")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Skill 注册与 Manager 工具不一致");
    }
}
