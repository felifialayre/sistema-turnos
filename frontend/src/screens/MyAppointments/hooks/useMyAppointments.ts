import { useEffect, useState } from "react";

import { api } from "@/services/apiClient";
import { type Appointment } from "@/services/appointmentsApi";

export function useMyAppointments() {
  const [appointments, setAppointments] = useState<Appointment[]>([]);
  const [tick, setTick] = useState(0);
  const refetch = () => setTick((t) => t + 1);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    setLoading(true);
    api
      .get<Appointment[]>("/client/appointments")
      .then(setAppointments)
      .catch(() => setError("No se pudieron cargar tus turnos."))
      .finally(() => setLoading(false));
  }, [tick]);

  const now = new Date();

  const upcoming = appointments
    .filter((a) => !a.cancelled && new Date(`${a.date}T${a.endTime}`) >= now)
    .sort((a, b) => a.date.localeCompare(b.date) || a.startTime.localeCompare(b.startTime));

  const past = appointments
    .filter((a) => a.cancelled || new Date(`${a.date}T${a.endTime}`) < now)
    .sort((a, b) => b.date.localeCompare(a.date) || b.startTime.localeCompare(a.startTime));

  return { upcoming, past, loading, error, refetch };
}