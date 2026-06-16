import { useEffect, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";

import { api } from "@/services/apiClient";
import { type Appointment } from "@/services/appointmentsApi";
import { type PageResponse } from "@/services/pagination";

const CANCEL_MIN_HOURS = 2;

export function useCancelAppointmentPage() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const [appointment, setAppointment] = useState<Appointment | null>(null);
  const [cancelling, setCancelling] = useState(false);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!id) return;
    api.get<PageResponse<Appointment>>("/client/appointments?page=0&size=100")
      .then((response) => {
        const found = response.content.find((a) => String(a.id) === id);
        if (!found) navigate("/mis-turnos", { replace: true });
        else setAppointment(found);
      })
      .catch(() => navigate("/mis-turnos", { replace: true }))
      .finally(() => setLoading(false));
  }, [id, navigate]);

  const handleCancel = async () => {
    if (!appointment) return;
    setCancelling(true);
    try {
      await api.del(`/client/appointments/${appointment.id}`);
      navigate("/mis-turnos", { replace: true });
    } catch {
      alert("No se pudo cancelar el turno.");
      setCancelling(false);
    }
  };

  const now = new Date();
  const startDateTime = appointment
    ? new Date(`${appointment.date}T${appointment.startTime}`)
    : null;
  const hoursToStart = startDateTime
    ? (startDateTime.getTime() - now.getTime()) / 36e5
    : Infinity;
  const alreadyStarted = startDateTime ? startDateTime <= now : false;
  const withinPolicyWindow = !alreadyStarted && hoursToStart < CANCEL_MIN_HOURS;
  const blockedReason = alreadyStarted
    ? "Este turno ya empezó o finalizó, no podés cancelarlo."
    : withinPolicyWindow
      ? `Solo podés cancelar hasta ${CANCEL_MIN_HOURS} horas antes del turno.`
      : null;

  return {
    appointment,
    cancelling,
    loading,
    blockedReason,
    handleCancel,
  };
}

export type UseCancelAppointmentPageReturn = ReturnType<typeof useCancelAppointmentPage>;
