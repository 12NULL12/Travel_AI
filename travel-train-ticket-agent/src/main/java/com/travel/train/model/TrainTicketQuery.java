package com.travel.train.model;

import java.time.LocalDate;
import java.time.LocalTime;

public record TrainTicketQuery(
        LocalDate departureDate,
        String fromStation,
        boolean exactFromStation,
        String toStation,
        boolean exactToStation,
        String trainFilterFlags,
        LocalTime departureTimeStart,
        LocalTime departureTimeEnd,
        LocalTime arrivalTimeStart,
        LocalTime arrivalTimeEnd) {

    public TrainTicketQuery {
        if (departureDate == null) {
            throw new IllegalArgumentException("出发日期不能为空");
        }
        if (fromStation == null || fromStation.isBlank()) {
            throw new IllegalArgumentException("出发站不能为空");
        }
        if (toStation == null || toStation.isBlank()) {
            throw new IllegalArgumentException("到达站不能为空");
        }
        fromStation = fromStation.trim();
        toStation = toStation.trim();
        trainFilterFlags = trainFilterFlags == null ? "" : trainFilterFlags.trim().toUpperCase();
        if (!trainFilterFlags.matches("[GDZTKOFS]*")) {
            throw new IllegalArgumentException("车次类型仅支持 G、D、Z、T、K、O、F、S");
        }
        validateRange(departureTimeStart, departureTimeEnd, "出发时间");
        validateRange(arrivalTimeStart, arrivalTimeEnd, "到达时间");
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
