package com.travel.manager.plan;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.travel.commons.Prompts;
import com.travel.commons.model.ModelFactory;
import com.travel.manager.history.ChatHistoryModels.MessageItem;
import com.travel.manager.history.ChatHistoryService;
import com.travel.manager.plan.TravelPlanModels.*;
import io.agentscope.core.ReActAgent;
import io.agentscope.core.message.Msg;
import io.agentscope.core.message.MsgRole;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TravelPlanService {
  private final TravelPlanMapper mapper;
  private final TravelPlanHotelMapper hotelMapper;
  private final TravelPlanFlightMapper flightMapper;
  private final TravelPlanTrainMapper trainMapper;
  private final ChatHistoryService historyService;
  private final ObjectMapper objectMapper;
  private final String apiKey;
  private final String modelName;

  public TravelPlanService(
      TravelPlanMapper mapper,
      TravelPlanHotelMapper hotelMapper,
      TravelPlanFlightMapper flightMapper,
      TravelPlanTrainMapper trainMapper,
      ChatHistoryService historyService,
      ObjectMapper objectMapper,
      @Value("${agentscope.dashscope.api-key}") String apiKey,
      @Value("${travel.model.name:qwen-plus}") String modelName) {
    this.mapper = mapper;
    this.hotelMapper = hotelMapper;
    this.flightMapper = flightMapper;
    this.trainMapper = trainMapper;
    this.historyService = historyService;
    this.objectMapper = objectMapper;
    this.apiKey = apiKey;
    this.modelName = modelName;
  }

  public PlanView preview(Long userId, String sessionId) {
    List<MessageItem> messages = historyService.listMessages(userId, sessionId);
    if (messages.isEmpty()) throw new IllegalArgumentException("当前对话没有可整理的旅游内容");
    StringBuilder context = new StringBuilder("以下是完整旅游对话，请以其中最后形成的详细方案为主，并用前文已确认的信息补全：\n\n");
    messages.forEach(
        i ->
            context
                .append("===== ")
                .append(i.role())
                .append(" =====\n")
                .append(i.content())
                .append("\n\n"));
    ReActAgent agent =
        ReActAgent.builder()
            .name("travel-plan-finalizer")
            .sysPrompt(Prompts.agent("travel-plan-finalizer"))
            .model(ModelFactory.build(apiKey, modelName))
            .maxIters(3)
            .build();
    Msg response =
        agent
            .call(Msg.builder().role(MsgRole.USER).textContent(context.toString()).build())
            .block();
    String detailedContent = findLatestDetailedPlan(messages);
    return parsePreview(
        sessionId, response == null ? "" : response.getTextContent(), detailedContent);
  }

  @Transactional
  public PlanView create(Long userId, SaveRequest request) {
    historyService.listMessages(userId, request.sessionId());
    validateItems(request);
    TravelPlanEntity entity = new TravelPlanEntity();
    apply(entity, request);
    entity.setUserId(userId);
    LocalDateTime now = LocalDateTime.now();
    entity.setCreatedAt(now);
    entity.setUpdatedAt(now);
    mapper.insert(entity);
    replaceItems(userId, entity.getId(), request, now);
    return view(entity, request.hotels(), request.flights(), request.trains());
  }

  @Transactional
  public PlanView update(Long userId, Long id, SaveRequest request) {
    TravelPlanEntity entity = requireOwned(userId, id);
    validateItems(request);
    apply(entity, request);
    entity.setUpdatedAt(LocalDateTime.now());
    mapper.updateById(entity);
    deleteItems(id);
    replaceItems(userId, id, request, entity.getUpdatedAt());
    return view(entity, request.hotels(), request.flights(), request.trains());
  }

  public List<PlanSummary> list(Long userId) {
    return mapper
        .selectList(
            Wrappers.<TravelPlanEntity>lambdaQuery()
                .eq(TravelPlanEntity::getUserId, userId)
                .orderByDesc(TravelPlanEntity::getUpdatedAt))
        .stream()
        .map(
            e ->
                new PlanSummary(
                    e.getId(),
                    e.getTitle(),
                    e.getDestination(),
                    e.getDays(),
                    e.getSummary(),
                    countHotels(e.getId()),
                    countFlights(e.getId()),
                    countTrains(e.getId()),
                    e.getCreatedAt(),
                    e.getUpdatedAt()))
        .toList();
  }

  public PlanView detail(Long userId, Long id) {
    TravelPlanEntity e = requireOwned(userId, id);
    return view(e, hotels(id), flights(id), trains(id));
  }

  @Transactional
  public void delete(Long userId, Long id) {
    requireOwned(userId, id);
    deleteItems(id);
    mapper.deleteById(id);
  }

  private PlanView parsePreview(String sessionId, String text, String detailedContent) {
    try {
      int start = text.indexOf('{'), end = text.lastIndexOf('}');
      if (start < 0 || end <= start) throw new IllegalArgumentException("AI 未返回有效计划");
      JsonNode n = objectMapper.readTree(text.substring(start, end + 1));
      int days = n.path("days").asInt(0);
      if (days < 1 || days > 365) throw new IllegalArgumentException("AI 返回的旅游天数无效");
      List<HotelItem> hotels = new ArrayList<>();
      for (JsonNode x : n.path("hotels"))
        hotels.add(
            new HotelItem(
                required(x, "hotelName", 200),
                required(x, "location", 300),
                LocalDate.parse(required(x, "checkInDate", 10)),
                LocalDate.parse(required(x, "checkOutDate", 10)),
                x.path("rooms").asInt(1),
                x.path("guests").asInt(1),
                status(x)));
      List<FlightItem> flights = new ArrayList<>();
      for (JsonNode x : n.path("flights"))
        flights.add(
            new FlightItem(
                required(x, "flightNumber", 30),
                optional(x, "airlineName", 100),
                required(x, "departureAirport", 200),
                required(x, "arrivalAirport", 200),
                LocalDateTime.parse(required(x, "departureAt", 19)),
                LocalDateTime.parse(required(x, "arrivalAt", 19)),
                optional(x, "cabinClass", 50),
                status(x)));
      List<TrainItem> trains = new ArrayList<>();
      for (JsonNode x : n.path("trains"))
        trains.add(
            new TrainItem(
                required(x, "trainNumber", 30),
                required(x, "departureStation", 100),
                required(x, "arrivalStation", 100),
                LocalDateTime.parse(required(x, "departureAt", 19)),
                LocalDateTime.parse(required(x, "arrivalAt", 19)),
                optional(x, "seatClass", 50),
                status(x)));
      String generatedContent = required(n, "content", 100000);
      String finalContent = preserveDetailedContent(generatedContent, detailedContent);
      SaveRequest r =
          new SaveRequest(
              sessionId,
              required(n, "title", 100),
              required(n, "destination", 200),
              days,
              required(n, "summary", 500),
              finalContent,
              hotels,
              flights,
              trains);
      validateItems(r);
      return new PlanView(
          null,
          sessionId,
          r.title(),
          r.destination(),
          days,
          r.summary(),
          r.content(),
          hotels,
          flights,
          trains,
          null,
          null);
    } catch (IllegalArgumentException e) {
      throw e;
    } catch (Exception e) {
      throw new IllegalArgumentException("AI 旅游计划整理失败，请稍后重试");
    }
  }

  private static String findLatestDetailedPlan(List<MessageItem> messages) {
    for (int i = messages.size() - 1; i >= 0; i--) {
      MessageItem message = messages.get(i);
      if (!"assistant".equals(message.role())) continue;

      String content = trim(message.content());
      if (isDetailedPlan(content)) return content;
    }
    return null;
  }

  private static boolean isDetailedPlan(String content) {
    if (content == null || content.length() < 500) return false;

    boolean hasDaySection =
        content.matches("(?s).*(第[一二三四五六七八九十0-9]+天|Day\\s*[0-9]+).*");
    int timeSections = 0;
    for (String marker : List.of("上午", "中午", "下午", "晚上")) {
      if (content.contains(marker)) timeSections++;
    }
    return hasDaySection || timeSections >= 3;
  }

  private static String preserveDetailedContent(String generatedContent, String detailedContent) {
    if (detailedContent == null || detailedContent.isBlank()) return generatedContent;

    int minimumAcceptableLength = (int) (detailedContent.length() * 0.8);
    return generatedContent.length() >= minimumAcceptableLength
        ? generatedContent
        : detailedContent;
  }

  private void replaceItems(Long userId, Long planId, SaveRequest r, LocalDateTime now) {
    r.hotels()
        .forEach(
            x -> {
              TravelPlanHotelEntity e = new TravelPlanHotelEntity();
              e.setUserId(userId);
              e.setPlanId(planId);
              e.setHotelName(x.hotelName().trim());
              e.setLocation(x.location().trim());
              e.setCheckInDate(x.checkInDate());
              e.setCheckOutDate(x.checkOutDate());
              e.setRooms(x.rooms());
              e.setGuests(x.guests());
              e.setBookingStatus(x.bookingStatus());
              e.setCreatedAt(now);
              e.setUpdatedAt(now);
              hotelMapper.insert(e);
            });
    r.flights()
        .forEach(
            x -> {
              TravelPlanFlightEntity e = new TravelPlanFlightEntity();
              e.setUserId(userId);
              e.setPlanId(planId);
              e.setFlightNumber(x.flightNumber().trim());
              e.setAirlineName(trim(x.airlineName()));
              e.setDepartureAirport(x.departureAirport().trim());
              e.setArrivalAirport(x.arrivalAirport().trim());
              e.setDepartureAt(x.departureAt());
              e.setArrivalAt(x.arrivalAt());
              e.setCabinClass(trim(x.cabinClass()));
              e.setBookingStatus(x.bookingStatus());
              e.setCreatedAt(now);
              e.setUpdatedAt(now);
              flightMapper.insert(e);
            });
    r.trains()
        .forEach(
            x -> {
              TravelPlanTrainEntity e = new TravelPlanTrainEntity();
              e.setUserId(userId);
              e.setPlanId(planId);
              e.setTrainNumber(x.trainNumber().trim());
              e.setDepartureStation(x.departureStation().trim());
              e.setArrivalStation(x.arrivalStation().trim());
              e.setDepartureAt(x.departureAt());
              e.setArrivalAt(x.arrivalAt());
              e.setSeatClass(trim(x.seatClass()));
              e.setBookingStatus(x.bookingStatus());
              e.setCreatedAt(now);
              e.setUpdatedAt(now);
              trainMapper.insert(e);
            });
  }

  private void deleteItems(Long id) {
    hotelMapper.delete(
        Wrappers.<TravelPlanHotelEntity>lambdaQuery().eq(TravelPlanHotelEntity::getPlanId, id));
    flightMapper.delete(
        Wrappers.<TravelPlanFlightEntity>lambdaQuery().eq(TravelPlanFlightEntity::getPlanId, id));
    trainMapper.delete(
        Wrappers.<TravelPlanTrainEntity>lambdaQuery().eq(TravelPlanTrainEntity::getPlanId, id));
  }

  private List<HotelItem> hotels(Long id) {
    return hotelMapper
        .selectList(
            Wrappers.<TravelPlanHotelEntity>lambdaQuery().eq(TravelPlanHotelEntity::getPlanId, id))
        .stream()
        .map(
            e ->
                new HotelItem(
                    e.getHotelName(),
                    e.getLocation(),
                    e.getCheckInDate(),
                    e.getCheckOutDate(),
                    e.getRooms(),
                    e.getGuests(),
                    e.getBookingStatus()))
        .toList();
  }

  private List<FlightItem> flights(Long id) {
    return flightMapper
        .selectList(
            Wrappers.<TravelPlanFlightEntity>lambdaQuery()
                .eq(TravelPlanFlightEntity::getPlanId, id))
        .stream()
        .map(
            e ->
                new FlightItem(
                    e.getFlightNumber(),
                    e.getAirlineName(),
                    e.getDepartureAirport(),
                    e.getArrivalAirport(),
                    e.getDepartureAt(),
                    e.getArrivalAt(),
                    e.getCabinClass(),
                    e.getBookingStatus()))
        .toList();
  }

  private List<TrainItem> trains(Long id) {
    return trainMapper
        .selectList(
            Wrappers.<TravelPlanTrainEntity>lambdaQuery().eq(TravelPlanTrainEntity::getPlanId, id))
        .stream()
        .map(
            e ->
                new TrainItem(
                    e.getTrainNumber(),
                    e.getDepartureStation(),
                    e.getArrivalStation(),
                    e.getDepartureAt(),
                    e.getArrivalAt(),
                    e.getSeatClass(),
                    e.getBookingStatus()))
        .toList();
  }

  private int countHotels(Long id) {
    return Math.toIntExact(
        hotelMapper.selectCount(
            Wrappers.<TravelPlanHotelEntity>lambdaQuery()
                .eq(TravelPlanHotelEntity::getPlanId, id)));
  }

  private int countFlights(Long id) {
    return Math.toIntExact(
        flightMapper.selectCount(
            Wrappers.<TravelPlanFlightEntity>lambdaQuery()
                .eq(TravelPlanFlightEntity::getPlanId, id)));
  }

  private int countTrains(Long id) {
    return Math.toIntExact(
        trainMapper.selectCount(
            Wrappers.<TravelPlanTrainEntity>lambdaQuery()
                .eq(TravelPlanTrainEntity::getPlanId, id)));
  }

  private static void validateItems(SaveRequest r) {
    r.hotels()
        .forEach(
            x -> {
              if (!x.checkOutDate().isAfter(x.checkInDate()))
                throw new IllegalArgumentException("酒店离店日期必须晚于入住日期");
            });
    r.flights()
        .forEach(
            x -> {
              if (!x.arrivalAt().isAfter(x.departureAt()))
                throw new IllegalArgumentException("航班抵达时间必须晚于起飞时间");
            });
    r.trains()
        .forEach(
            x -> {
              if (!x.arrivalAt().isAfter(x.departureAt()))
                throw new IllegalArgumentException("列车到达时间必须晚于出发时间");
            });
  }

  private TravelPlanEntity requireOwned(Long u, Long id) {
    TravelPlanEntity e =
        mapper.selectOne(
            Wrappers.<TravelPlanEntity>lambdaQuery()
                .eq(TravelPlanEntity::getId, id)
                .eq(TravelPlanEntity::getUserId, u));
    if (e == null) throw new IllegalArgumentException("旅游计划不存在");
    return e;
  }

  private static void apply(TravelPlanEntity e, SaveRequest r) {
    e.setSessionId(r.sessionId().trim());
    e.setTitle(r.title().trim());
    e.setDestination(r.destination().trim());
    e.setDays(r.days());
    e.setSummary(r.summary().trim());
    e.setContent(r.content().trim());
  }

  private static PlanView view(
      TravelPlanEntity e, List<HotelItem> h, List<FlightItem> f, List<TrainItem> t) {
    return new PlanView(
        e.getId(),
        e.getSessionId(),
        e.getTitle(),
        e.getDestination(),
        e.getDays(),
        e.getSummary(),
        e.getContent(),
        h,
        f,
        t,
        e.getCreatedAt(),
        e.getUpdatedAt());
  }

  private static String required(JsonNode n, String f, int max) {
    String v = n.path(f).asText("").trim();
    if (v.isBlank() || v.length() > max) throw new IllegalArgumentException("AI返回字段无效：" + f);
    return v;
  }

  private static String optional(JsonNode n, String f, int max) {
    String v = n.path(f).asText("").trim();
    return v.length() <= max ? v : "";
  }

  private static String status(JsonNode n) {
    String v = n.path("bookingStatus").asText("PLANNED");
    return List.of("PLANNED", "BOOKED", "CANCELLED", "COMPLETED").contains(v) ? v : "PLANNED";
  }

  private static String trim(String v) {
    return v == null ? null : v.trim();
  }
}
