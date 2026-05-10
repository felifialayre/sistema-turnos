import { api } from "@/services/apiClient";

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
  list: () => api.get<Employee[]>("/employees"),

  create: async (data: Omit<Employee, "id" | "active" | "providerProfile">) => {
    const res = await api.post<Employee>("/employees", data);
    syncEmployees();
    return res;
  },

  update: async (id: string, patch: Partial<Employee>) => {
    const res = await api.patch<Employee>(`/employees/${id}`, patch);
    syncEmployees();
    return res;
  },

  assignedServices: (id: string) => api.get<Service[]>(`/employees/${id}/services`),

  providerProfile: () => api.get<Employee>("/employees/provider-profile"),

  activateProviderProfile: async () => {
    const res = await api.patch<Employee>("/employees/provider-profile/activate");
    syncEmployees();
    return res;
  },

  deactivateProviderProfile: async () => {
    const res = await api.patch<Employee>("/employees/provider-profile/deactivate");
    syncEmployees();
    return res;
  },

  replaceAssignedServices: async (id: string, serviceIds: string[]) => {
    const res = await api.patch<Service[]>(`/employees/${id}/services`, {
      serviceIds: serviceIds.map(Number),
    });
    syncEmployees();
    return res;
  },

  removalImpact: (employeeId: string, serviceId: string) =>
    api.get<EmployeeServiceRemovalImpact>(`/employees/${employeeId}/services/${serviceId}/removal-impact`),

  availability: (id: string) => api.get<EmployeeAvailabilityConfig[]>(`/employees/${id}/availability`),

  updateAvailability: async (id: string, data: EmployeeAvailabilityConfig[]) => {
    const res = await api.put<EmployeeAvailabilityConfig[]>(`/employees/${id}/availability`, data);
    syncEmployees();
    return res;
  },

  availabilityImpact: (id: string, data: EmployeeAvailabilityConfig[]) =>
    api.post<EmployeeAvailabilityImpact>(`/employees/${id}/availability/impact`, data),

  activate: async (id: string) => {
    const res = await api.patch<Employee>(`/employees/${id}/activate`);
    syncEmployees();
    return res;
  },

  deactivate: async (id: string) => {
    const res = await api.patch<Employee>(`/employees/${id}/deactivate`);
    syncEmployees();
    return res;
  },

  del: async (id: string) => {
    const res = await api.del(`/employees/${id}`);
    syncEmployees();
    return res;
  },
};
