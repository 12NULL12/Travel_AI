package com.travel.flight.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record FlightOffer(
        String flightNumber,
        String airlineCode,
        String airlineName,
        String departureAirportCode,
        String departureAirportName,
        String departureTerminal,
        LocalDateTime departureTime,
        String arrivalAirportCode,
        String arrivalAirportName,
        String arrivalTerminal,
        LocalDateTime arrivalTime,
        String duration,
        int stops,
        String cabinClass,
        BigDecimal price,
        String currency) {
}
