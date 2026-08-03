package com.travel.flight;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.travel.flight.model.FlightOffer;
import com.travel.flight.model.FlightTicketQuery;
import io.agentscope.core.tool.mcp.McpClientWrapper;
import io.modelcontextprotocol.spec.McpSchema;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class FlightTicketService implements AutoCloseable {

    private static final DateTimeFormatter QUERY_TIME_FORMATTER = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss");
    private static final List<DateTimeFormatter> DATE_TIME_FORMATTERS = List.of(
            DateTimeFormatter.ISO_LOCAL_DATE_TIME,
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm"),
            DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ssXXX"),
            DateTimeFormatter.ofPattern("uuuuMMddHHmm"));

    private final McpClientWrapper client;
    private final String unavailableReason;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public FlightTicketService(McpClientWrapper client) {
        this.client = client;
        this.unavailableReason = "";
    }

    private FlightTicketService(String unavailableReason) {
        this.client = null;
        this.unavailableReason = unavailableReason;
    }

    public static FlightTicketService unavailable(String reason) {
        return new FlightTicketService(reason);
    }

    public boolean isAvailable() {
        return client != null;
    }

    public String unavailableReason() {
        return unavailableReason;
    }

    public Mono<String> queryAndFormat(FlightTicketQuery query, ZonedDateTime queriedAt) {
        if (client == null) {
            return Mono.error(new IllegalStateException(unavailableReason));
        }
        Map<String, Object> arguments = new LinkedHashMap<>();
        arguments.put("dep_city", query.fromCityCode());
        arguments.put("arr_city", query.toCityCode());
        arguments.put("dep_date", query.departureDate().toString());

        return client.callTool("getFlightPriceByCities", arguments)
                .map(this::extractJson)
                .map(json -> parseOffers(json, query.departureDate()))
                .map(offers -> consolidateLowestPrices(offers.stream()
                        .filter(offer -> matches(offer, query))
                        .toList()).stream()
                        .sorted(Comparator.comparing(FlightOffer::departureTime,
                                Comparator.nullsLast(Comparator.naturalOrder())))
                        .toList())
                // #region debug-point B-D:post-fix-mapping
                .map(offers -> {
                    reportPostFix(offers);
                    return offers;
                })
                // #endregion
                .map(offers -> format(offers, query, queriedAt));
    }

    private String extractJson(McpSchema.CallToolResult result) {
        if (Boolean.TRUE.equals(result.isError())) {
            throw new IllegalStateException("飞常准查询失败：" + result.content());
        }
        String text = result.content().stream()
                .filter(McpSchema.TextContent.class::isInstance)
                .map(McpSchema.TextContent.class::cast)
                .map(McpSchema.TextContent::text)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("飞常准 MCP 未返回文本数据"));
        if (text.startsWith("Error:")) {
            throw new IllegalStateException("飞常准查询失败：" + text.substring(6).trim());
        }
        return text;
    }

    // #region debug-point B-D:post-fix-mapping
    private void reportPostFix(List<FlightOffer> offers) {
        try {
            FlightOffer first = offers.isEmpty() ? null : offers.get(0);
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("consolidatedFlightCount", offers.size());
            data.put("firstFlight", first == null ? "" : first.flightNumber());
            data.put("firstDepAirport", first == null ? "" : first.departureAirportCode());
            data.put("firstArrAirport", first == null ? "" : first.arrivalAirportCode());
            data.put("firstDepTime", first == null || first.departureTime() == null ? "" : first.departureTime().toString());
            data.put("firstArrTime", first == null || first.arrivalTime() == null ? "" : first.arrivalTime().toString());
            data.put("firstPrice", first == null || first.price() == null ? "" : first.price().toPlainString());
            String body = objectMapper.writeValueAsString(Map.of(
                    "sessionId", "variflight-fake-results", "runId", "post-fix", "hypothesisId", "B-D",
                    "location", "FlightTicketService:post-fix", "msg", "[DEBUG] Corrected VariFlight mapping", "data", data));
            java.net.http.HttpClient.newHttpClient().sendAsync(
                    java.net.http.HttpRequest.newBuilder(java.net.URI.create("http://127.0.0.1:7777/event"))
                            .header("Content-Type", "application/json")
                            .POST(java.net.http.HttpRequest.BodyPublishers.ofString(body)).build(),
                    java.net.http.HttpResponse.BodyHandlers.discarding());
        } catch (Exception ignored) {
        }
    }
    // #endregion

    private List<FlightOffer> parseOffers(String json, LocalDate departureDate) {
        try {
            JsonNode root = objectMapper.readTree(json);
            if (root.path("code").isNumber() && root.path("code").asInt() != 200) {
                throw new IllegalStateException("飞常准查询失败：" + root.path("message").asText("未知错误"));
            }
            List<JsonNode> flightNodes = new ArrayList<>();
            collectFlightNodes(root, flightNodes);
            List<FlightOffer> offers = new ArrayList<>();
            Set<String> unique = new LinkedHashSet<>();
            for (JsonNode flight : flightNodes) {
                List<FlightOffer> parsed = toOffers(flight, departureDate);
                for (FlightOffer offer : parsed) {
                    String key = offer.flightNumber() + '|' + offer.departureAirportCode() + '|'
                            + offer.arrivalAirportCode() + '|' + offer.departureTime() + '|'
                            + offer.cabinClass() + '|' + offer.price();
                    if (unique.add(key)) {
                        offers.add(offer);
                    }
                }
            }
            return offers;
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("无法解析飞常准航班报价数据", e);
        }
    }

    private void collectFlightNodes(JsonNode node, List<JsonNode> result) {
        if (node == null || node.isNull()) {
            return;
        }
        if (node.isObject()) {
            if (!firstText(node, "fnum", "flightNo", "flightNumber", "flightno").isBlank()) {
                result.add(node);
                return;
            }
            node.elements().forEachRemaining(child -> collectFlightNodes(child, result));
        } else if (node.isArray()) {
            node.elements().forEachRemaining(child -> collectFlightNodes(child, result));
        }
    }

    private List<FlightOffer> toOffers(JsonNode flight, LocalDate date) {
        String flightNumber = firstText(flight, "fnum", "flightNo", "flightNumber", "flightno");
        String airlineCode = firstNonBlank(firstText(flight, "airlineCode", "airline"), airlineCode(flightNumber));
        String airlineName = firstText(flight, "flightcompany", "airlineName", "airline_name", "company");
        String departureCode = firstText(flight, "flightdepcode", "dep", "depCode", "depAirport", "departureAirport", "dep_airport");
        String departureName = firstText(flight, "depaptcname", "depAirportName", "departureAirportName", "dep_name");
        String departureTerminal = firstText(flight, "flighthterminal", "depTerminal", "departureTerminal", "dep_terminal");
        String arrivalCode = firstText(flight, "flightarrcode", "arr", "arrCode", "arrAirport", "arrivalAirport", "arr_airport");
        String arrivalName = firstText(flight, "arraptcname", "arrAirportName", "arrivalAirportName", "arr_name");
        String arrivalTerminal = firstText(flight, "flightterminal", "arrTerminal", "arrivalTerminal", "arr_terminal");
        LocalDateTime departureTime = parseDateAndTime(
                firstText(flight, "depdate"),
                firstText(flight, "flightdeptimeplandate", "depTime", "departureTime", "dep_datetime", "departureDateTime"), date);
        LocalDateTime arrivalTime = parseDateAndTime(
                firstText(flight, "arrdate"),
                firstText(flight, "flightarrtimeplandate", "arrTime", "arrivalTime", "arr_datetime", "arrivalDateTime"), date);
        String duration = firstText(flight, "duration", "flightTime", "elapsedTime");
        JsonNode cabins = firstArray(flight, "cabins", "cabinList", "prices", "cabin");
        if (cabins != null) {
            List<FlightOffer> offers = new ArrayList<>();
            for (JsonNode cabin : cabins) {
                offers.add(new FlightOffer(flightNumber, airlineCode, airlineName,
                        departureCode, departureName, departureTerminal, departureTime,
                        arrivalCode, arrivalName, arrivalTerminal, arrivalTime, duration, 0,
                        firstText(cabin, "cabinclass", "cabinClass", "cabincode", "cabinCode"),
                        decimal(firstText(cabin, "price", "salePrice", "lowestPrice")), "CNY"));
            }
            return offers;
        }
        return List.of(new FlightOffer(flightNumber, airlineCode, airlineName,
                departureCode, departureName, departureTerminal, departureTime,
                arrivalCode, arrivalName, arrivalTerminal, arrivalTime, duration, 0,
                firstText(flight, "cabinclass", "cabinClass", "cabincode", "cabinCode"),
                decimal(firstText(flight, "price", "salePrice", "lowestPrice")), "CNY"));
    }

    private List<FlightOffer> consolidateLowestPrices(List<FlightOffer> offers) {
        Map<String, FlightOffer> lowestByFlight = new LinkedHashMap<>();
        for (FlightOffer offer : offers) {
            String key = offer.flightNumber() + '|' + offer.departureAirportCode() + '|'
                    + offer.arrivalAirportCode() + '|' + offer.departureTime();
            FlightOffer current = lowestByFlight.get(key);
            if (current == null || lowerPrice(offer.price(), current.price())) {
                lowestByFlight.put(key, offer);
            }
        }
        return new ArrayList<>(lowestByFlight.values());
    }

    private static boolean lowerPrice(BigDecimal candidate, BigDecimal current) {
        return candidate != null && (current == null || candidate.compareTo(current) < 0);
    }

    private boolean matches(FlightOffer offer, FlightTicketQuery query) {
        if (!query.exactFromAirportCode().isBlank()
                && !query.exactFromAirportCode().equalsIgnoreCase(offer.departureAirportCode())) {
            return false;
        }
        if (!query.exactToAirportCode().isBlank()
                && !query.exactToAirportCode().equalsIgnoreCase(offer.arrivalAirportCode())) {
            return false;
        }
        if (!query.airlineCode().isBlank() && !query.airlineCode().equalsIgnoreCase(offer.airlineCode())) {
            return false;
        }
        if (query.directOnly() && offer.stops() > 0) {
            return false;
        }
        if (!matchesCabin(offer.cabinClass(), query.cabinClass())) {
            return false;
        }
        if (offer.departureTime() != null) {
            if (!offer.departureTime().toLocalDate().equals(query.departureDate())) {
                return false;
            }
            if (!inRange(offer.departureTime().toLocalTime(), query.departureTimeStart(), query.departureTimeEnd())) {
                return false;
            }
        }
        return offer.arrivalTime() == null
                || inRange(offer.arrivalTime().toLocalTime(), query.arrivalTimeStart(), query.arrivalTimeEnd());
    }

    private String format(List<FlightOffer> offers, FlightTicketQuery query, ZonedDateTime queriedAt) {
        StringBuilder output = new StringBuilder();
        output.append("## 航班查询结果\n\n")
                .append("- 日期：").append(query.departureDate()).append('\n')
                .append("- 航线：").append(query.fromCityCode()).append(" → ").append(query.toCityCode()).append('\n')
                .append("- 舱位：").append(cabinName(query.cabinClass())).append('\n')
                .append("- 符合条件：").append(offers.size()).append(" 个航班（每个航班展示该舱位最低参考价）\n\n");
        if (offers.isEmpty()) {
            output.append("飞常准本次没有返回符合全部条件的可用报价。\n\n");
        } else {
            output.append("| 航班 | 航司 | 出发 | 到达 | 起飞 | 抵达 | 舱位 | 最低票面参考价 |\n")
                    .append("|---|---|---|---|---|---|---|---:|\n");
            for (FlightOffer offer : offers) {
                output.append('|').append(safe(offer.flightNumber()))
                        .append('|').append(safe(offer.airlineName().isBlank() ? offer.airlineCode() : offer.airlineName()))
                        .append('|').append(airport(offer.departureAirportName(), offer.departureAirportCode(), offer.departureTerminal()))
                        .append('|').append(airport(offer.arrivalAirportName(), offer.arrivalAirportCode(), offer.arrivalTerminal()))
                        .append('|').append(time(offer.departureTime()))
                        .append('|').append(time(offer.arrivalTime()))
                        .append('|').append(safe(offer.cabinClass()))
                        .append('|').append(price(offer.price(), offer.currency()))
                        .append("|\n");
            }
            output.append('\n');
        }
        output.append("数据来源：飞常准 VariFlight MCP\n")
                .append("查询时间：").append(QUERY_TIME_FORMATTER.format(queriedAt)).append("（Asia/Shanghai）\n")
                .append("展示价格为飞常准返回的最低票面参考价，不含接口未返回的税费；价格和座位具有时效性，最终以航空公司或正规购票平台实时确认结果为准。\n")
                .append("外部查询：前往携程查询机票|").append(ctripSearchUrl(query));
        return output.toString();
    }

    private static JsonNode firstArray(JsonNode node, String... fields) {
        for (String field : fields) {
            JsonNode value = node.path(field);
            if (value.isArray() && !value.isEmpty()) {
                return value;
            }
        }
        return null;
    }

    private static String firstText(JsonNode node, String... fields) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return "";
        }
        for (String field : fields) {
            JsonNode value = node.path(field);
            if (value.isValueNode() && !value.asText().isBlank()) {
                return value.asText().trim();
            }
        }
        return "";
    }

    private static String firstNonBlank(String first, String second) {
        return first == null || first.isBlank() ? second : first;
    }

    private static String airlineCode(String flightNumber) {
        return flightNumber == null ? "" : flightNumber.replaceFirst("^([A-Z0-9]{2,3})[0-9].*$", "$1");
    }

    private static LocalDateTime parseDateAndTime(String dateValue, String timeValue, LocalDate fallbackDate) {
        LocalDateTime timestamp = parseUnixTimestamp(timeValue);
        if (timestamp != null) {
            return timestamp;
        }
        LocalDateTime combined = parseDateTime(timeValue, fallbackDate);
        if (combined != null && containsDate(timeValue)) {
            return combined;
        }
        LocalDate date = parseDate(dateValue, fallbackDate);
        LocalTime time = parseTime(timeValue);
        return time == null ? combined : LocalDateTime.of(date, time);
    }

    private static LocalDateTime parseUnixTimestamp(String value) {
        if (value == null || !value.matches("\\d{10}|\\d{13}")) {
            return null;
        }
        try {
            long raw = Long.parseLong(value);
            Instant instant = value.length() == 13 ? Instant.ofEpochMilli(raw) : Instant.ofEpochSecond(raw);
            return LocalDateTime.ofInstant(instant, ZoneId.of("Asia/Shanghai"));
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static LocalDateTime parseDateTime(String value, LocalDate date) {
        if (value == null || value.isBlank()) {
            return null;
        }
        for (DateTimeFormatter formatter : DATE_TIME_FORMATTERS) {
            try {
                return LocalDateTime.parse(value, formatter);
            } catch (DateTimeParseException ignored) {
            }
        }
        LocalTime time = parseTime(value);
        return time == null ? null : LocalDateTime.of(date, time);
    }

    private static LocalDate parseDate(String value, LocalDate fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        for (DateTimeFormatter formatter : List.of(DateTimeFormatter.ISO_LOCAL_DATE,
                DateTimeFormatter.BASIC_ISO_DATE, DateTimeFormatter.ofPattern("uuuu/MM/dd"))) {
            try {
                return LocalDate.parse(value, formatter);
            } catch (DateTimeParseException ignored) {
            }
        }
        return fallback;
    }

    private static LocalTime parseTime(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        for (DateTimeFormatter formatter : List.of(DateTimeFormatter.ISO_LOCAL_TIME,
                DateTimeFormatter.ofPattern("HHmm"), DateTimeFormatter.ofPattern("HH:mm"),
                DateTimeFormatter.ofPattern("HH:mm:ss"))) {
            try {
                return LocalTime.parse(value, formatter);
            } catch (DateTimeParseException ignored) {
            }
        }
        return null;
    }

    private static boolean containsDate(String value) {
        return value != null && (value.contains("-") || value.contains("/") || value.length() >= 10);
    }

    private static BigDecimal decimal(String value) {
        try {
            return value == null || value.isBlank() ? null : new BigDecimal(value);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static boolean matchesCabin(String returned, String requested) {
        if (returned == null || returned.isBlank()) {
            return true;
        }
        String value = returned.toUpperCase(Locale.ROOT);
        return switch (requested) {
            case "F" -> value.startsWith("F") || value.contains("头等");
            case "B" -> value.startsWith("C") || value.startsWith("J") || value.contains("商务");
            case "P" -> value.startsWith("W") || value.contains("超级经济");
            default -> value.startsWith("Y") || value.startsWith("E") || value.contains("经济");
        };
    }

    private static boolean inRange(LocalTime value, LocalTime start, LocalTime end) {
        return start == null || (!value.isBefore(start) && !value.isAfter(end));
    }

    private static String ctripSearchUrl(FlightTicketQuery query) {
        return "https://flights.ctrip.com/online/list/oneway-"
                + query.fromCityCode().toLowerCase(Locale.ROOT) + '-'
                + query.toCityCode().toLowerCase(Locale.ROOT)
                + "?depdate=" + query.departureDate()
                + "&cabin=y_s_c_f&adult=" + query.adults()
                + "&child=" + query.children() + "&infant=0";
    }

    private static String cabinName(String cabinClass) {
        return switch (cabinClass) {
            case "P" -> "超级经济舱";
            case "B" -> "商务舱";
            case "F" -> "头等舱";
            default -> "经济舱";
        };
    }

    private static String airport(String name, String code, String terminal) {
        String label = name == null || name.isBlank() ? safe(code) : safe(name) + "（" + safe(code) + "）";
        return terminal == null || terminal.isBlank() ? label : label + " " + safe(terminal);
    }

    private static String time(LocalDateTime value) {
        return value == null ? "未返回" : value.format(DateTimeFormatter.ofPattern("MM-dd HH:mm"));
    }

    private static String price(BigDecimal value, String currency) {
        if (value == null) {
            return "未返回";
        }
        String unit = currency == null || currency.isBlank() ? "" : currency.toUpperCase(Locale.ROOT) + " ";
        return unit + value.stripTrailingZeros().toPlainString();
    }

    private static String safe(String value) {
        return value == null || value.isBlank() ? "未返回" : value.replace("|", "\\|");
    }

    @Override
    public void close() {
        if (client != null) {
            client.close();
        }
    }
}
