package com.travel.manager.plan;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDate;
import java.time.LocalDateTime;

@TableName("travel_plan_hotel")
public class TravelPlanHotelEntity {
  @TableId private Long id;
  private Long userId;
  private Long planId;
  private String hotelName;
  private String location;
  private LocalDate checkInDate;
  private LocalDate checkOutDate;
  private Integer rooms;
  private Integer guests;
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

  public String getHotelName() {
    return hotelName;
  }

  public String getLocation() {
    return location;
  }

  public LocalDate getCheckInDate() {
    return checkInDate;
  }

  public LocalDate getCheckOutDate() {
    return checkOutDate;
  }

  public Integer getRooms() {
    return rooms;
  }

  public Integer getGuests() {
    return guests;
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

  public void setHotelName(String v) {
    hotelName = v;
  }

  public void setLocation(String v) {
    location = v;
  }

  public void setCheckInDate(LocalDate v) {
    checkInDate = v;
  }

  public void setCheckOutDate(LocalDate v) {
    checkOutDate = v;
  }

  public void setRooms(Integer v) {
    rooms = v;
  }

  public void setGuests(Integer v) {
    guests = v;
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
