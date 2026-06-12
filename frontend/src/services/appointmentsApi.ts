import { api } from "@/services/apiClient";
import { type PaymentMethod, type PaymentStatus } from "@/models/enums";
import { API_URL, LS_ACCESS, LS_CLIENT_ACCESS } from "@/config"; // ya está importado arriba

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
  paymentStatus: PaymentStatus;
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
  paymentStatus?: PaymentStatus;
  amountPaid?: number;
  paymentMethod?: PaymentMethod;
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

export interface Block {
  id: number;
  date: string;
  startTime: string | null;
  endTime: string | null;
  employeeId: number | null;
  employeeName: string | null;
  reason: string | null;
  fullDay: boolean;
}

export interface BlockedDayDetail {
  id: number;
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

export interface BlockCreatePayload {
  date: string;
  startTime?: string;
  endTime?: string;
  reason?: string;
  employeeId?: number | null;
}

export const appointmentsApi = {
  create: (data: AppointmentCreatePayload) => api.post<Appointment>("/appointments", data),

  getByDate: (date: string) => api.get<Appointment[]>(`/appointments?date=${date}`),

  getByRange: (from: string, to: string) => api.get<Appointment[]>(`/appointments/range?from=${from}&to=${to}`),

  getBlocks: (from: string, to: string, employeeId?: number | null) =>
    api.get<Block[]>(
      `/appointments/blocks?from=${from}&to=${to}${employeeId ? `&employeeId=${employeeId}` : ""}`,
    ),

  getAvailableSlots: (params: string) => api.get<string[]>(`/appointments/available-slots?${params}`),

  cancel: (id: number, notifyClient: boolean = false) =>
      api.del<{ notified: boolean }>(`/appointments/${id}?notifyClient=${notifyClient}`),

  previewBlock: (date: string, employeeId?: number | null) =>
    api.get<BlockDayPreview>(
      `/appointments/blocks/preview?date=${date}${employeeId ? `&employeeId=${employeeId}` : ""}`,
    ),

  createBlock: (payload: BlockCreatePayload, cancelExisting: boolean = false) =>
    api.post<BlockDayResult>(`/appointments/blocks?cancelExisting=${cancelExisting}`, payload),

  deleteBlock: (id: number) => api.del<void>(`/appointments/blocks/${id}`),

  updatePayment: (
    id: number,
    data: {
      paymentStatus: PaymentStatus;
      amountPaid?: string | number;
      paymentMethod?: PaymentMethod;
    },
  ) => api.patch<Appointment>(`/appointments/${id}/payment`, data),

  getById: (id: number): Promise<Appointment> => 
    api.get<Appointment>(`/appointments/${id}`),

  confirmTransfer: (id: number) =>
    api.post<Appointment>(`/appointments/${id}/confirm-transfer`),

  rejectTransfer: (id: number, reason?: string) =>
    api.post<Appointment>(`/appointments/${id}/reject-transfer`, { reason: reason ?? "" }),

  uploadTransferReceipt: (id: number, file: File) => {
    const formData = new FormData();
    formData.append("file", file);
    const token = localStorage.getItem(LS_ACCESS) ?? localStorage.getItem(LS_CLIENT_ACCESS);
    return fetch(`${API_URL}/appointments/${id}/transfer-receipt`, {
      method: "POST",
      headers: token ? { Authorization: `Bearer ${token}` } : {},
      body: formData,
    });
  },

  downloadTransferReceipt: async (id: number): Promise<Blob> => {
    const token = localStorage.getItem(LS_ACCESS) ?? localStorage.getItem(LS_CLIENT_ACCESS);

    const response = await fetch(`${API_URL}/appointments/${id}/transfer-receipt`, {
      method: "GET",
      headers: token ? { Authorization: `Bearer ${token}` } : {},
    });
    if (!response.ok) {
      throw new Error("No se pudo descargar el comprobante de transferencia");
    }
    return response.blob();
  },

  getTransferReceiptUrl: (id: number) =>
    `${API_URL}/appointments/${id}/transfer-receipt`,

};
