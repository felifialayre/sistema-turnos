import { useEffect, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";

import PublicShell from "@/components/PublicLayout/PublicShell";
import { api } from "@/services/apiClient";
import { type Appointment } from "@/services/appointmentsApi";
import { type PageResponse } from "@/services/pagination";

import CancelAppointmentDetails from "./components/CancelAppointmentDetails";
import CancellationPolicyNotice from "./components/CancellationPolicyNotice";

const CANCEL_MIN_HOURS = 2;

export default function CancelAppointmentPage() {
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

  if (loading) return <PublicShell authenticated><div className="pt-container pt-text-muted">Cargando...</div></PublicShell>;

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

  return (
    <PublicShell authenticated>
      <div style={{ maxWidth: 560, margin: "80px auto", padding: "0 24px" }}>
        <div className="pt-card" style={{ padding: 40, textAlign: "center" }}>
          <div style={{
            width: 72, height: 72, background: "var(--pt-warning-light)", borderRadius: "50%",
            display: "flex", alignItems: "center", justifyContent: "center", margin: "0 auto 20px",
          }}>
            <svg width="32" height="32" viewBox="0 0 24 24" fill="none" stroke="#856404" strokeWidth="2" strokeLinecap="round">
              <path d="M10.29 3.86L1.82 18a2 2 0 001.71 3h16.94a2 2 0 001.71-3L13.71 3.86a2 2 0 00-3.42 0z" />
              <line x1="12" y1="9" x2="12" y2="13" />
              <line x1="12" y1="17" x2="12.01" y2="17" />
            </svg>
          </div>
          <div style={{ fontSize: 24, fontWeight: 700, color: "var(--pt-navy)", marginBottom: 8 }}>
            {blockedReason ? "No se puede cancelar" : "¿Cancelar este turno?"}
          </div>
          <div className="pt-text-muted" style={{ marginBottom: 28 }}>
            {blockedReason ?? "Esta acción no se puede deshacer"}
          </div>
          {appointment && <CancelAppointmentDetails appointment={appointment} />}
          {appointment && !blockedReason && <CancellationPolicyNotice appointment={appointment} />}
          <div style={{ display: "flex", gap: 12 }}>
            <Link
              to="/mis-turnos"
              className={`pt-btn ${blockedReason ? "pt-btn-primary" : "pt-btn-ghost"} pt-btn-full pt-btn-lg`}
            >
              {blockedReason ? "Volver a mis turnos" : "No, mantener mi turno"}
            </Link>
            {!blockedReason && (
              <button
                type="button"
                className="pt-btn pt-btn-danger pt-btn-full pt-btn-lg"
                onClick={handleCancel}
                disabled={cancelling}
              >
                {cancelling ? "Cancelando..." : "Sí, cancelar"}
              </button>
            )}
          </div>
        </div>
      </div>
    </PublicShell>
  );
}
