package com.travel.manager.plan;

import com.travel.manager.auth.CurrentUser;
import com.travel.manager.plan.TravelBookingModels.*;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/travel-bookings")
public class TravelBookingController {
  private final TravelBookingService service;

  public TravelBookingController(TravelBookingService service) {
    this.service = service;
  }

  @GetMapping
  public BookingOverview list() {
    return service.list(CurrentUser.id());
  }

  @PostMapping("/hotels")
  public HotelView createHotel(@Valid @RequestBody HotelRequest r) {
    return service.createHotel(CurrentUser.id(), r);
  }

  @PutMapping("/hotels/{id}")
  public HotelView updateHotel(@PathVariable Long id, @Valid @RequestBody HotelRequest r) {
    return service.updateHotel(CurrentUser.id(), id, r);
  }

  @DeleteMapping("/hotels/{id}")
  public void deleteHotel(@PathVariable Long id) {
    service.deleteHotel(CurrentUser.id(), id);
  }

  @PostMapping("/flights")
  public FlightView createFlight(@Valid @RequestBody FlightRequest r) {
    return service.createFlight(CurrentUser.id(), r);
  }

  @PutMapping("/flights/{id}")
  public FlightView updateFlight(@PathVariable Long id, @Valid @RequestBody FlightRequest r) {
    return service.updateFlight(CurrentUser.id(), id, r);
  }

  @DeleteMapping("/flights/{id}")
  public void deleteFlight(@PathVariable Long id) {
    service.deleteFlight(CurrentUser.id(), id);
  }

  @PostMapping("/trains")
  public TrainView createTrain(@Valid @RequestBody TrainRequest r) {
    return service.createTrain(CurrentUser.id(), r);
  }

  @PutMapping("/trains/{id}")
  public TrainView updateTrain(@PathVariable Long id, @Valid @RequestBody TrainRequest r) {
    return service.updateTrain(CurrentUser.id(), id, r);
  }

  @DeleteMapping("/trains/{id}")
  public void deleteTrain(@PathVariable Long id) {
    service.deleteTrain(CurrentUser.id(), id);
  }
}
