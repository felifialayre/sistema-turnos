import { useEffect, useState } from "react";

import { api } from "@/services/apiClient";
import { type Appointment } from "@/services/appointmentsApi";

export function useMyAppointments() {
  const [appointments, setAppointments] = useState<Appointment[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    setLoading(true);
    api
      .get<Appointment[]>("/client/appointments")
      .then(setAppointments)
      .catch(() => setError("No se pudieron cargar tus turnos."))
      .finally(() => setLoading(false));
  }, []);

  const today = new Date().toISOString().slice(0, 10);

  const upcoming = appointments.filter(
    (a) => a.date >= today && !a.cancelled
  );
  const past = appointments.filter(
    (a) => a.date < today || a.cancelled
  );

  return { upcoming, past, loading, error };
}