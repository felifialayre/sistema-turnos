import { api } from "@/services/apiClient";

export interface Appointment {
  id: number;
  catalogServiceId: number;
  serviceName: string;
  date: string;        // ISO date "YYYY-MM-DD"
  startTime: string;   // "HH:mm:ss"
  endTime: string;     // "HH:mm:ss"
  clientName: string;
  clientEmail: string | null;
  clientPhone: string | null;
  internalNote: string | null;
  createdManually: boolean;
}

export interface AppointmentCreatePayload {
  catalogServiceId: number;
  date: string;        // "YYYY-MM-DD"
  startTime: string;   // "HH:mm:ss"
  clientName: string;
  clientEmail?: string;
  clientPhone?: string;
  internalNote?: string;
}

export const appointmentsApi = {
  create: (data: AppointmentCreatePayload) =>
    api.post<Appointment>("/appointments", data),

  getByDate: (date: string) =>
    api.get<Appointment[]>(`/appointments?date=${date}`),

  getByRange: (from: string, to: string) =>
    api.get<Appointment[]>(`/appointments/range?from=${from}&to=${to}`),
};
