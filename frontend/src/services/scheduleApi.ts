import { api } from "@/services/apiClient";

export interface ScheduleConfig {
  id?: number;
  dayOfWeek: number; // 1 = Lunes
  active: boolean;
  startTime: string; // "09:00:00"
  endTime: string;   // "18:00:00"
  slotDurationMinutes: number; // 30, 45, 60
  pauseMinutes: number;
}

export const scheduleApi = {
  get: () => api.get<ScheduleConfig[]>("/schedules"),
  updateAll: (data: ScheduleConfig[]) => api.put<ScheduleConfig[]>("/schedules", data),
};