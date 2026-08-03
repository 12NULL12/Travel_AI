package com.travel.manager.plan;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.travel.manager.plan.TravelReminderModels.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class TravelReminderService {
  private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
  private final TravelPlanHotelMapper hotels;
  private final TravelPlanFlightMapper flights;
  private final TravelPlanTrainMapper trains;
  private final StringRedisTemplate redis;

  public TravelReminderService(
      TravelPlanHotelMapper hotels,
      TravelPlanFlightMapper flights,
      TravelPlanTrainMapper trains,
      StringRedisTemplate redis) {
    this.hotels = hotels;
    this.flights = flights;
    this.trains = trains;
    this.redis = redis;
  }

  public ReminderResponse claim(Long userId) {
    LocalDate today = LocalDate.now(ZONE), last = today.plusDays(3);
    LocalDateTime start = today.atStartOfDay(), end = last.plusDays(1).atStartOfDay();
    String key = "travel:reminder:daily:" + userId + ":" + today;
    List<HotelReminder> h =
        hotels
            .selectList(
                Wrappers.<TravelPlanHotelEntity>lambdaQuery()
                    .eq(TravelPlanHotelEntity::getUserId, userId)
                    .eq(TravelPlanHotelEntity::getBookingStatus, "BOOKED")
                    .between(TravelPlanHotelEntity::getCheckInDate, today, last)
                    .orderByAsc(TravelPlanHotelEntity::getCheckInDate))
            .stream()
            .map(
                x ->
                    new HotelReminder(
                        x.getId(),
                        x.getHotelName(),
                        x.getLocation(),
                        x.getCheckInDate(),
                        x.getCheckOutDate()))
            .toList();
    List<FlightReminder> f =
        flights
            .selectList(
                Wrappers.<TravelPlanFlightEntity>lambdaQuery()
                    .eq(TravelPlanFlightEntity::getUserId, userId)
                    .eq(TravelPlanFlightEntity::getBookingStatus, "BOOKED")
                    .ge(TravelPlanFlightEntity::getDepartureAt, start)
                    .lt(TravelPlanFlightEntity::getDepartureAt, end)
                    .orderByAsc(TravelPlanFlightEntity::getDepartureAt))
            .stream()
            .map(
                x ->
                    new FlightReminder(
                        x.getId(),
                        x.getFlightNumber(),
                        x.getDepartureAirport(),
                        x.getArrivalAirport(),
                        x.getDepartureAt()))
            .toList();
    List<TrainReminder> t =
        trains
            .selectList(
                Wrappers.<TravelPlanTrainEntity>lambdaQuery()
                    .eq(TravelPlanTrainEntity::getUserId, userId)
                    .eq(TravelPlanTrainEntity::getBookingStatus, "BOOKED")
                    .ge(TravelPlanTrainEntity::getDepartureAt, start)
                    .lt(TravelPlanTrainEntity::getDepartureAt, end)
                    .orderByAsc(TravelPlanTrainEntity::getDepartureAt))
            .stream()
            .map(
                x ->
                    new TrainReminder(
                        x.getId(),
                        x.getTrainNumber(),
                        x.getDepartureStation(),
                        x.getArrivalStation(),
                        x.getDepartureAt()))
            .toList();
    if (h.isEmpty() && f.isEmpty() && t.isEmpty()) return empty();
    Duration ttl =
        Duration.ofSeconds(
            Math.max(
                1,
                ChronoUnit.SECONDS.between(
                    ZonedDateTime.now(ZONE), today.plusDays(1).atStartOfDay(ZONE))));
    if (!Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(key, "1", ttl))) return empty();
    return new ReminderResponse(true, h, f, t);
  }

  private static ReminderResponse empty() {
    return new ReminderResponse(false, List.of(), List.of(), List.of());
  }
}
