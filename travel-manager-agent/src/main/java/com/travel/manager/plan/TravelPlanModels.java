package com.travel.manager.plan;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class TravelPlanModels {
  private TravelPlanModels() {}

  private static final String STATUS = "PLANNED|BOOKED|CANCELLED|COMPLETED";

  public record PreviewRequest(@NotBlank @Size(max = 100) String sessionId) {}

  public record HotelItem(
      @NotBlank @Size(max = 200) String hotelName,
      @NotBlank @Size(max = 300) String location,
      @NotNull LocalDate checkInDate,
      @NotNull LocalDate checkOutDate,
      @NotNull @Min(1) @Max(100) Integer rooms,
      @NotNull @Min(1) @Max(1000) Integer guests,
      @NotBlank @Pattern(regexp = STATUS) String bookingStatus) {}

  public record FlightItem(
      @NotBlank @Size(max = 30) String flightNumber,
      @Size(max = 100) String airlineName,
      @NotBlank @Size(max = 200) String departureAirport,
      @NotBlank @Size(max = 200) String arrivalAirport,
      @NotNull LocalDateTime departureAt,
      @NotNull LocalDateTime arrivalAt,
      @Size(max = 50) String cabinClass,
      @NotBlank @Pattern(regexp = STATUS) String bookingStatus) {}

  public record TrainItem(
      @NotBlank @Size(max = 30) String trainNumber,
      @NotBlank @Size(max = 100) String departureStation,
      @NotBlank @Size(max = 100) String arrivalStation,
      @NotNull LocalDateTime departureAt,
      @NotNull LocalDateTime arrivalAt,
      @Size(max = 50) String seatClass,
      @NotBlank @Pattern(regexp = STATUS) String bookingStatus) {}

  public record SaveRequest(
      @NotBlank @Size(max = 100) String sessionId,
      @NotBlank @Size(max = 100) String title,
      @NotBlank @Size(max = 200) String destination,
      @NotNull @Min(1) @Max(365) Integer days,
      @NotBlank @Size(max = 500) String summary,
      @NotBlank @Size(max = 100000) String content,
      @Valid @NotNull List<HotelItem> hotels,
      @Valid @NotNull List<FlightItem> flights,
      @Valid @NotNull List<TrainItem> trains) {}

  public record PlanSummary(
      Long id,
      String title,
      String destination,
      Integer days,
      String summary,
      Integer hotelCount,
      Integer flightCount,
      Integer trainCount,
      LocalDateTime createdAt,
      LocalDateTime updatedAt) {}

  public record PlanView(
      Long id,
      String sessionId,
      String title,
      String destination,
      Integer days,
      String summary,
      String content,
      List<HotelItem> hotels,
      List<FlightItem> flights,
      List<TrainItem> trains,
      LocalDateTime createdAt,
      LocalDateTime updatedAt) {}
}
