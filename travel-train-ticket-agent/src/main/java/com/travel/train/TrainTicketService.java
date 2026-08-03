package com.travel.train;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.travel.train.model.TrainTicket;
import com.travel.train.model.TrainTicketQuery;
import io.agentscope.core.tool.mcp.McpClientWrapper;
import io.modelcontextprotocol.spec.McpSchema;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class TrainTicketService implements AutoCloseable {

    private static final DateTimeFormatter QUERY_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final McpClientWrapper client;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public TrainTicketService(McpClientWrapper client) {
        this.client = client;
    }

    public Mono<String> queryAndFormat(TrainTicketQuery query, ZonedDateTime queriedAt) {
        Map<String, Object> arguments = new LinkedHashMap<>();
        arguments.put("date", query.departureDate().toString());
        arguments.put("fromStation", query.fromStation());
        arguments.put("toStation", query.toStation());
        arguments.put("trainFilterFlags", query.trainFilterFlags());
        arguments.put("earliestStartTime", query.departureTimeStart() == null ? 0 : query.departureTimeStart().getHour());
        arguments.put("latestStartTime", query.departureTimeEnd() == null ? 24 : latestHour(query.departureTimeEnd()));
        arguments.put("sortFlag", "startTime");
        arguments.put("sortReverse", false);
        arguments.put("limitedNum", 0);
        arguments.put("format", "json");

        return client.callTool("get-tickets", arguments)
                .map(this::extractJson)
                .map(this::parseTickets)
                .map(tickets -> tickets.stream().filter(ticket -> matches(ticket, query)).toList())
                .map(tickets -> format(tickets, query, queriedAt));
    }

    private String extractJson(McpSchema.CallToolResult result) {
        if (Boolean.TRUE.equals(result.isError())) {
            throw new IllegalStateException("12306-mcp 查询失败：" + result.content());
        }
        return result.content().stream()
                .filter(McpSchema.TextContent.class::isInstance)
                .map(McpSchema.TextContent.class::cast)
                .map(McpSchema.TextContent::text)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("12306-mcp 未返回文本数据"));
    }

    private List<TrainTicket> parseTickets(String json) {
        try {
            List<Map<String, Object>> rows = objectMapper.readValue(json, new TypeReference<>() {
            });
            List<TrainTicket> tickets = new ArrayList<>(rows.size());
            for (Map<String, Object> row : rows) {
                tickets.add(new TrainTicket(
                        text(row, "start_train_code"),
                        LocalDate.parse(text(row, "start_date")),
                        LocalDate.parse(text(row, "arrive_date")),
                        text(row, "from_station"),
                        text(row, "to_station"),
                        LocalTime.parse(text(row, "start_time")),
                        LocalTime.parse(text(row, "arrive_time")),
                        text(row, "lishi"),
                        parseSeats(row.get("prices"))));
            }
            return tickets;
        } catch (Exception e) {
            throw new IllegalStateException("无法解析 12306-mcp 的结构化车票数据", e);
        }
    }

    private List<TrainTicket.SeatAvailability> parseSeats(Object value) {
        if (!(value instanceof List<?> rows)) {
            return List.of();
        }
        List<TrainTicket.SeatAvailability> seats = new ArrayList<>(rows.size());
        for (Object item : rows) {
            if (!(item instanceof Map<?, ?> row)) {
                continue;
            }
            Object seatName = row.get("seat_name");
            seats.add(new TrainTicket.SeatAvailability(
                    seatName == null ? "未返回" : String.valueOf(seatName),
                    availability(row.get("num")),
                    price(row.get("price"))));
        }
        return List.copyOf(seats);
    }

    private boolean matches(TrainTicket ticket, TrainTicketQuery query) {
        if (query.exactFromStation() && !query.fromStation().equals(ticket.fromStation())) {
            return false;
        }
        if (query.exactToStation() && !query.toStation().equals(ticket.toStation())) {
            return false;
        }
        if (!query.trainFilterFlags().isEmpty()
                && query.trainFilterFlags().indexOf(ticket.trainCode().charAt(0)) < 0) {
            return false;
        }
        if (!within(ticket.departureTime(), query.departureTimeStart(), query.departureTimeEnd())) {
            return false;
        }
        return within(ticket.arrivalTime(), query.arrivalTimeStart(), query.arrivalTimeEnd());
    }

    private boolean within(LocalTime value, LocalTime start, LocalTime end) {
        return start == null || (!value.isBefore(start) && !value.isAfter(end));
    }

    private String format(List<TrainTicket> tickets, TrainTicketQuery query, ZonedDateTime queriedAt) {
        StringBuilder output = new StringBuilder();
        output.append("## 铁路车票查询结果\n\n")
                .append("查询条件：").append(query.departureDate()).append(' ')
                .append(query.fromStation()).append(query.exactFromStation() ? "（精确站）" : "（城市/站点）")
                .append(" → ").append(query.toStation()).append(query.exactToStation() ? "（精确站）" : "（城市/站点）");
        if (!query.trainFilterFlags().isEmpty()) {
            output.append("，车型 ").append(query.trainFilterFlags());
        }
        appendRange(output, "出发", query.departureTimeStart(), query.departureTimeEnd());
        appendRange(output, "到达", query.arrivalTimeStart(), query.arrivalTimeEnd());
        output.append("\n\n符合条件：").append(tickets.size()).append(" 趟\n\n");

        if (tickets.isEmpty()) {
            output.append("没有查询到符合全部条件的车次。\n\n");
        } else {
            output.append("| 车次 | 出发站 | 到达站 | 出发 | 到达 | 历时 | 席别与余票 |\n")
                    .append("|---|---|---|---|---|---|---|\n");
            for (TrainTicket ticket : tickets) {
                output.append('|').append(ticket.trainCode())
                        .append('|').append(ticket.fromStation())
                        .append('|').append(ticket.toStation())
                        .append('|').append(ticket.departureTime())
                        .append('|').append(ticket.arrivalTime());
                if (!ticket.arrivalDate().equals(ticket.departureDate())) {
                    output.append("（").append(ticket.arrivalDate()).append("）");
                }
                output.append('|').append(ticket.duration())
                        .append('|').append(formatSeats(ticket.seats())).append("|\n");
            }
            output.append('\n');
        }
        output.append("数据来源：12306-mcp（社区查询服务）\n")
                .append("查询时间：").append(QUERY_TIME_FORMATTER.format(queriedAt)).append("（Asia/Shanghai）\n")
                .append("余票具有时效性，最终以铁路12306提交订单时为准。\n")
                .append("外部查询：携程火车票|").append(ctripSearchUrl(query));
        return output.toString();
    }

    private void appendRange(StringBuilder output, String label, LocalTime start, LocalTime end) {
        if (start != null) {
            output.append("，").append(label).append(' ').append(start).append('-').append(end);
        }
    }

    private String formatSeats(List<TrainTicket.SeatAvailability> seats) {
        if (seats.isEmpty()) {
            return "未返回";
        }
        return seats.stream()
                .map(seat -> seat.seatName() + " " + seat.availability() + " " + seat.price())
                .reduce((left, right) -> left + "；" + right)
                .orElse("未返回");
    }

    private static String ctripSearchUrl(TrainTicketQuery query) {
        return "https://trains.ctrip.com/webapp/train/list?ticketType=0&dStation="
                + encode(query.fromStation()) + "&aStation=" + encode(query.toStation())
                + "&dDate=" + query.departureDate()
                + "&rDate=&trainsType=&hubCityName=&highSpeedOnly=0";
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static int latestHour(LocalTime end) {
        return Math.min(24, end.getHour() + (end.getMinute() > 0 ? 1 : 0));
    }

    private static String availability(Object value) {
        if (value == null || String.valueOf(value).isBlank()) {
            return "无票";
        }
        String text = String.valueOf(value);
        return switch (text) {
            case "有" -> "有票";
            case "候补" -> "候补";
            default -> text.matches("\\d+") ? "余" + text + "张" : text;
        };
    }

    private static String price(Object value) {
        if (value == null) {
            return "价格未返回";
        }
        try {
            return new BigDecimal(String.valueOf(value)).stripTrailingZeros().toPlainString() + "元";
        } catch (NumberFormatException e) {
            return String.valueOf(value) + "元";
        }
    }

    private static String text(Map<String, Object> row, String key) {
        Object value = row.get(key);
        if (value == null || String.valueOf(value).isBlank()) {
            throw new IllegalStateException("12306-mcp 缺少字段：" + key);
        }
        return String.valueOf(value);
    }

    @Override
    public void close() {
        client.close();
    }
}
