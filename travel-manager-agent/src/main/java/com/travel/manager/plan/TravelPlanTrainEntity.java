package com.travel.manager.plan;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("travel_plan_train")
public class TravelPlanTrainEntity {
  @TableId private Long id;
  private Long userId;
  private Long planId;
  private String trainNumber;
  private String departureStation;
  private String arrivalStation;
  private LocalDateTime departureAt;
  private LocalDateTime arrivalAt;
  private String seatClass;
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

  public String getTrainNumber() {
    return trainNumber;
  }

  public String getDepartureStation() {
    return departureStation;
  }

  public String getArrivalStation() {
    return arrivalStation;
  }

  public LocalDateTime getDepartureAt() {
    return departureAt;
  }

  public LocalDateTime getArrivalAt() {
    return arrivalAt;
  }

  public String getSeatClass() {
    return seatClass;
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

  public void setTrainNumber(String v) {
    trainNumber = v;
  }

  public void setDepartureStation(String v) {
    departureStation = v;
  }

  public void setArrivalStation(String v) {
    arrivalStation = v;
  }

  public void setDepartureAt(LocalDateTime v) {
    departureAt = v;
  }

  public void setArrivalAt(LocalDateTime v) {
    arrivalAt = v;
  }

  public void setSeatClass(String v) {
    seatClass = v;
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
