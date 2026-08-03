package com.travel.manager.intent;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashSet;
import java.util.List;

public record TravelSlots(
        String origin,
        String destination,
        String departureDate,
        String returnDate,
        Integer days,
        Integer adults,
        Integer children,
        BigDecimal budget,
        String currency,
        String hotelLocation,
        Integer rooms,
        String transportPreference,
        String accommodationPreference,
        String foodPreference,
        String pace,
        List<String> interests,
        List<String> avoid) {

    public TravelSlots {
        origin = text(origin, 100);
        destination = text(destination, 100);
        departureDate = date(departureDate);
        returnDate = date(returnDate);
        days = positive(days, 365);
        adults = positive(adults, 100);
        children = nonNegative(children, 100);
        budget = budget == null || budget.signum() < 0 || budget.compareTo(new BigDecimal("100000000")) > 0
                ? null : budget.stripTrailingZeros();
        currency = text(currency, 10);
        hotelLocation = text(hotelLocation, 150);
        rooms = positive(rooms, 50);
        transportPreference = text(transportPreference, 100);
        accommodationPreference = text(accommodationPreference, 100);
        foodPreference = text(foodPreference, 100);
        pace = text(pace, 50);
        interests = texts(interests, 20, 100);
        avoid = texts(avoid, 20, 100);
    }

    public TravelSlots(String origin, String destination, String departureDate, String returnDate,
                       Integer days, Integer adults, Integer children, BigDecimal budget,
                       String currency, String hotelLocation) {
        this(origin, destination, departureDate, returnDate, days, adults, children, budget, currency,
                hotelLocation, null, null, null, null, null, List.of(), List.of());
    }

    public static TravelSlots empty() {
        return new TravelSlots(null, null, null, null, null, null, null, null, null, null);
    }

    private static String text(String value, int maxLength) {
        if (value == null) return null;
        String normalized = value.trim();
        if (normalized.isEmpty() || normalized.length() > maxLength || normalized.chars().anyMatch(Character::isISOControl)) {
            return null;
        }
        return normalized;
    }

    private static String date(String value) {
        String normalized = text(value, 10);
        if (normalized == null) return null;
        try {
            return LocalDate.parse(normalized).toString();
        } catch (DateTimeParseException ignored) {
            return null;
        }
    }

    private static Integer positive(Integer value, int max) {
        return value != null && value > 0 && value <= max ? value : null;
    }

    private static Integer nonNegative(Integer value, int max) {
        return value != null && value >= 0 && value <= max ? value : null;
    }

    private static List<String> texts(List<String> values, int maxItems, int maxLength) {
        if (values == null) return List.of();
        LinkedHashSet<String> normalized = new LinkedHashSet<>();
        for (String value : values) {
            String item = text(value, maxLength);
            if (item != null) normalized.add(item);
            if (normalized.size() == maxItems) break;
        }
        return List.copyOf(normalized);
    }
}
