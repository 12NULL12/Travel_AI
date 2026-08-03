package com.travel.manager.plan;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class TravelBookingModels {
  private TravelBookingModels() {}

  public record HotelRequest(
      @NotBlank @Size(max = 200) String hotelName,
      @NotBlank @Size(max = 300) String location,
      @NotNull LocalDate checkInDate,
      @NotNull LocalDate checkOutDate,
      @NotNull @Min(1) @Max(100) Integer rooms,
      @NotNull @Min(1) @Max(1000) Integer guests,
      @NotBlank @Pattern(regexp = "BOOKED|COMPLETED") String bookingStatus) {}

  public record FlightRequest(
      @NotBlank @Size(max = 30) String flightNumber,
      @Size(max = 100) String airlineName,
      @NotBlank @Size(max = 200) String departureAirport,
      @NotBlank @Size(max = 200) String arrivalAirport,
      @NotNull LocalDateTime departureAt,
      @NotNull LocalDateTime arrivalAt,
      @Size(max = 50) String cabinClass,
      @NotBlank @Pattern(regexp = "BOOKED|COMPLETED") String bookingStatus) {}

  public record TrainRequest(
      @NotBlank @Size(max = 30) String trainNumber,
      @NotBlank @Size(max = 100) String departureStation,
      @NotBlank @Size(max = 100) String arrivalStation,
      @NotNull LocalDateTime departureAt,
      @NotNull LocalDateTime arrivalAt,
      @Size(max = 50) String seatClass,
      @NotBlank @Pattern(regexp = "BOOKED|COMPLETED") String bookingStatus) {}

  public record HotelView(
      Long id,
      Long planId,
      String hotelName,
      String location,
      LocalDate checkInDate,
      LocalDate checkOutDate,
      Integer rooms,
      Integer guests,
      String bookingStatus) {}

  public record FlightView(
      Long id,
      Long planId,
      String flightNumber,
      String airlineName,
      String departureAirport,
      String arrivalAirport,
      LocalDateTime departureAt,
      LocalDateTime arrivalAt,
      String cabinClass,
      String bookingStatus) {}

  public record TrainView(
      Long id,
      Long planId,
      String trainNumber,
      String departureStation,
      String arrivalStation,
      LocalDateTime departureAt,
      LocalDateTime arrivalAt,
      String seatClass,
      String bookingStatus) {}

  public record BookingOverview(
      java.util.List<HotelView> hotels,
      java.util.List<FlightView> flights,
      java.util.List<TrainView> trains) {}
}
