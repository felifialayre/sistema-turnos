import { LS_CLIENT_ACCESS } from "@/config";
import { type PaymentMethod, type PaymentStatus } from "@/models/enums";
import { api } from "@/services/apiClient";

export interface SlotHold {
  token: string;
  employeeId: number | null;
  date: string;
  startTime: string;
  endTime: string;
  expiresInSeconds: number;
}

export interface CreateSlotHoldPayload {
  catalogServiceId: number;
  employeeId?: number | null;
  date: string;
  startTime: string;
}

export interface PublicAppointmentCreatePayload {
  catalogServiceId: number;
  employeeId?: number | null;
  date: string;
  startTime: string;
  clientName: string;
  clientLastName?: string;
  clientEmail?: string;
  clientPhone?: string;
  telegramChatId?: number;
  holdToken?: string;
  paymentStatus?: PaymentStatus;
  amountPaid?: number;
  paymentMethod?: PaymentMethod;
}

export const publicBookingApi = {
  createHold: (slug: string, payload: CreateSlotHoldPayload) =>
    api.post<SlotHold>(`/public/providers/${slug}/slot-holds`, payload, { auth: false }),

  getHold: (slug: string, token: string) =>
    api.get<SlotHold>(`/public/providers/${slug}/slot-holds/${token}`, { auth: false }),

  releaseHold: (slug: string, token: string) =>
    api.del<void>(`/public/providers/${slug}/slot-holds/${token}`, { auth: false }),

  createAppointment: (slug: string, payload: PublicAppointmentCreatePayload) => {
    const clientToken = localStorage.getItem(LS_CLIENT_ACCESS);
    const headers = clientToken ? { Authorization: `Bearer ${clientToken}` } : undefined;
    return api.post<{ id: number }>(`/public/providers/${slug}/appointments`, payload, { auth: false, headers });
  },
};
