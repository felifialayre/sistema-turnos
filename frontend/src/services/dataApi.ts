import { api } from "@/services/apiClient";
import type { Client, AppNotification } from "./types";
 
export const notificationsApi = {
  list: () => api.get<AppNotification[]>("/notifications"),
  markAllRead: () => api.post("/notifications/read-all"),
  async unreadCount(): Promise<number> {
    const list = await notificationsApi.list();
    return list.filter((notification) => !notification.read).length;
  },
};

export interface ClientCancellation {
  appointmentId: number;
  date: string;
  startTime: string;
  endTime: string;
  serviceName: string | null;
  cancelledBy: "CLIENT" | "PROVIDER" | "SYSTEM";
  cancellationReason: string | null;
  cancelledAt: string | null;
}
export interface ClientCancellationHistory {
  clientId: string;
  clientName: string;
  total: number;
  byClient: number;
  byProvider: number;
  cancellations: ClientCancellation[];
}

export const clientsApi = {
  list: () => api.get<Client[]>("/clients"),
  cancellations: (clientId: string) =>
    api.get<ClientCancellationHistory>(
      `/clients/${encodeURIComponent(clientId)}/cancellations`,
    ),
};
