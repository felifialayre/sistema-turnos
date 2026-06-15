import { api } from "@/services/apiClient";
import { type PageResponse } from "@/services/pagination";

import type { AppNotification } from "./types";

const buildQuery = (page: number, pageSize: number, sort?: string) =>
  `?page=${encodeURIComponent(page)}&size=${encodeURIComponent(pageSize)}${sort ? `&sort=${encodeURIComponent(sort)}` : ""}`;

export const notificationsApi = {
  list: (page: number = 0, pageSize: number = 10, sort?: string) =>
    api.get<PageResponse<AppNotification>>(`/notifications${buildQuery(page, pageSize, sort)}`),
  markAllRead: () => api.post("/notifications/read-all"),
  async unreadCount(): Promise<number> {
    const response = await notificationsApi.list(0, 1000);
    return response.content.filter((notification) => !notification.read).length;
  },
};
