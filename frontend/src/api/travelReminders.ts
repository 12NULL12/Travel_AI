import { apiFetch, responseError } from "./http";
export interface ReminderResponse {
  show: boolean;
  hotels: {
    id: number;
    hotelName: string;
    location: string;
    checkInDate: string;
    checkOutDate: string;
  }[];
  flights: {
    id: number;
    flightNumber: string;
    departureAirport: string;
    arrivalAirport: string;
    departureAt: string;
  }[];
  trains: {
    id: number;
    trainNumber: string;
    departureStation: string;
    arrivalStation: string;
    departureAt: string;
  }[];
}
export async function claimTravelReminder(): Promise<ReminderResponse> {
  const r = await apiFetch("/api/travel-reminders/claim", { method: "POST" });
  if (!r.ok) throw await responseError(r, "出行提醒加载失败");
  return r.json();
}
