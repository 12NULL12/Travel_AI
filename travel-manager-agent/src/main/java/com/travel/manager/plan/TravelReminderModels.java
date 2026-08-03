package com.travel.manager.plan;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class TravelReminderModels {
  private TravelReminderModels() {}

  public record HotelReminder(
      Long id, String hotelName, String location, LocalDate checkInDate, LocalDate checkOutDate) {}

  public record FlightReminder(
      Long id,
      String flightNumber,
      String departureAirport,
      String arrivalAirport,
      LocalDateTime departureAt) {}

  public record TrainReminder(
      Long id,
      String trainNumber,
      String departureStation,
      String arrivalStation,
      LocalDateTime departureAt) {}

  public record ReminderResponse(
      boolean show,
      List<HotelReminder> hotels,
      List<FlightReminder> flights,
      List<TrainReminder> trains) {}
}
