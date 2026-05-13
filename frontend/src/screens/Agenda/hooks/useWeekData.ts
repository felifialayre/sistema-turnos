import { useCallback, useEffect, useState } from "react";

import {
  type Appointment,
  type BlockedDayDetail,
  type BlockedTimeRange,
  appointmentsApi,
} from "@/services/appointmentsApi";

import { toDateString } from "../../../components/AgendaComponents/utils/date";

export function useWeekData(weekStart: Date, weekEnd: Date, employeeFilter: string) {
  const [appointments, setAppointments] = useState<Appointment[]>([]);
  const [blockedDays, setBlockedDays] = useState<Set<string>>(new Set());
  const [blockedRangesByDate, setBlockedRangesByDate] = useState<Record<string, BlockedTimeRange[]>>({});
  const [blockedDetailsByDate, setBlockedDetailsByDate] = useState<Record<string, BlockedDayDetail[]>>({});
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const loadWeekData = useCallback(() => {
    setLoading(true);
    setError(null);
    const from = toDateString(weekStart);
    const to = toDateString(weekEnd);

    let empId: number | null = null;
    if (employeeFilter !== "todos" && employeeFilter !== "prestador") {
      const parsed = Number(employeeFilter);
      if (Number.isFinite(parsed)) empId = parsed;
    }

    Promise.all([
      appointmentsApi.getByRange(from, to),
      appointmentsApi.getBlockedDays(from, to, empId),
      appointmentsApi.getBlockedDayDetails(from, to),
      appointmentsApi.getBlockedTimeRanges(from, to, null),
    ])
      .then(([appts, blocked, details, ranges]) => {
        setAppointments(appts);
        setBlockedDays(new Set(blocked));

        const byDate: Record<string, BlockedDayDetail[]> = {};
        for (const d of details) {
          (byDate[d.date] ??= []).push(d);
        }
        setBlockedDetailsByDate(byDate);

        const rangesByDate: Record<string, BlockedTimeRange[]> = {};
        for (const r of ranges) {
          (rangesByDate[r.date] ??= []).push(r);
        }
        setBlockedRangesByDate(rangesByDate);
      })
      .catch(() => setError("Error al cargar los turnos."))
      .finally(() => setLoading(false));
  }, [weekStart, weekEnd, employeeFilter]);

  useEffect(() => {
    loadWeekData();
  }, [loadWeekData]);

  return {
    appointments,
    setAppointments,
    blockedDays,
    blockedRangesByDate,
    blockedDetailsByDate,
    loading,
    error,
    reload: loadWeekData,
  };
}
