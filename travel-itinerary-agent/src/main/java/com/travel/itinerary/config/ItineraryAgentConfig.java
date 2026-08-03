package com.travel.itinerary.config;

import com.travel.commons.Prompts;
import com.travel.commons.TravelConstants;
import com.travel.commons.model.ModelFactory;
import com.travel.core.ExpertAgent;
import com.travel.itinerary.expert.ItineraryExpertAgent;
import io.agentscope.core.ReActAgent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ItineraryAgentConfig {

    @Bean
    public ExpertAgent itineraryExpertAgent(@Value("${agentscope.dashscope.api-key}") String apiKey,
                                            @Value("${travel.model.name:qwen-plus}") String modelName) {
        return new ItineraryExpertAgent(this, apiKey, modelName);
    }

    public ReActAgent createItineraryAgent(String apiKey, String modelName) {
        return ReActAgent.builder()
                .name(TravelConstants.ITINERARY_PLANNER)
                .sysPrompt(Prompts.agent(TravelConstants.ITINERARY_PLANNER))
                .model(ModelFactory.build(apiKey, modelName))
                .maxIters(3)
                .build();
    }
}
