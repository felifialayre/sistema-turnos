import { useCallback, useEffect, useState } from "react";

import { LS_EMPLOYEES_SYNC, employeesApi } from "@/services/employeesApi";
import type { Employee, EmployeeAvailabilityConfig } from "@/services/types";

export function useEmployeesAgenda(hasEmployees: boolean) {
  const [employees, setEmployees] = useState<Employee[]>([]);
  const [employeeServiceIds, setEmployeeServiceIds] = useState<Record<string, string[]>>({});
  const [employeeAvailability, setEmployeeAvailability] = useState<Record<string, EmployeeAvailabilityConfig[]>>({});

  const reset = () => {
    setEmployees([]);
    setEmployeeServiceIds({});
    setEmployeeAvailability({});
  };

  const load = useCallback(async () => {
    if (!hasEmployees) {
      reset();
      return;
    }

    const response = await employeesApi.list();
    const activeEmployees = response.content.filter((employee: Employee) => employee.active);
    setEmployees(activeEmployees);

    const assignments = await Promise.all(
      activeEmployees.map(async (employee) => {
        const assigned = await employeesApi.assignedServices(employee.id);
        return [String(employee.id), assigned.map((service) => String(service.id))] as const;
      }),
    );

    const availabilityEntries = await Promise.all(
      activeEmployees.map(async (employee) => {
        const availability = await employeesApi.availability(employee.id);
        return [employee.id, availability] as const;
      }),
    );

    setEmployeeServiceIds(Object.fromEntries(assignments));
    setEmployeeAvailability(Object.fromEntries(availabilityEntries));
  }, [hasEmployees]);

  useEffect(() => {
    load().catch(reset);
  }, [load]);

  useEffect(() => {
    const handleSync = (event: StorageEvent) => {
      if (event.key === LS_EMPLOYEES_SYNC) load().catch(reset);
    };
    const handleVisibility = () => {
      if (document.visibilityState === "visible") load().catch(() => {});
    };
    window.addEventListener("storage", handleSync);
    document.addEventListener("visibilitychange", handleVisibility);
    return () => {
      window.removeEventListener("storage", handleSync);
      document.removeEventListener("visibilitychange", handleVisibility);
    };
  }, [load]);

  return { employees, employeeServiceIds, employeeAvailability };
}
