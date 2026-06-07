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

    Promise.all([appointmentsApi.getByRange(from, to), appointmentsApi.getBlocks(from, to)])
      .then(([appointmentsResponse, blocks]) => {
        setAppointments(appointmentsResponse);

        const matchesEmployeeScope = (b: { employeeId: number | null }) =>
          employeeId === null ? b.employeeId === null : b.employeeId === null || b.employeeId === employeeId;

        const fullDays = new Set(blocks.filter((b) => b.fullDay && matchesEmployeeScope(b)).map((b) => b.date));
        setBlockedDays(fullDays);

        const byDate: Record<string, BlockedDayDetail[]> = {};
        for (const b of blocks.filter((block) => block.fullDay)) {
          (byDate[b.date] ??= []).push({
            id: b.id,
            date: b.date,
            employeeId: b.employeeId,
            employeeName: b.employeeName,
            reason: b.reason,
          });
        }
        setBlockedDetailsByDate(byDate);

        const rangesByDate: Record<string, BlockedTimeRange[]> = {};
        for (const b of blocks.filter((block) => !block.fullDay)) {
          (rangesByDate[b.date] ??= []).push({
            id: b.id,
            date: b.date,
            startTime: b.startTime ?? "",
            endTime: b.endTime ?? "",
            employeeId: b.employeeId,
            employeeName: b.employeeName,
            reason: b.reason,
          });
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
