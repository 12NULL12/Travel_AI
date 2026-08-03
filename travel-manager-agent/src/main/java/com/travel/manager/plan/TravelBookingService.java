package com.travel.manager.plan;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.travel.manager.plan.TravelBookingModels.*;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TravelBookingService {
  private final TravelPlanHotelMapper hotelMapper;
  private final TravelPlanFlightMapper flightMapper;
  private final TravelPlanTrainMapper trainMapper;

  public TravelBookingService(
      TravelPlanHotelMapper hotelMapper,
      TravelPlanFlightMapper flightMapper,
      TravelPlanTrainMapper trainMapper) {
    this.hotelMapper = hotelMapper;
    this.flightMapper = flightMapper;
    this.trainMapper = trainMapper;
  }

  public BookingOverview list(Long userId) {
    var hotels =
        hotelMapper
            .selectList(
                Wrappers.<TravelPlanHotelEntity>lambdaQuery()
                    .eq(TravelPlanHotelEntity::getUserId, userId)
                    .in(TravelPlanHotelEntity::getBookingStatus, "BOOKED", "COMPLETED")
                    .orderByDesc(TravelPlanHotelEntity::getCheckInDate))
            .stream()
            .map(this::view)
            .toList();
    var flights =
        flightMapper
            .selectList(
                Wrappers.<TravelPlanFlightEntity>lambdaQuery()
                    .eq(TravelPlanFlightEntity::getUserId, userId)
                    .in(TravelPlanFlightEntity::getBookingStatus, "BOOKED", "COMPLETED")
                    .orderByDesc(TravelPlanFlightEntity::getDepartureAt))
            .stream()
            .map(this::view)
            .toList();
    var trains =
        trainMapper
            .selectList(
                Wrappers.<TravelPlanTrainEntity>lambdaQuery()
                    .eq(TravelPlanTrainEntity::getUserId, userId)
                    .in(TravelPlanTrainEntity::getBookingStatus, "BOOKED", "COMPLETED")
                    .orderByDesc(TravelPlanTrainEntity::getDepartureAt))
            .stream()
            .map(this::view)
            .toList();
    return new BookingOverview(hotels, flights, trains);
  }

  @Transactional
  public HotelView createHotel(Long userId, HotelRequest r) {
    validate(r);
    var e = new TravelPlanHotelEntity();
    apply(e, r);
    e.setUserId(userId);
    var now = LocalDateTime.now();
    e.setCreatedAt(now);
    e.setUpdatedAt(now);
    hotelMapper.insert(e);
    return view(e);
  }

  @Transactional
  public HotelView updateHotel(Long userId, Long id, HotelRequest r) {
    validate(r);
    var e = hotel(userId, id);
    apply(e, r);
    e.setUpdatedAt(LocalDateTime.now());
    hotelMapper.updateById(e);
    return view(e);
  }

  @Transactional
  public void deleteHotel(Long userId, Long id) {
    hotelMapper.deleteById(hotel(userId, id).getId());
  }

  @Transactional
  public FlightView createFlight(Long userId, FlightRequest r) {
    validate(r);
    var e = new TravelPlanFlightEntity();
    apply(e, r);
    e.setUserId(userId);
    var now = LocalDateTime.now();
    e.setCreatedAt(now);
    e.setUpdatedAt(now);
    flightMapper.insert(e);
    return view(e);
  }

  @Transactional
  public FlightView updateFlight(Long userId, Long id, FlightRequest r) {
    validate(r);
    var e = flight(userId, id);
    apply(e, r);
    e.setUpdatedAt(LocalDateTime.now());
    flightMapper.updateById(e);
    return view(e);
  }

  @Transactional
  public void deleteFlight(Long userId, Long id) {
    flightMapper.deleteById(flight(userId, id).getId());
  }

  @Transactional
  public TrainView createTrain(Long userId, TrainRequest r) {
    validate(r);
    var e = new TravelPlanTrainEntity();
    apply(e, r);
    e.setUserId(userId);
    var now = LocalDateTime.now();
    e.setCreatedAt(now);
    e.setUpdatedAt(now);
    trainMapper.insert(e);
    return view(e);
  }

  @Transactional
  public TrainView updateTrain(Long userId, Long id, TrainRequest r) {
    validate(r);
    var e = train(userId, id);
    apply(e, r);
    e.setUpdatedAt(LocalDateTime.now());
    trainMapper.updateById(e);
    return view(e);
  }

  @Transactional
  public void deleteTrain(Long userId, Long id) {
    trainMapper.deleteById(train(userId, id).getId());
  }

  private TravelPlanHotelEntity hotel(Long u, Long id) {
    var e =
        hotelMapper.selectOne(
            Wrappers.<TravelPlanHotelEntity>lambdaQuery()
                .eq(TravelPlanHotelEntity::getId, id)
                .eq(TravelPlanHotelEntity::getUserId, u));
    if (e == null) throw new IllegalArgumentException("酒店记录不存在");
    return e;
  }

  private TravelPlanFlightEntity flight(Long u, Long id) {
    var e =
        flightMapper.selectOne(
            Wrappers.<TravelPlanFlightEntity>lambdaQuery()
                .eq(TravelPlanFlightEntity::getId, id)
                .eq(TravelPlanFlightEntity::getUserId, u));
    if (e == null) throw new IllegalArgumentException("航班记录不存在");
    return e;
  }

  private TravelPlanTrainEntity train(Long u, Long id) {
    var e =
        trainMapper.selectOne(
            Wrappers.<TravelPlanTrainEntity>lambdaQuery()
                .eq(TravelPlanTrainEntity::getId, id)
                .eq(TravelPlanTrainEntity::getUserId, u));
    if (e == null) throw new IllegalArgumentException("高铁票记录不存在");
    return e;
  }

  private static void validate(HotelRequest r) {
    if (!r.checkOutDate().isAfter(r.checkInDate()))
      throw new IllegalArgumentException("离店日期必须晚于入住日期");
  }

  private static void validate(FlightRequest r) {
    if (!r.arrivalAt().isAfter(r.departureAt())) throw new IllegalArgumentException("抵达时间必须晚于起飞时间");
  }

  private static void validate(TrainRequest r) {
    if (!r.arrivalAt().isAfter(r.departureAt())) throw new IllegalArgumentException("到达时间必须晚于出发时间");
  }

  private static void apply(TravelPlanHotelEntity e, HotelRequest r) {
    e.setHotelName(r.hotelName().trim());
    e.setLocation(r.location().trim());
    e.setCheckInDate(r.checkInDate());
    e.setCheckOutDate(r.checkOutDate());
    e.setRooms(r.rooms());
    e.setGuests(r.guests());
    e.setBookingStatus(r.bookingStatus());
  }

  private static void apply(TravelPlanFlightEntity e, FlightRequest r) {
    e.setFlightNumber(r.flightNumber().trim());
    e.setAirlineName(trim(r.airlineName()));
    e.setDepartureAirport(r.departureAirport().trim());
    e.setArrivalAirport(r.arrivalAirport().trim());
    e.setDepartureAt(r.departureAt());
    e.setArrivalAt(r.arrivalAt());
    e.setCabinClass(trim(r.cabinClass()));
    e.setBookingStatus(r.bookingStatus());
  }

  private static void apply(TravelPlanTrainEntity e, TrainRequest r) {
    e.setTrainNumber(r.trainNumber().trim());
    e.setDepartureStation(r.departureStation().trim());
    e.setArrivalStation(r.arrivalStation().trim());
    e.setDepartureAt(r.departureAt());
    e.setArrivalAt(r.arrivalAt());
    e.setSeatClass(trim(r.seatClass()));
    e.setBookingStatus(r.bookingStatus());
  }

  private HotelView view(TravelPlanHotelEntity e) {
    return new HotelView(
        e.getId(),
        e.getPlanId(),
        e.getHotelName(),
        e.getLocation(),
        e.getCheckInDate(),
        e.getCheckOutDate(),
        e.getRooms(),
        e.getGuests(),
        e.getBookingStatus());
  }

  private FlightView view(TravelPlanFlightEntity e) {
    return new FlightView(
        e.getId(),
        e.getPlanId(),
        e.getFlightNumber(),
        e.getAirlineName(),
        e.getDepartureAirport(),
        e.getArrivalAirport(),
        e.getDepartureAt(),
        e.getArrivalAt(),
        e.getCabinClass(),
        e.getBookingStatus());
  }

  private TrainView view(TravelPlanTrainEntity e) {
    return new TrainView(
        e.getId(),
        e.getPlanId(),
        e.getTrainNumber(),
        e.getDepartureStation(),
        e.getArrivalStation(),
        e.getDepartureAt(),
        e.getArrivalAt(),
        e.getSeatClass(),
        e.getBookingStatus());
  }

  private static String trim(String s) {
    return s == null ? null : s.trim();
  }
}
