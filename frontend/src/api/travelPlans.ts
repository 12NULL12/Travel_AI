import { apiFetch, responseError } from "./http";
export type BookingStatus = "PLANNED" | "BOOKED" | "CANCELLED" | "COMPLETED";
export interface PlanHotel {
  hotelName: string;
  location: string;
  checkInDate: string;
  checkOutDate: string;
  rooms: number;
  guests: number;
  bookingStatus: BookingStatus;
}
export interface PlanFlight {
  flightNumber: string;
  airlineName: string;
  departureAirport: string;
  arrivalAirport: string;
  departureAt: string;
  arrivalAt: string;
  cabinClass: string;
  bookingStatus: BookingStatus;
}
export interface PlanTrain {
  trainNumber: string;
  departureStation: string;
  arrivalStation: string;
  departureAt: string;
  arrivalAt: string;
  seatClass: string;
  bookingStatus: BookingStatus;
}
export interface TravelPlan {
  id?: number;
  sessionId: string;
  title: string;
  destination: string;
  days: number;
  summary: string;
  content: string;
  hotels: PlanHotel[];
  flights: PlanFlight[];
  trains: PlanTrain[];
  createdAt?: string;
  updatedAt?: string;
}
export interface TravelPlanSummary {
  id: number;
  title: string;
  destination: string;
  days: number;
  summary: string;
  hotelCount: number;
  flightCount: number;
  trainCount: number;
  createdAt: string;
  updatedAt: string;
}
async function json<T>(
  url: string,
  init: RequestInit,
  fallback: string,
): Promise<T> {
  const r = await apiFetch(url, init);
  if (!r.ok) throw await responseError(r, fallback);
  return (await r.json()) as T;
}
export function previewTravelPlan(sessionId: string) {
  return json<TravelPlan>(
    "/api/travel-plans/preview",
    {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ sessionId }),
    },
    "旅游计划整理失败",
  );
}
export function saveTravelPlan(plan: TravelPlan) {
  return json<TravelPlan>(
    plan.id ? `/api/travel-plans/${plan.id}` : "/api/travel-plans",
    {
      method: plan.id ? "PUT" : "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(plan),
    },
    plan.id ? "旅游计划修改失败" : "旅游计划保存失败",
  );
}
export function fetchTravelPlans() {
  return json<TravelPlanSummary[]>("/api/travel-plans", {}, "旅游计划加载失败");
}
export function fetchTravelPlan(id: number) {
  return json<TravelPlan>(`/api/travel-plans/${id}`, {}, "旅游计划加载失败");
}
export async function deleteTravelPlan(id: number) {
  const r = await apiFetch(`/api/travel-plans/${id}`, { method: "DELETE" });
  if (!r.ok) throw await responseError(r, "旅游计划删除失败");
}
