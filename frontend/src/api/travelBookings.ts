import { apiFetch, responseError } from "./http";
export type BookingStatus = "BOOKED" | "COMPLETED";
export interface HotelBooking {
  id: number;
  planId?: number;
  hotelName: string;
  location: string;
  checkInDate: string;
  checkOutDate: string;
  rooms: number;
  guests: number;
  bookingStatus: BookingStatus;
}
export interface FlightBooking {
  id: number;
  planId?: number;
  flightNumber: string;
  airlineName: string;
  departureAirport: string;
  arrivalAirport: string;
  departureAt: string;
  arrivalAt: string;
  cabinClass: string;
  bookingStatus: BookingStatus;
}
export interface TrainBooking {
  id: number;
  planId?: number;
  trainNumber: string;
  departureStation: string;
  arrivalStation: string;
  departureAt: string;
  arrivalAt: string;
  seatClass: string;
  bookingStatus: BookingStatus;
}
export interface BookingOverview {
  hotels: HotelBooking[];
  flights: FlightBooking[];
  trains: TrainBooking[];
}
async function json<T>(
  url: string,
  init: RequestInit,
  fallback: string,
): Promise<T> {
  const r = await apiFetch(url, init);
  if (!r.ok) throw await responseError(r, fallback);
  return r.status === 204 ? (undefined as T) : ((await r.json()) as T);
}
export const fetchBookings = () =>
  json<BookingOverview>("/api/travel-bookings", {}, "机酒信息加载失败");
export const saveHotel = (
  v: Omit<HotelBooking, "id" | "planId">,
  id?: number,
) =>
  json<HotelBooking>(
    id ? `/api/travel-bookings/hotels/${id}` : "/api/travel-bookings/hotels",
    {
      method: id ? "PUT" : "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(v),
    },
    "酒店信息保存失败",
  );
export const deleteHotel = (id: number) =>
  json<void>(
    `/api/travel-bookings/hotels/${id}`,
    { method: "DELETE" },
    "酒店信息删除失败",
  );
export const saveFlight = (
  v: Omit<FlightBooking, "id" | "planId">,
  id?: number,
) =>
  json<FlightBooking>(
    id ? `/api/travel-bookings/flights/${id}` : "/api/travel-bookings/flights",
    {
      method: id ? "PUT" : "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(v),
    },
    "航班信息保存失败",
  );
export const deleteFlight = (id: number) =>
  json<void>(
    `/api/travel-bookings/flights/${id}`,
    { method: "DELETE" },
    "航班信息删除失败",
  );
export const saveTrain = (
  v: Omit<TrainBooking, "id" | "planId">,
  id?: number,
) =>
  json<TrainBooking>(
    id ? `/api/travel-bookings/trains/${id}` : "/api/travel-bookings/trains",
    {
      method: id ? "PUT" : "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(v),
    },
    "高铁票信息保存失败",
  );
export const deleteTrain = (id: number) =>
  json<void>(
    `/api/travel-bookings/trains/${id}`,
    { method: "DELETE" },
    "高铁票信息删除失败",
  );
