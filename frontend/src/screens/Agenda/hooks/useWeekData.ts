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

    let employeeId: number | null = null;
    if (employeeFilter !== "todos" && employeeFilter !== "prestador") {
      const parsed = Number(employeeFilter);
      if (Number.isFinite(parsed)) employeeId = parsed;
    }

    Promise.all([
      appointmentsApi.getByRange(from, to),
      appointmentsApi.getBlockedDays(from, to, employeeId),
      appointmentsApi.getBlockedDayDetails(from, to),
      appointmentsApi.getBlockedTimeRanges(from, to, null),
    ])
      .then(([appointmentsResponse, blocked, details, ranges]) => {
        setAppointments(appointmentsResponse);
        setBlockedDays(new Set(blocked));

        const byDate: Record<string, BlockedDayDetail[]> = {};
        for (const detail of details) {
          (byDate[detail.date] ??= []).push(detail);
        }
        setBlockedDetailsByDate(byDate);

        const rangesByDate: Record<string, BlockedTimeRange[]> = {};
        for (const range of ranges) {
          (rangesByDate[range.date] ??= []).push(range);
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
