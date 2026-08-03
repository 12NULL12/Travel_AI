package com.travel.flight.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Locale;

public record FlightTicketQuery(
        LocalDate departureDate,
        String fromCityCode,
        String toCityCode,
        String exactFromAirportCode,
        String exactToAirportCode,
        LocalTime departureTimeStart,
        LocalTime departureTimeEnd,
        LocalTime arrivalTimeStart,
        LocalTime arrivalTimeEnd,
        String airlineCode,
        String cabinClass,
        boolean directOnly,
        int adults,
        int children) {

    public FlightTicketQuery {
        if (departureDate == null) {
            throw new IllegalArgumentException("出发日期不能为空");
        }
        fromCityCode = normalizeCode(fromCityCode, "出发城市三字码");
        toCityCode = normalizeCode(toCityCode, "到达城市三字码");
        exactFromAirportCode = normalizeOptionalCode(exactFromAirportCode);
        exactToAirportCode = normalizeOptionalCode(exactToAirportCode);
        airlineCode = airlineCode == null ? "" : airlineCode.trim().toUpperCase(Locale.ROOT);
        cabinClass = cabinClass == null || cabinClass.isBlank()
                ? "E" : cabinClass.trim().toUpperCase(Locale.ROOT);
        if (!cabinClass.matches("E|P|B|F")) {
            throw new IllegalArgumentException("舱位仅支持 E、P、B、F");
        }
        if (adults < 1 || adults > 9) {
            throw new IllegalArgumentException("成人数量必须在 1 到 9 之间");
        }
        if (children < 0 || children > 9) {
            throw new IllegalArgumentException("儿童数量必须在 0 到 9 之间");
        }
        validateRange(departureTimeStart, departureTimeEnd, "出发时间");
        validateRange(arrivalTimeStart, arrivalTimeEnd, "到达时间");
    }

    private static String normalizeCode(String value, String label) {
        String code = normalizeOptionalCode(value);
        if (code.isBlank()) {
            throw new IllegalArgumentException(label + "不能为空");
        }
        return code;
    }

    private static String normalizeOptionalCode(String value) {
        String code = value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
        if (!code.isBlank() && !code.matches("[A-Z]{3}")) {
            throw new IllegalArgumentException("机场或城市代码必须是三位 IATA 代码");
        }
        return code;
    }

    private static void validateRange(LocalTime start, LocalTime end, String label) {
        if ((start == null) != (end == null)) {
            throw new IllegalArgumentException(label + "起止时间必须同时提供");
        }
        if (start != null && !start.isBefore(end)) {
            throw new IllegalArgumentException(label + "起点必须早于终点");
        }
    }
}
