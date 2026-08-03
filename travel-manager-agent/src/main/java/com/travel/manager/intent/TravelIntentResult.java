package com.travel.manager.intent;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

public record TravelIntentResult(
        List<TravelIntent> intents,
        TravelIntent primaryIntent,
        double confidence,
        TravelSlots slots,
        List<String> missingSlots,
        RouteSource routeSource,
        boolean requiresClarification) {

    private static final List<String> ALLOWED_MISSING_SLOTS = List.of(
            "origin", "destination", "departureDate", "returnDate", "days",
            "adults", "children", "budget", "currency", "hotelLocation", "rooms",
            "transportPreference", "accommodationPreference", "foodPreference", "pace", "interests", "avoid");

    public TravelIntentResult {
        LinkedHashSet<TravelIntent> normalized = new LinkedHashSet<>();
        if (intents != null) intents.stream().filter(i -> i != null && i != TravelIntent.UNKNOWN).forEach(normalized::add);
        if (normalized.isEmpty()) normalized.add(TravelIntent.UNKNOWN);
        intents = List.copyOf(normalized);
        primaryIntent = primaryIntent != null && intents.contains(primaryIntent) ? primaryIntent : intents.get(0);
        confidence = Double.isFinite(confidence) ? Math.max(0, Math.min(1, confidence)) : 0;
        slots = slots == null ? TravelSlots.empty() : slots;
        LinkedHashSet<String> missing = new LinkedHashSet<>();
        if (missingSlots != null) missingSlots.stream().filter(ALLOWED_MISSING_SLOTS::contains).forEach(missing::add);
        missingSlots = List.copyOf(new ArrayList<>(missing));
        routeSource = routeSource == null ? RouteSource.FALLBACK : routeSource;
    }

    public static TravelIntentResult fallback() {
        return new TravelIntentResult(List.of(TravelIntent.UNKNOWN), TravelIntent.UNKNOWN, 0,
                TravelSlots.empty(), List.of(), RouteSource.FALLBACK, false);
    }
}
