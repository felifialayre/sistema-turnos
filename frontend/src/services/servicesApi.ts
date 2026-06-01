import { api } from "@/services/apiClient";
import { type PageResponse } from "@/services/pagination";

import type { Service } from "./types";

export const LS_SERVICES_SYNC = "sync_services_list";
export const LS_SCHEDULE_SYNC = "sync_schedule_update";

export interface ServiceInput {
  name: string;
  durationMinutes: number;
  price: number;
  depositRequired?: boolean;
  depositPercentage?: number | null;
  depositRefundable?: boolean | null;
  cancellationWindowHours?: number | null;
}

export const servicesApi = {
  list: (page: number = 0, pageSize: number = 10, sort?: string) =>
    api.get<PageResponse<Service>>(
      `/catalog-services?${new URLSearchParams({
        page: String(page),
        size: String(pageSize),
        ...(sort ? { sort } : {}),
      }).toString()}`,
    ),

  create: async (data: ServiceInput) => {
    const response = await api.post<Service>("/catalog-services", data);
    localStorage.setItem(LS_SERVICES_SYNC, Date.now().toString());
    return response;
  },

  update: async (id: string, patch: Partial<ServiceInput> & Pick<Partial<Service>, "active">) => {
    const response = await api.patch<Service>(`/catalog-services/${id}`, patch);
    localStorage.setItem(LS_SERVICES_SYNC, Date.now().toString());
    return response;
  },

  async toggleActive(id: string): Promise<Service> {
    const response = await servicesApi.list(0, 1000);
    const target = response.content.find((service) => service.id === id);
    if (!target) throw new Error("Servicio no encontrado");
    return servicesApi.update(id, { active: !target.active });
  },

  del: async (id: string) => {
    const response = await api.del(`/catalog-services/${id}`);
    localStorage.setItem(LS_SERVICES_SYNC, Date.now().toString());
    return response;
  },
};
