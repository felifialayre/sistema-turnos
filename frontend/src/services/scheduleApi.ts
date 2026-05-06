import { api } from "@/services/apiClient";

export interface ScheduleConfig {
  id?: number;
  dayOfWeek: number;
  active: boolean;
  startTime: string;
  endTime: string;
  slotDurationMinutes: number;
  pauseMinutes: number;
  hasBreak: boolean;
  breakStartTime: string;
  breakEndTime: string;
}

export const scheduleApi = {
  getByService: (serviceId: string) => api.get<ScheduleConfig[]>(`/catalog-services/${serviceId}/schedules`),
  updateAll: (serviceId: string, data: ScheduleConfig[]) =>
    api.put<ScheduleConfig[]>(`/catalog-services/${serviceId}/schedules`, data),
};
