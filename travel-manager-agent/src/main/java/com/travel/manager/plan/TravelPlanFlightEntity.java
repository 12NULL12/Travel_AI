package com.travel.manager.plan;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("travel_plan_flight")
public class TravelPlanFlightEntity {
  @TableId private Long id;
  private Long userId;
  private Long planId;
  private String flightNumber;
  private String airlineName;
  private String departureAirport;
  private String arrivalAirport;
  private LocalDateTime departureAt;
  private LocalDateTime arrivalAt;
  private String cabinClass;
  private String bookingStatus;
  private LocalDateTime createdAt;
  private LocalDateTime updatedAt;

  public Long getId() {
    return id;
  }

  public Long getUserId() {
    return userId;
  }

  public Long getPlanId() {
    return planId;
  }

  public String getFlightNumber() {
    return flightNumber;
  }

  public String getAirlineName() {
    return airlineName;
  }

  public String getDepartureAirport() {
    return departureAirport;
  }

  public String getArrivalAirport() {
    return arrivalAirport;
  }

  public LocalDateTime getDepartureAt() {
    return departureAt;
  }

  public LocalDateTime getArrivalAt() {
    return arrivalAt;
  }

  public String getCabinClass() {
    return cabinClass;
  }

  public String getBookingStatus() {
    return bookingStatus;
  }

  public void setUserId(Long v) {
    userId = v;
  }

  public void setPlanId(Long v) {
    planId = v;
  }

  public void setFlightNumber(String v) {
    flightNumber = v;
  }

  public void setAirlineName(String v) {
    airlineName = v;
  }

  public void setDepartureAirport(String v) {
    departureAirport = v;
  }

  public void setArrivalAirport(String v) {
    arrivalAirport = v;
  }

  public void setDepartureAt(LocalDateTime v) {
    departureAt = v;
  }

  public void setArrivalAt(LocalDateTime v) {
    arrivalAt = v;
  }

  public void setCabinClass(String v) {
    cabinClass = v;
  }

  public void setBookingStatus(String v) {
    bookingStatus = v;
  }

  public void setCreatedAt(LocalDateTime v) {
    createdAt = v;
  }

  public void setUpdatedAt(LocalDateTime v) {
    updatedAt = v;
  }
}
