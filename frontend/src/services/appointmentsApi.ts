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
  clientLastName: string | null;
  clientEmail: string | null;
  clientPhone: string | null;
  internalNote: string | null;
  createdManually: boolean;
  cancelled: boolean;
  cancellationReason: string | null;
  cancelledAt: string | null;
  depositRequired: boolean;
  depositAmount: string | null;
  depositRefundable: boolean | null;
  paymentStatus: "NONE" | "DEPOSIT_PAID" | "FULL_PAID" | "PENDING";
  amountPaid: string | null;
  amountRemaining: string | null;
  paymentMethod: string | null;
  refundAmount: string | null;
  previewRefundAmount: string | null;
  cancellationWindowHours: number | null;
}

export interface AppointmentCreatePayload {
  catalogServiceId: number;
  employeeId?: number;
  date: string;
  startTime: string;
  clientName: string;
  clientLastName?: string;
  clientEmail?: string;
  clientPhone?: string;
  internalNote?: string;
  telegramChatId?: number;
  paymentStatus?: "NONE" | "DEPOSIT_PAID" | "FULL_PAID" | "PENDING";
  amountPaid?: number;
  paymentMethod?: "MERCADO_PAGO" | "CARD" | "TRANSFER" | "CASH";
}

export interface BlockDayPreview {
  affectedAppointments: number;
  clientNames: string[];
  alreadyBlocked: boolean;
}

export interface BlockDayResult {
  cancelled: number;
  notified: number;
  failed: number;
}

export interface BlockedDayDetail {
  date: string;
  employeeId: number | null;
  employeeName: string | null;
  reason: string | null;
}

export interface BlockedTimeRange {
  id: number;
  date: string;
  startTime: string;
  endTime: string;
  employeeId: number | null;
  employeeName: string | null;
  reason: string | null;
}

export interface BlockTimeRangeCreatePayload {
  date: string;
  startTime: string;
  endTime: string;
  reason?: string;
  employeeId?: number | null;
}

export const appointmentsApi = {
  create: (data: AppointmentCreatePayload) => api.post<Appointment>("/appointments", data),

  getByDate: (date: string) => api.get<Appointment[]>(`/appointments?date=${date}`),

  getByRange: (from: string, to: string) => api.get<Appointment[]>(`/appointments/range?from=${from}&to=${to}`),

  getBlockedDays: (from: string, to: string, employeeId?: number | null) =>
    api.get<string[]>(
      `/appointments/blocked-days?from=${from}&to=${to}${employeeId ? `&employeeId=${employeeId}` : ""}`,
    ),

  getBlockedDayDetails: (from: string, to: string) =>
    api.get<BlockedDayDetail[]>(`/appointments/blocked-days/details?from=${from}&to=${to}`),

  getAvailableSlots: (params: string) => api.get<string[]>(`/appointments/available-slots?${params}`),

  cancel: (id: number, notifyClient: boolean = false) => 
      api.del<{ notified: boolean }>(`/appointments/${id}?notifyClient=${notifyClient}`),

  previewBlockDay: (date: string, employeeId?: number | null) =>
    api.get<BlockDayPreview>(
      `/appointments/block-day/preview?date=${date}${employeeId ? `&employeeId=${employeeId}` : ""}`,
    ),

  blockDay: (dto: { date: string; reason: string; employeeId: number | null }, cancelExisting: boolean) =>
    api.post<BlockDayResult>(`/appointments/block-day?cancelExisting=${cancelExisting}`, dto),

  unblockDay: (date: string, employeeId?: number | null) =>
    api.del<void>(`/appointments/block-day?date=${date}${employeeId ? `&employeeId=${employeeId}` : ""}`),

  getBlockedTimeRanges: (from: string, to: string, employeeId?: number | null) =>
    api.get<BlockedTimeRange[]>(
      `/appointments/block-time-range?from=${from}&to=${to}${employeeId ? `&employeeId=${employeeId}` : ""}`,
    ),

  createBlockedTimeRange: (payload: BlockTimeRangeCreatePayload) =>
    api.post<BlockedTimeRange>(`/appointments/block-time-range`, payload),

  deleteBlockedTimeRange: (id: number) => api.del<void>(`/appointments/block-time-range/${id}`),

  updatePayment: (
    id: number,
    data: {
      paymentStatus: "NONE" | "DEPOSIT_PAID" | "FULL_PAID" | "PENDING";
      amountPaid?: string | number;
      paymentMethod?: "MERCADO_PAGO" | "CARD" | "TRANSFER" | "CASH";
    },
  ) => api.patch<Appointment>(`/appointments/${id}/payment`, data),

  getById: (id: number): Promise<Appointment> => 
    api.get<Appointment>(`/appointments/${id}`),

  confirmTransfer: (id: number) =>
    api.post<Appointment>(`/appointments/${id}/confirm-transfer`),

  rejectTransfer: (id: number, reason?: string) =>
    api.post<Appointment>(`/appointments/${id}/reject-transfer`, { reason: reason ?? "" }),

};
