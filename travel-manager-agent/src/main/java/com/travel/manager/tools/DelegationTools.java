package com.travel.manager.tools;

import com.travel.commons.TravelConstants;
import com.travel.core.ExpertEvent;
import com.travel.core.ExpertInvoker;
import com.travel.flight.FlightTicketService;
import com.travel.flight.model.FlightTicketQuery;
import com.travel.train.TrainTicketService;
import com.travel.train.model.TrainTicketQuery;
import io.agentscope.core.tool.Tool;
import io.agentscope.core.tool.ToolParam;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Mono;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.function.Consumer;

public class DelegationTools {

    private static final Logger log = LoggerFactory.getLogger(DelegationTools.class);
    private static final ZoneId SHANGHAI_ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("uuuu-MM-dd")
            .withResolverStyle(ResolverStyle.STRICT);
    private static final String CTRIP_HOTEL_URL = "https://hotels.ctrip.com/";

    private final ExpertInvoker expertInvoker;
    private final TrainTicketService trainTicketService;
    private final FlightTicketService flightTicketService;
    private final Consumer<String> statusSink;
    private final Consumer<String> childChunkSink;

    public DelegationTools(ExpertInvoker expertInvoker,
                           TrainTicketService trainTicketService,
                           FlightTicketService flightTicketService,
                           Consumer<String> statusSink,
                           Consumer<String> childChunkSink) {
        this.expertInvoker = expertInvoker;
        this.trainTicketService = trainTicketService;
        this.flightTicketService = flightTicketService;
        this.statusSink = statusSink;
        this.childChunkSink = childChunkSink;
    }

    @Tool(name = "call_route_planner",
            description = "调用【路线规划智能体 route-planner】处理道路交通路线规划和天气查询任务，"
                    + "如：两地距离/交通方式/耗时、高德地图路线查询、当前天气实况和天气预报；"
                    + "不用于查询火车车次、票价或余票。"
                    + "参数 task: 交给路线规划智能体的完整任务描述")
    public Mono<String> callRoutePlanner(
            @ToolParam(name = "task", description = "交给路线规划智能体的完整任务描述") String task) {
        return invoke(TravelConstants.ROUTE_PLANNER, task, "正在调用路线规划智能体……");
    }

    @Tool(name = "call_itinerary_planner",
            description = "调用【行程规划智能体 itinerary-planner】制定每日游玩行程，"
                    + "如：多日景点搭配、时间分配、餐饮住宿建议。"
                    + "参数 task: 交给行程规划智能体的完整任务描述")
    public Mono<String> callItineraryPlanner(
            @ToolParam(name = "task", description = "交给行程规划智能体的完整任务描述") String task) {
        return invoke(TravelConstants.ITINERARY_PLANNER, task, "正在调用行程规划智能体……");
    }

    @Tool(name = "call_train_ticket_planner",
            description = "查询真实铁路车票。必须传绝对日期、出发地、到达地；可按精确站点、车型、"
                    + "出发时间和到达时间过滤。返回全部符合条件的 MCP 真实数据，不由模型生成车票。")
    public Mono<String> callTrainTicketPlanner(
            @ToolParam(name = "departureDate", description = "出发日期，严格格式 yyyy-MM-dd") String departureDate,
            @ToolParam(name = "fromStation", description = "出发城市或具体车站") String fromStation,
            @ToolParam(name = "exactFromStation", description = "用户明确指定具体出发站时为 true；仅给城市时为 false") boolean exactFromStation,
            @ToolParam(name = "toStation", description = "到达城市或具体车站") String toStation,
            @ToolParam(name = "exactToStation", description = "用户明确指定具体到达站时为 true；仅给城市时为 false") boolean exactToStation,
            @ToolParam(name = "trainTypes", description = "车型字母组合：G=高铁/城际，D=动车，Z/T/K=普速；不限传空字符串") String trainTypes,
            @ToolParam(name = "departureTimeStart", description = "最早出发时间 HH:mm；不限传空字符串") String departureTimeStart,
            @ToolParam(name = "departureTimeEnd", description = "最晚出发时间 HH:mm；不限传空字符串") String departureTimeEnd,
            @ToolParam(name = "arrivalTimeStart", description = "最早到达时间 HH:mm；不限传空字符串") String arrivalTimeStart,
            @ToolParam(name = "arrivalTimeEnd", description = "最晚到达时间 HH:mm；如下午一点前到达传 13:00；不限传空字符串") String arrivalTimeEnd) {
        return Mono.defer(() -> {
            try {
                LocalDate date = LocalDate.parse(departureDate.trim(), DATE_FORMATTER);
                if (date.isBefore(LocalDate.now(SHANGHAI_ZONE))) {
                    return Mono.just("铁路票务查询参数无效：departureDate 不得早于 Asia/Shanghai 当天");
                }
                TrainTicketQuery query = new TrainTicketQuery(
                        date,
                        fromStation,
                        exactFromStation,
                        toStation,
                        exactToStation,
                        normalizeTrainFlags(trainTypes),
                        parseTime(departureTimeStart),
                        parseTime(departureTimeEnd),
                        parseTime(arrivalTimeStart),
                        parseTime(arrivalTimeEnd));
                statusSink.accept("正在查询真实铁路票务数据……");
                return trainTicketService.queryAndFormat(query, ZonedDateTime.now(SHANGHAI_ZONE))
                        .doOnNext(childChunkSink)
                        .doOnSuccess(ignored -> statusSink.accept("铁路票务查询完成"))
                        .onErrorResume(e -> {
                            log.error("铁路票务查询失败", e);
                            statusSink.accept("铁路票务查询失败");
                            return Mono.just("铁路票务查询失败：" + e.getMessage()
                                    + "。未生成任何车次、时刻、票价或余票数据。");
                        });
            } catch (DateTimeException | IllegalArgumentException e) {
                return Mono.just("铁路票务查询参数无效：" + e.getMessage());
            }
        });
    }

    @Tool(name = "call_flight_ticket_planner",
            description = "仅当用户明确要求查询机票、具体航班、起降时刻或航班价格时调用。"
                    + "泛化的路线、交通方案或多日行程不得调用。通过飞常准 MCP 查询国内航班和舱位报价；"
                    + "必须传绝对日期及出发/到达城市 IATA 三字码，支持机场、时间、航司、舱位和直飞过滤。")
    public Mono<String> callFlightTicketPlanner(
            @ToolParam(name = "departureDate", description = "出发日期，严格格式 yyyy-MM-dd") String departureDate,
            @ToolParam(name = "fromCityCode", description = "出发城市 IATA 三字码，如重庆 CKG、北京 BJS、上海 SHA") String fromCityCode,
            @ToolParam(name = "toCityCode", description = "到达城市 IATA 三字码，如北京 BJS；指定机场另传 exactToAirportCode") String toCityCode,
            @ToolParam(name = "exactFromAirportCode", description = "指定具体出发机场时传其 IATA 三字码，否则传空字符串") String exactFromAirportCode,
            @ToolParam(name = "exactToAirportCode", description = "指定具体到达机场时传其 IATA 三字码，否则传空字符串") String exactToAirportCode,
            @ToolParam(name = "departureTimeStart", description = "最早起飞时间 HH:mm；不限传空字符串") String departureTimeStart,
            @ToolParam(name = "departureTimeEnd", description = "最晚起飞时间 HH:mm；不限传空字符串") String departureTimeEnd,
            @ToolParam(name = "arrivalTimeStart", description = "最早到达时间 HH:mm；不限传空字符串") String arrivalTimeStart,
            @ToolParam(name = "arrivalTimeEnd", description = "最晚到达时间 HH:mm；不限传空字符串") String arrivalTimeEnd,
            @ToolParam(name = "airlineCode", description = "限定航司时传二字码，如 CA；不限传空字符串") String airlineCode,
            @ToolParam(name = "cabinClass", description = "E=经济舱、P=超级经济舱、B=商务舱、F=头等舱；默认 E") String cabinClass,
            @ToolParam(name = "directOnly", description = "只看直飞时为 true") boolean directOnly,
            @ToolParam(name = "adults", description = "成人数量，默认 1") int adults,
            @ToolParam(name = "children", description = "儿童数量，默认 0") int children) {
        return Mono.defer(() -> {
            try {
                LocalDate date = LocalDate.parse(departureDate.trim(), DATE_FORMATTER);
                if (date.isBefore(LocalDate.now(SHANGHAI_ZONE))) {
                    return Mono.just("航班查询参数无效：departureDate 不得早于 Asia/Shanghai 当天");
                }
                FlightTicketQuery query = new FlightTicketQuery(
                        date,
                        fromCityCode,
                        toCityCode,
                        exactFromAirportCode,
                        exactToAirportCode,
                        parseTime(departureTimeStart),
                        parseTime(departureTimeEnd),
                        parseTime(arrivalTimeStart),
                        parseTime(arrivalTimeEnd),
                        airlineCode,
                        cabinClass,
                        directOnly,
                        adults <= 0 ? 1 : adults,
                        Math.max(0, children));
                statusSink.accept("正在查询飞常准航班和票价……");
                return flightTicketService.queryAndFormat(query, ZonedDateTime.now(SHANGHAI_ZONE))
                        .doOnNext(childChunkSink)
                        .doOnSuccess(ignored -> statusSink.accept("航班查询完成"))
                        .onErrorResume(e -> {
                            log.error("航班查询失败", e);
                            statusSink.accept("航班查询失败");
                            return Mono.just("航班查询失败：" + e.getMessage()
                                    + "。未生成任何航班号、起降时间或票价数据。");
                        });
            } catch (DateTimeException | IllegalArgumentException e) {
                return Mono.just("航班查询参数无效：" + e.getMessage());
            }
        });
    }

    @Tool(name = "call_hotel_search_link",
            description = "仅当用户明确要查询酒店，且已收集齐位置附近、入住日期、离店日期、成人数和房间数时调用；每晚预算范围可选。"
                    + "缺少任一必填字段时不得调用，必须先自然追问。工具不查询酒店、不返回房价，只生成条件摘要和携程酒店电脑版按钮。"
                    + "必填参数：location、checkInDate、checkOutDate、adults、rooms；可选参数：budgetMin、budgetMax（无预算传0）。"
                    + "用户说X元左右时，budgetMin传max(0,X-50)，budgetMax传X+50，例如200元左右传150和250。")
    public Mono<String> callHotelSearchLink(
            @ToolParam(name = "location", description = "必填，酒店位于哪个位置附近，如杭州西湖、重庆解放碑") String location,
            @ToolParam(name = "checkInDate", description = "必填，入住日期，严格格式 yyyy-MM-dd，且不得早于 Asia/Shanghai 当天") String checkInDate,
            @ToolParam(name = "checkOutDate", description = "必填，离店日期，严格格式 yyyy-MM-dd，且必须晚于入住日期") String checkOutDate,
            @ToolParam(name = "adults", description = "必填，成人数，必须为正整数") int adults,
            @ToolParam(name = "rooms", description = "必填，房间数，必须为正整数") int rooms,
            @ToolParam(name = "budgetMin", description = "可选，每晚最低预算（元），无预算或未提供传0，不得为负数") int budgetMin,
            @ToolParam(name = "budgetMax", description = "可选，每晚最高预算（元），无预算或未提供传0，不得为负数") int budgetMax) {
        return Mono.fromSupplier(() -> {
            try {
                String normalizedLocation = requireText(location, "location");
                LocalDate checkIn = LocalDate.parse(requireText(checkInDate, "checkInDate"), DATE_FORMATTER);
                LocalDate checkOut = LocalDate.parse(requireText(checkOutDate, "checkOutDate"), DATE_FORMATTER);
                if (checkIn.isBefore(LocalDate.now(SHANGHAI_ZONE))) {
                    throw new IllegalArgumentException("checkInDate 不得早于 Asia/Shanghai 当天");
                }
                if (!checkOut.isAfter(checkIn)) {
                    throw new IllegalArgumentException("checkOutDate 必须晚于 checkInDate");
                }
                if (adults <= 0) {
                    throw new IllegalArgumentException("adults 必须为正整数");
                }
                if (rooms <= 0) {
                    throw new IllegalArgumentException("rooms 必须为正整数");
                }
                if (budgetMin < 0 || budgetMax < 0) {
                    throw new IllegalArgumentException("预算不得为负数");
                }
                if (budgetMin > 0 && budgetMax > 0 && budgetMin > budgetMax) {
                    throw new IllegalArgumentException("budgetMin 不得大于 budgetMax");
                }
                int normalizedBudgetMin = budgetMin;
                int normalizedBudgetMax = budgetMax;
                if (budgetMin > 0 && budgetMin == budgetMax) {
                    normalizedBudgetMin = Math.max(0, budgetMin - 50);
                    normalizedBudgetMax = budgetMax + 50;
                }

                String budget = formatBudget(normalizedBudgetMin, normalizedBudgetMax);
                String summary = "酒店查询条件\n"
                        + "- 默认平台：携程酒店\n"
                        + "- 位置：" + normalizedLocation + "附近\n"
                        + "- 入住日期：" + checkIn + "\n"
                        + "- 离店日期：" + checkOut + "\n"
                        + "- 入住人数：" + adults + "位成人\n"
                        + "- 房间数：" + rooms + "间\n"
                        + "- 每晚预算：" + budget + "\n\n"
                        + "携程公开首页不会自动带入上述地点、日期和预算；点击后请按摘要手动填写并筛选。\n"
                        + "外部查询：前往携程手动筛选酒店|" + CTRIP_HOTEL_URL;
                childChunkSink.accept(summary);
                statusSink.accept("酒店查询条件已整理");
                return "酒店条件摘要和携程酒店按钮已直接发送给用户，严禁重复输出摘要或按钮。";
            } catch (DateTimeException | IllegalArgumentException e) {
                return "酒店查询参数无效：" + e.getMessage();
            }
        });
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " 不能为空");
        }
        return value.trim();
    }

    private static String formatBudget(int budgetMin, int budgetMax) {
        if (budgetMin == 0 && budgetMax == 0) {
            return "未限制";
        }
        if (budgetMin == 0) {
            return budgetMax + "元以内";
        }
        if (budgetMax == 0) {
            return budgetMin + "元以上";
        }
        return budgetMin + "-" + budgetMax + "元";
    }

    private static String normalizeTrainFlags(String trainTypes) {
        if (trainTypes == null || trainTypes.isBlank()) {
            return "";
        }
        String normalized = trainTypes.toUpperCase().replaceAll("[^A-Z]", "");
        return normalized.replace("C", "G");
    }

    private static LocalTime parseTime(String value) {
        return value == null || value.isBlank() ? null : LocalTime.parse(value.trim());
    }

    private Mono<String> invoke(String agentName, String task, String status) {
        return Mono.defer(() -> {
            log.info("manager 本地流式委派任务到 {} >> {}", agentName, task);
            statusSink.accept(status);
            StringBuilder result = new StringBuilder();
            return expertInvoker.invoke(agentName, task)
                    .doOnNext(event -> forwardEvent(event, result))
                    .then(Mono.fromSupplier(() -> result.length() == 0 ? "专家智能体无响应" : result.toString()))
                    .doOnSuccess(ignored -> statusSink.accept(agentName + " 调用完成"))
                    .onErrorResume(e -> {
                        log.error("调用本地专家智能体 {} 失败", agentName, e);
                        statusSink.accept(agentName + " 调用失败");
                        String failure = "调用 " + agentName + " 失败：" + e.getMessage();
                        if (TravelConstants.TRAIN_TICKET_PLANNER.equals(agentName)) {
                            failure += "。未生成任何车次、时刻、票价或余票数据。";
                        }
                        return Mono.just(failure);
                    });
        });
    }

    private void forwardEvent(ExpertEvent event, StringBuilder result) {
        String text = normalizeStreamChunk(event.text(), result);
        if (text.isEmpty()) {
            return;
        }
        if (event.type() == ExpertEvent.Type.CONTENT) {
            result.append(text);
            childChunkSink.accept(text);
        } else {
            statusSink.accept(text);
        }
    }

    private static String normalizeStreamChunk(String text, StringBuilder accumulated) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        String normalized = text.replace("\r\n", "\n").replace('\r', '\n')
                .replaceAll("[ \\t\\u00a0]+\\n", "\n")
                .replaceAll("\\n{3,}", "\n\n");
        if (accumulated.length() >= 2
                && accumulated.substring(accumulated.length() - 2).equals("\n\n")) {
            normalized = normalized.replaceFirst("^\\n+", "");
        } else if (accumulated.length() >= 1
                && accumulated.charAt(accumulated.length() - 1) == '\n') {
            normalized = normalized.replaceFirst("^\\n{2,}", "\n");
        }
        return normalized;
    }
}
