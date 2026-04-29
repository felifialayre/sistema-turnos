import { api } from "@/services/apiClient";
import type { Service } from "./types";

export const servicesApi = {
  list: () => api.get<Service[]>("/catalog-services"),
  create: (data: Omit<Service, "id" | "active">) => api.post<Service>("/catalog-services", data),
  update: (id: string, patch: Partial<Service>) => api.patch<Service>(`/catalog-services/${id}`, patch),
  async toggleActive(id: string): Promise<Service> {
    const list = await servicesApi.list();
    const target = list.find((s) => s.id === id);
    if (!target) throw new Error("Servicio no encontrado");
    return servicesApi.update(id, { active: !target.active });
  },
  remove: (id: string) => api.del(`/catalog-services/${id}`),
};