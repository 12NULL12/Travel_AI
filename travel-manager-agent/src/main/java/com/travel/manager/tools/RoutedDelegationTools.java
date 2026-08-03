package com.travel.manager.tools;

import io.agentscope.core.tool.Tool;
import io.agentscope.core.tool.ToolParam;
import reactor.core.publisher.Mono;

public final class RoutedDelegationTools {

    private RoutedDelegationTools() {
    }

    public static final class RouteTool {
        private final DelegationTools delegate;

        public RouteTool(DelegationTools delegate) {
            this.delegate = delegate;
        }

        @Tool(name = "call_route_planner",
                description = "调用【路线规划智能体 route-planner】处理道路交通路线规划和天气查询任务，如两地距离、交通方式、耗时、路线查询和天气；不用于查询铁路票务。")
        public Mono<String> callRoutePlanner(
                @ToolParam(name = "task", description = "交给路线规划智能体的完整任务描述") String task) {
            return delegate.callRoutePlanner(task);
        }
    }

    public static final class ItineraryTool {
        private final DelegationTools delegate;

        public ItineraryTool(DelegationTools delegate) {
            this.delegate = delegate;
        }

        @Tool(name = "call_itinerary_planner",
                description = "调用【行程规划智能体 itinerary-planner】制定每日游玩行程，包括景点搭配、时间分配、餐饮和住宿建议。")
        public Mono<String> callItineraryPlanner(
                @ToolParam(name = "task", description = "交给行程规划智能体的完整任务描述") String task) {
            return delegate.callItineraryPlanner(task);
        }
    }

    public static final class TrainTool {
        private final DelegationTools delegate;

        public TrainTool(DelegationTools delegate) {
            this.delegate = delegate;
        }

        @Tool(name = "call_train_ticket_planner",
                description = "查询真实铁路车票。用户必须明确提供绝对日期或可转换的相对日期、出发地和到达地；用户未提供日期时不得默认使用今天或其他日期，必须先追问。")
        public Mono<String> callTrainTicketPlanner(
                @ToolParam(name = "departureDate", description = "用户明确提供的出发日期，严格格式 yyyy-MM-dd；不得使用系统默认日期") String departureDate,
                @ToolParam(name = "fromStation", description = "出发城市或具体车站") String fromStation,
                @ToolParam(name = "exactFromStation", description = "用户明确指定具体出发站时为 true；仅给城市时为 false") boolean exactFromStation,
                @ToolParam(name = "toStation", description = "到达城市或具体车站") String toStation,
                @ToolParam(name = "exactToStation", description = "用户明确指定具体到达站时为 true；仅给城市时为 false") boolean exactToStation,
                @ToolParam(name = "trainTypes", description = "车型字母组合：G=高铁/城际，D=动车，Z/T/K=普速；不限传空字符串") String trainTypes,
                @ToolParam(name = "departureTimeStart", description = "最早出发时间 HH:mm；不限传空字符串") String departureTimeStart,
                @ToolParam(name = "departureTimeEnd", description = "最晚出发时间 HH:mm；不限传空字符串") String departureTimeEnd,
                @ToolParam(name = "arrivalTimeStart", description = "最早到达时间 HH:mm；不限传空字符串") String arrivalTimeStart,
                @ToolParam(name = "arrivalTimeEnd", description = "最晚到达时间 HH:mm；不限传空字符串") String arrivalTimeEnd) {
            return delegate.callTrainTicketPlanner(departureDate, fromStation, exactFromStation, toStation,
                    exactToStation, trainTypes, departureTimeStart, departureTimeEnd,
                    arrivalTimeStart, arrivalTimeEnd);
        }
    }

    public static final class FlightTool {
        private final DelegationTools delegate;

        public FlightTool(DelegationTools delegate) {
            this.delegate = delegate;
        }

        @Tool(name = "call_flight_ticket_planner",
                description = "仅当用户明确要求航班或机票时查询真实航班。用户必须明确提供出发日期；未提供日期时不得默认使用今天或其他日期，必须先追问。")
        public Mono<String> callFlightTicketPlanner(
                @ToolParam(name = "departureDate", description = "用户明确提供的出发日期，严格格式 yyyy-MM-dd；不得使用系统默认日期") String departureDate,
                @ToolParam(name = "fromCityCode", description = "出发城市 IATA 三字码") String fromCityCode,
                @ToolParam(name = "toCityCode", description = "到达城市 IATA 三字码") String toCityCode,
                @ToolParam(name = "exactFromAirportCode", description = "具体出发机场 IATA 三字码；未指定传空字符串") String exactFromAirportCode,
                @ToolParam(name = "exactToAirportCode", description = "具体到达机场 IATA 三字码；未指定传空字符串") String exactToAirportCode,
                @ToolParam(name = "departureTimeStart", description = "最早起飞时间 HH:mm；不限传空字符串") String departureTimeStart,
                @ToolParam(name = "departureTimeEnd", description = "最晚起飞时间 HH:mm；不限传空字符串") String departureTimeEnd,
                @ToolParam(name = "arrivalTimeStart", description = "最早到达时间 HH:mm；不限传空字符串") String arrivalTimeStart,
                @ToolParam(name = "arrivalTimeEnd", description = "最晚到达时间 HH:mm；不限传空字符串") String arrivalTimeEnd,
                @ToolParam(name = "airlineCode", description = "航司二字码；不限传空字符串") String airlineCode,
                @ToolParam(name = "cabinClass", description = "E=经济舱、P=超级经济舱、B=商务舱、F=头等舱") String cabinClass,
                @ToolParam(name = "directOnly", description = "只看直飞时为 true") boolean directOnly,
                @ToolParam(name = "adults", description = "成人数量") int adults,
                @ToolParam(name = "children", description = "儿童数量") int children) {
            return delegate.callFlightTicketPlanner(departureDate, fromCityCode, toCityCode,
                    exactFromAirportCode, exactToAirportCode, departureTimeStart, departureTimeEnd,
                    arrivalTimeStart, arrivalTimeEnd, airlineCode, cabinClass, directOnly, adults, children);
        }
    }

    public static final class HotelTool {
        private final DelegationTools delegate;

        public HotelTool(DelegationTools delegate) {
            this.delegate = delegate;
        }

        @Tool(name = "call_hotel_search_link",
                description = "仅当用户明确查询酒店且位置、入住日期、离店日期、成人数和房间数齐全时调用；缺少任一必填字段必须先追问。")
        public Mono<String> callHotelSearchLink(
                @ToolParam(name = "location", description = "酒店位置") String location,
                @ToolParam(name = "checkInDate", description = "入住日期 yyyy-MM-dd") String checkInDate,
                @ToolParam(name = "checkOutDate", description = "离店日期 yyyy-MM-dd") String checkOutDate,
                @ToolParam(name = "adults", description = "成人数") int adults,
                @ToolParam(name = "rooms", description = "房间数") int rooms,
                @ToolParam(name = "budgetMin", description = "每晚最低预算，无限制传0") int budgetMin,
                @ToolParam(name = "budgetMax", description = "每晚最高预算，无限制传0") int budgetMax) {
            return delegate.callHotelSearchLink(location, checkInDate, checkOutDate, adults, rooms,
                    budgetMin, budgetMax);
        }
    }
}
