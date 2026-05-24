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

export const publicBookingApi = {
  createHold: (slug: string, payload: CreateSlotHoldPayload) =>
    api.post<SlotHold>(`/public/providers/${slug}/slot-holds`, payload, { auth: false }),

  getHold: (slug: string, token: string) =>
    api.get<SlotHold>(`/public/providers/${slug}/slot-holds/${token}`, { auth: false }),

  releaseHold: (slug: string, token: string) =>
    api.del<void>(`/public/providers/${slug}/slot-holds/${token}`, { auth: false }),
};
