import { api } from "@/services/apiClient";
import type { Client, AppNotification } from "./types";
 
export const clientsApi = {
  list: () => api.get<Client[]>("/clients"),
};
 
export const notificationsApi = {
  list: () => api.get<AppNotification[]>("/notifications"),
  markAllRead: () => api.post("/notifications/read-all"),
  async unreadCount(): Promise<number> {
    const list = await notificationsApi.list();
    return list.filter((notification) => !notification.read).length;
  },
};
