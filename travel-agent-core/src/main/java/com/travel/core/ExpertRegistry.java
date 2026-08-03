package com.travel.core;

import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class ExpertRegistry {

    private final Map<String, ExpertAgent> experts;

    public ExpertRegistry(Collection<ExpertAgent> experts) {
        this.experts = experts.stream().collect(Collectors.toUnmodifiableMap(ExpertAgent::name, Function.identity()));
    }

    public ExpertAgent get(String name) {
        ExpertAgent expert = experts.get(name);
        if (expert == null) {
            throw new IllegalArgumentException("未注册专家智能体: " + name);
        }
        return expert;
    }

    public boolean contains(String name) {
        return experts.containsKey(name);
    }
}
