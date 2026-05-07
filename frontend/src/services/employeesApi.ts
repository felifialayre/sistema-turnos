import { api } from "@/services/apiClient";

import type { Employee } from "./types";

export const LS_EMPLOYEES_SYNC = "sync_employees_list";

function syncEmployees() {
  localStorage.setItem(LS_EMPLOYEES_SYNC, Date.now().toString());
}

export const employeesApi = {
  list: () => api.get<Employee[]>("/employees"),

  create: async (data: Omit<Employee, "id" | "active">) => {
    const res = await api.post<Employee>("/employees", data);
    syncEmployees();
    return res;
  },

  update: async (id: string, patch: Partial<Employee>) => {
    const res = await api.patch<Employee>(`/employees/${id}`, patch);
    syncEmployees();
    return res;
  },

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
