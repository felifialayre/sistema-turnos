import { useEffect, useState } from "react";

import { api } from "@/services/apiClient";
import { type Appointment } from "@/services/appointmentsApi";
import { type PageResponse } from "@/services/pagination";

export function useMyAppointments() {
  const [appointments, setAppointments] = useState<Appointment[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [tick, setTick] = useState(0);
  const refetch = () => setTick((t) => t + 1);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    setLoading(true);
    api
      .get<PageResponse<Appointment>>(`/client/appointments?page=${page}&size=100`)
      .then((response) => {
        setAppointments(response.content);
        setTotalPages(response.totalPages);
        setTotalElements(response.totalElements);
      })
      .catch(() => setError("No se pudieron cargar tus turnos."))
      .finally(() => setLoading(false));
  }, [tick, page]);

  const now = new Date();

  const upcoming = appointments
    .filter((a) => !a.cancelled && new Date(`${a.date}T${a.startTime}`) > now)
    .sort((a, b) => a.date.localeCompare(b.date) || a.startTime.localeCompare(b.startTime));

  const past = appointments
    .filter((a) => a.cancelled || new Date(`${a.date}T${a.startTime}`) <= now)
    .sort((a, b) => b.date.localeCompare(a.date) || b.startTime.localeCompare(a.startTime));

  return { upcoming, past, loading, error, refetch, page, setPage, totalPages, totalElements };
}