package com.travel.core;

import reactor.core.publisher.Flux;

public final class ExpertInvoker {

    private final ExpertRegistry registry;

    public ExpertInvoker(ExpertRegistry registry) {
        this.registry = registry;
    }

    public Flux<ExpertEvent> invoke(String expertName, String task) {
        return Flux.defer(() -> registry.get(expertName).invoke(task));
    }
}
