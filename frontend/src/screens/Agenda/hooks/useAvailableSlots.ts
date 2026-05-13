import { useEffect, useState } from "react";

import { appointmentsApi } from "@/services/appointmentsApi";
import { scheduleApi } from "@/services/scheduleApi";
import type { Employee, EmployeeAvailabilityConfig } from "@/services/types";

interface Args {
  catalogServiceId: number;
  date: string;
  assignedTo: string;
  hasEmployees: boolean;
  employees: Employee[];
  employeeServiceIds: Record<string, string[]>;
  employeeAvailability: Record<string, EmployeeAvailabilityConfig[]>;
  onFirstSlot: (slot: string) => void;
}

export function useAvailableSlots({
  catalogServiceId,
  date,
  assignedTo,
  hasEmployees,
  employees,
  employeeServiceIds,
  employeeAvailability,
  onFirstSlot,
}: Args) {
  const [activeDays, setActiveDays] = useState<number[]>([]);
  const [availableSlots, setAvailableSlots] = useState<string[]>([]);
  const [loadingSlots, setLoadingSlots] = useState(false);

  useEffect(() => {
    if (!catalogServiceId) {
      setActiveDays([]);
      return;
    }
    scheduleApi
      .getByService(String(catalogServiceId))
      .then((configs) => {
        const days = configs
          .filter((config) => config.active)
          .map((config) => (config.dayOfWeek === 7 ? 0 : config.dayOfWeek));
        setActiveDays(days);
      })
      .catch(() => setActiveDays([]));
  }, [catalogServiceId]);

  useEffect(() => {
    if (!catalogServiceId || !date) {
      setAvailableSlots([]);
      return;
    }

    const selectedJsDay = new Date(date + "T00:00:00").getDay();
    if (activeDays.length > 0 && !activeDays.includes(selectedJsDay)) {
      setAvailableSlots([]);
      return;
    }

    if (hasEmployees && !assignedTo) {
      const selectedDay = selectedJsDay || 7;
      const hasAvailableEmployee = employees.some((employee) => {
        const id = String(employee.id);
        const isAssigned = employeeServiceIds[id]?.includes(String(catalogServiceId));
        const isAvailable = employeeAvailability[id]?.some(
          (config) => config.dayOfWeek === selectedDay && config.active,
        );
        return isAssigned && isAvailable;
      });
      if (!hasAvailableEmployee) {
        setAvailableSlots([]);
        return;
      }
    }

    setLoadingSlots(true);
    const employeeId = assignedTo ? Number(assignedTo) : undefined;
    const params = new URLSearchParams({
      serviceId: String(catalogServiceId),
      date,
      ...(employeeId ? { employeeId: String(employeeId) } : {}),
    });
    appointmentsApi
      .getAvailableSlots(params.toString())
      .then((slots) => {
        setAvailableSlots(slots);
        if (slots.length > 0) onFirstSlot(slots[0]);
      })
      .catch(() => setAvailableSlots([]))
      .finally(() => setLoadingSlots(false));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [activeDays, assignedTo, employeeAvailability, employeeServiceIds, employees, catalogServiceId, date, hasEmployees]);

  return { activeDays, availableSlots, loadingSlots };
}
