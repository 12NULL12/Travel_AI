package com.travel.commons.model;

import io.agentscope.core.model.DashScopeChatModel;
import io.agentscope.core.model.Model;

/**
 * LLM 模型工厂。统一构建 DashScope (通义千问) 模型。
 * <p>
 * 使用 all-in-one 依赖自带的 DashScope 支持，无需额外 SDK。
 */
public final class ModelFactory {

    private ModelFactory() {}

    /**
     * 构建 DashScope 聊天模型。
     *
     * @param apiKey    DashScope API Key
     * @param modelName 模型名，如 qwen-plus / qwen-max / qwen3-max
     */
    public static Model build(String apiKey, String modelName) {
        return DashScopeChatModel.builder()
                .apiKey(apiKey)
                .modelName(modelName)
                .stream(true)
                .build();
    }
}
