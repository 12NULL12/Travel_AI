package com.travel.commons;

/**
 * 旅游规划多智能体系统常量。
 */
public final class TravelConstants {

    private TravelConstants() {}

    /** 本地专家注册名称 */
    public static final String ROUTE_PLANNER = "route-planner";
    public static final String ITINERARY_PLANNER = "itinerary-planner";
    public static final String TRAIN_TICKET_PLANNER = "train-ticket-planner";
    public static final String FLIGHT_TICKET_PLANNER = "flight-ticket-planner";
    public static final String TRAVEL_MANAGER = "travel-manager";

    /** 高德地图 MCP HTTP 端点 */
    public static final String AMAP_MCP_HTTP_URL = "https://mcp.amap.com/mcp?key=";
}
