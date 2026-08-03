package com.travel.manager.config;

import com.travel.commons.ClasspathMarkdownLoader;
import com.travel.commons.Prompts;
import com.travel.commons.SkillMarkdown;
import com.travel.core.SkillDescriptor;
import com.travel.core.SkillRegistry;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TravelResourceIntegrityTest {

    private static final List<String> PROMPTS = List.of(
            "travel-manager", "route-planner", "itinerary-planner",
            "travel-plan-finalizer", "map-destination-detector", "user-profile-extractor",
            "conversation-summarizer", "travel-intent-classifier", "travel-planning-state-extractor");

    private static final List<SkillDescriptor> SKILLS = List.of(
            skill("route", "call_route_planner"),
            skill("itinerary", "call_itinerary_planner"),
            skill("train", "call_train_ticket_planner"),
            skill("flight", "call_flight_ticket_planner"),
            skill("hotel", "call_hotel_search_link"),
            skill("guide", "search_travel_guides"));

    @Test
    void allAgentPromptsArePresentAcrossModules() {
        PROMPTS.forEach(name -> assertThat(Prompts.agent(name)).as(name).isNotBlank());
    }

    @Test
    void registeredSkillsMatchTheirToolsAndClasspathResources() {
        SkillRegistry registry = new SkillRegistry(SKILLS);
        registry.validateToolNames(SKILLS.stream().map(SkillDescriptor::toolName).toList());

        assertThat(registry.descriptors()).hasSize(6);
        registry.descriptors().forEach(descriptor -> {
            assertThat(descriptor.resourcePath())
                    .isEqualTo("META-INF/travel/skills/" + descriptor.id() + "/SKILL.md");
            SkillMarkdown markdown = SkillMarkdown.load(descriptor.id(), descriptor.resourcePath());
            assertThat(markdown.description()).contains("调用");
            assertThat(markdown.body()).doesNotContain("name:", "description:", "---");
        });
    }

    @Test
    void managerPromptIncludesOnlyAvailableSkills() {
        SkillRegistry registry = new SkillRegistry(List.of(
                skill("route", "call_route_planner"),
                SkillDescriptor.unavailable(
                        "flight", "航班", "航班查询", SkillDescriptor.Type.TOOL,
                        "call_flight_ticket_planner", "测试不可用")));

        String prompt = ManagerAgentConfig.buildManagerPrompt(registry);

        assertThat(prompt).contains("# 路线规划");
        assertThat(prompt).doesNotContain("# 航班票务", "name: route");
    }

    @Test
    void managerPromptIncludesOnlyHardRoutedSkills() {
        SkillRegistry registry = new SkillRegistry(SKILLS);

        String prompt = ManagerAgentConfig.buildManagerPrompt(registry, List.of("train"));

        assertThat(prompt).contains("# 铁路票务");
        assertThat(prompt).doesNotContain("# 路线规划", "# 行程规划", "# 航班票务", "# 酒店查询", "# 旅行攻略");
    }

    private static SkillDescriptor skill(String id, String toolName) {
        return SkillDescriptor.available(id, id, id + " 能力", SkillDescriptor.Type.TOOL, toolName);
    }
}
