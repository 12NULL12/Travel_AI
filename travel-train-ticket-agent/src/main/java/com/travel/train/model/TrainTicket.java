package com.travel.train.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record TrainTicket(
        String trainCode,
        LocalDate departureDate,
        LocalDate arrivalDate,
        String fromStation,
        String toStation,
        LocalTime departureTime,
        LocalTime arrivalTime,
        String duration,
        List<SeatAvailability> seats) {

    public record SeatAvailability(String seatName, String availability, String price) {
    }
}
