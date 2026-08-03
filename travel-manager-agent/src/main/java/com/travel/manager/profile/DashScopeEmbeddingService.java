package com.travel.manager.profile;

import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class DashScopeEmbeddingService implements EmbeddingService {
    private static final Logger log = LoggerFactory.getLogger(DashScopeEmbeddingService.class);
    private final RestClient client;
    private final boolean enabled;
    private final String apiKey;
    private final String model;
    private final int dimensions;

    public DashScopeEmbeddingService(RestClient.Builder builder,
                                     @Value("${travel.profile.embedding.enabled:false}") boolean enabled,
                                     @Value("${agentscope.dashscope.api-key:}") String apiKey,
                                     @Value("${travel.profile.embedding.base-url:https://dashscope.aliyuncs.com/compatible-mode/v1}") String baseUrl,
                                     @Value("${travel.profile.embedding.model:text-embedding-v3}") String model,
                                     @Value("${travel.profile.embedding.dimensions:1024}") int dimensions,
                                     @Value("${travel.profile.embedding.timeout:10s}") Duration timeout) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(timeout);
        requestFactory.setReadTimeout(timeout);
        this.client = builder.baseUrl(baseUrl).requestFactory(requestFactory).build();
        this.enabled = enabled;
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model;
        this.dimensions = dimensions;
    }

    @Override
    public Optional<List<Double>> embed(String text) {
        if (!enabled || apiKey.isBlank() || text == null || text.isBlank()) return Optional.empty();
        try {
            JsonNode response = client.post().uri("/embeddings")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                    .body(Map.of("model", model, "input", text, "dimensions", dimensions))
                    .retrieve().body(JsonNode.class);
            JsonNode values = response == null ? null : response.path("data").path(0).path("embedding");
            if (values == null || !values.isArray() || values.size() != dimensions) {
                throw new IllegalStateException("DashScope embedding 维度与配置不一致");
            }
            List<Double> vector = new ArrayList<>(dimensions);
            values.forEach(value -> vector.add(value.doubleValue()));
            return Optional.of(vector);
        } catch (RuntimeException exception) {
            log.warn("DashScope embedding 调用失败，将使用关键词能力", exception);
            return Optional.empty();
        }
    }
}
