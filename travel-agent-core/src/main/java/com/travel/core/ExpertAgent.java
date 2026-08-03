package com.travel.core;

import reactor.core.publisher.Flux;

public interface ExpertAgent {

    String name();

    Flux<ExpertEvent> invoke(String task);
}
