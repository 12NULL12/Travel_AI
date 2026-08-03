package com.travel.manager.config;

import com.travel.commons.Prompts;
import com.travel.commons.TravelConstants;
import com.travel.commons.model.ModelFactory;
import com.travel.core.ExpertAgent;
import com.travel.core.ExpertInvoker;
import com.travel.core.ExpertRegistry;
import com.travel.core.SkillDescriptor;
import com.travel.core.SkillRegistry;
import com.travel.flight.FlightTicketService;
import com.travel.manager.guide.GuideSearchService;
import com.travel.manager.guide.GuideService;
import com.travel.manager.intent.RouteDecision;
import com.travel.manager.tools.DelegationTools;
import com.travel.manager.tools.GuideTools;
import com.travel.manager.tools.RoutedDelegationTools;
import com.travel.train.TrainTicketService;
import io.agentscope.core.ReActAgent;
import io.agentscope.core.tool.Toolkit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Scope;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

@Configuration
public class ManagerAgentConfig {

    private static final Logger log = LoggerFactory.getLogger(ManagerAgentConfig.class);

    @Bean
    public ExpertRegistry expertRegistry(List<ExpertAgent> experts) {
        return new ExpertRegistry(experts);
    }

    @Bean
    public ExpertInvoker expertInvoker(ExpertRegistry registry) {
        return new ExpertInvoker(registry);
    }

    @Bean
    public SkillRegistry skillRegistry(ExpertRegistry expertRegistry, FlightTicketService flightTicketService) {
        SkillRegistry registry = new SkillRegistry(List.of(
                expertSkill("route", "路线规划", "道路交通路线与天气查询", "call_route_planner",
                        TravelConstants.ROUTE_PLANNER, expertRegistry),
                expertSkill("itinerary", "行程规划", "多日游玩行程与时间安排", "call_itinerary_planner",
                        TravelConstants.ITINERARY_PLANNER, expertRegistry),
                SkillDescriptor.available("train", "铁路票务", "真实铁路车次、票价与余票查询",
                        SkillDescriptor.Type.TOOL, "call_train_ticket_planner"),
                flightTicketService.isAvailable()
                        ? SkillDescriptor.available("flight", "航班票务", "国内航班与舱位报价查询",
                                SkillDescriptor.Type.TOOL, "call_flight_ticket_planner")
                        : SkillDescriptor.unavailable("flight", "航班票务", "国内航班与舱位报价查询",
                                SkillDescriptor.Type.TOOL, "call_flight_ticket_planner",
                                flightTicketService.unavailableReason()),
                SkillDescriptor.available("hotel", "酒店查询", "整理酒店条件并生成外部查询入口",
                        SkillDescriptor.Type.TOOL, "call_hotel_search_link"),
                SkillDescriptor.available("guide", "旅行攻略", "搜索平台已发布旅行攻略",
                        SkillDescriptor.Type.TOOL, "search_travel_guides")));
        registry.descriptors().forEach(
                descriptor -> com.travel.commons.SkillMarkdown.load(descriptor.id(), descriptor.resourcePath()));
        return registry;
    }

    @Bean
    @Scope("prototype")
    public ReActAgent managerAgent(@Value("${agentscope.dashscope.api-key}") String apiKey,
                                   @Value("${travel.model.name:qwen-plus}") String modelName,
                                   ExpertInvoker expertInvoker,
                                   TrainTicketService trainTicketService,
                                   FlightTicketService flightTicketService,
                                   GuideSearchService guideSearchService,
                                   GuideService guideService,
                                   SkillRegistry skillRegistry) {
        return createManagerAgent(apiKey, modelName, expertInvoker, trainTicketService, flightTicketService,
                guideSearchService, guideService, skillRegistry, RouteDecision.unconstrained(),
                status -> { }, chunk -> { });
    }

    public ReActAgent createManagerAgent(String apiKey,
                                         String modelName,
                                         ExpertInvoker expertInvoker,
                                         TrainTicketService trainTicketService,
                                         FlightTicketService flightTicketService,
                                         GuideSearchService guideSearchService,
                                         GuideService guideService,
                                         SkillRegistry skillRegistry,
                                         RouteDecision routeDecision,
                                         Consumer<String> statusSink,
                                         Consumer<String> childChunkSink) {
        Set<String> enabledSkillIds = effectiveSkillIds(skillRegistry, routeDecision);
        DelegationTools delegationTools = new DelegationTools(
                expertInvoker, trainTicketService, flightTicketService, statusSink, childChunkSink);
        Toolkit toolkit = new Toolkit();
        registerTools(toolkit, enabledSkillIds, delegationTools, new GuideTools(guideSearchService, guideService));
        skillRegistry.validateToolNames(enabledSkillIds, toolkit.getToolNames());
        String systemPrompt = buildManagerPrompt(skillRegistry, enabledSkillIds);
        log.info("manager 智能体已就绪：模型={}, 代码级允许能力={}, 实际工具={}",
                modelName, enabledSkillIds, toolkit.getToolNames());
        return ReActAgent.builder()
                .name(TravelConstants.TRAVEL_MANAGER)
                .sysPrompt(systemPrompt)
                .model(ModelFactory.build(apiKey, modelName))
                .toolkit(toolkit)
                .maxIters(20)
                .build();
    }

    static Set<String> effectiveSkillIds(SkillRegistry registry, RouteDecision decision) {
        Set<String> available = registry.availableDescriptors().stream()
                .map(SkillDescriptor::id)
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
        if (decision == null || !decision.constrained()) {
            return Set.copyOf(available);
        }
        LinkedHashSet<String> selected = new LinkedHashSet<>();
        for (String skillId : decision.allowedSkillIds()) {
            registry.get(skillId);
            if (available.contains(skillId)) {
                selected.add(skillId);
            }
        }
        return Set.copyOf(selected);
    }

    static void registerTools(Toolkit toolkit,
                              Set<String> skillIds,
                              DelegationTools delegationTools,
                              GuideTools guideTools) {
        for (String skillId : skillIds) {
            switch (skillId) {
                case "route" -> toolkit.registerTool(new RoutedDelegationTools.RouteTool(delegationTools));
                case "itinerary" -> toolkit.registerTool(new RoutedDelegationTools.ItineraryTool(delegationTools));
                case "train" -> toolkit.registerTool(new RoutedDelegationTools.TrainTool(delegationTools));
                case "flight" -> toolkit.registerTool(new RoutedDelegationTools.FlightTool(delegationTools));
                case "hotel" -> toolkit.registerTool(new RoutedDelegationTools.HotelTool(delegationTools));
                case "guide" -> toolkit.registerTool(guideTools);
                default -> throw new IllegalArgumentException("没有对应工具注册器的 Skill: " + skillId);
            }
        }
    }

    static String buildManagerPrompt(SkillRegistry skillRegistry) {
        return buildManagerPrompt(skillRegistry, skillRegistry.availableDescriptors().stream()
                .map(SkillDescriptor::id).toList());
    }

    static String buildManagerPrompt(SkillRegistry skillRegistry, Collection<String> skillIds) {
        Set<String> selected = Set.copyOf(skillIds);
        StringBuilder prompt = new StringBuilder(Prompts.agent(TravelConstants.TRAVEL_MANAGER));
        for (SkillDescriptor descriptor : skillRegistry.availableDescriptors()) {
            if (!selected.contains(descriptor.id())) continue;
            var skill = com.travel.commons.SkillMarkdown.load(descriptor.id(), descriptor.resourcePath());
            prompt.append("\n\n").append(skill.body());
        }
        return prompt.toString();
    }

    private static SkillDescriptor expertSkill(String id,
                                               String displayName,
                                               String description,
                                               String toolName,
                                               String expertName,
                                               ExpertRegistry expertRegistry) {
        if (!expertRegistry.contains(expertName)) {
            return SkillDescriptor.unavailable(id, displayName, description, SkillDescriptor.Type.EXPERT,
                    toolName, "未注册专家智能体: " + expertName);
        }
        return SkillDescriptor.available(id, displayName, description, SkillDescriptor.Type.EXPERT, toolName);
    }
}
