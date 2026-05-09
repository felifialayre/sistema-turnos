import { api } from "@/services/apiClient";

export interface Appointment {
  id: number;
  catalogServiceId: number;
  serviceName: string;
  employeeId: number | null;
  employeeName: string | null;
  date: string;
  startTime: string;
  endTime: string;
  clientName: string;
  clientEmail: string | null;
  clientPhone: string | null;
  internalNote: string | null;
  createdManually: boolean;
}

export interface AppointmentCreatePayload {
  catalogServiceId: number;
  employeeId?: number;
  date: string;
  startTime: string;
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

  getAvailableSlots: (params: string) =>
    api.get<string[]>(`/appointments/available-slots?${params}`),
};
