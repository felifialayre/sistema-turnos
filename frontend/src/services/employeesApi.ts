import { api } from "@/services/apiClient";
import { type PageResponse } from "@/services/pagination";

import type {
  Employee,
  EmployeeAvailabilityConfig,
  EmployeeAvailabilityImpact,
  EmployeeServiceRemovalImpact,
  Service,
} from "./types";

export const LS_EMPLOYEES_SYNC = "sync_employees_list";

function syncEmployees() {
  localStorage.setItem(LS_EMPLOYEES_SYNC, Date.now().toString());
}

export const employeesApi = {
  list: (page: number = 0, pageSize: number = 10, sort?: string) =>
    api.get<PageResponse<Employee>>(
      `/employees?page=${page}&size=${pageSize}${sort ? `&sort=${encodeURIComponent(sort)}` : ""}`,
    ),

  create: async (data: Omit<Employee, "id" | "active" | "providerProfile">) => {
    const response = await api.post<Employee>("/employees", data);
    syncEmployees();
    return response;
  },

  update: async (id: string, patch: Partial<Employee>) => {
    const response = await api.patch<Employee>(`/employees/${id}`, patch);
    syncEmployees();
    return response;
  },

  assignedServices: (id: string) => api.get<Service[]>(`/employees/${id}/services`),

  providerProfile: () => api.get<Employee>("/employees/provider-profile"),

  activateProviderProfile: async () => {
    const response = await api.patch<Employee>("/employees/provider-profile/activate");
    syncEmployees();
    return response;
  },

  deactivateProviderProfile: async () => {
    const response = await api.patch<Employee>("/employees/provider-profile/deactivate");
    syncEmployees();
    return response;
  },

  replaceAssignedServices: async (id: string, serviceIds: string[]) => {
    const response = await api.patch<Service[]>(`/employees/${id}/services`, {
      serviceIds: serviceIds.map(Number),
    });
    syncEmployees();
    return response;
  },

  removalImpact: (employeeId: string, serviceId: string) =>
    api.get<EmployeeServiceRemovalImpact>(`/employees/${employeeId}/services/${serviceId}/removal-impact`),

  availability: (id: string) => api.get<EmployeeAvailabilityConfig[]>(`/employees/${id}/availability`),

  updateAvailability: async (id: string, data: EmployeeAvailabilityConfig[]) => {
    const response = await api.put<EmployeeAvailabilityConfig[]>(`/employees/${id}/availability`, data);
    syncEmployees();
    return response;
  },

  availabilityImpact: (id: string, data: EmployeeAvailabilityConfig[]) =>
    api.post<EmployeeAvailabilityImpact>(`/employees/${id}/availability/impact`, data),

  activate: async (id: string) => {
    const response = await api.patch<Employee>(`/employees/${id}/activate`);
    syncEmployees();
    return response;
  },

  deactivate: async (id: string) => {
    const response = await api.patch<Employee>(`/employees/${id}/deactivate`);
    syncEmployees();
    return response;
  },

  previewEliminacion: (id: string) =>
    api.get<{ turnosFuturos: number }>(`/employees/${id}/preview-eliminacion`),

  del: async (id: string) => {
    const response = await api.del(`/employees/${id}`);
    syncEmployees();
    return response;
  },

  deactivationImpact: (id: string) =>
    api.get<EmployeeAvailabilityImpact>(`/employees/${id}/deactivation-impact`),
};
