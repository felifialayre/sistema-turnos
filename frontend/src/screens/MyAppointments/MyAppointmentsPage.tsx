import { useState } from "react";
import { Link } from "react-router-dom";

import PublicShell from "@/components/PublicLayout/PublicShell";
import { useAuth } from "@/models/auth/AuthContext";
import { type Appointment } from "@/services/appointmentsApi";
import { api } from "@/services/apiClient";

import AppointmentsTabs, { type AppointmentsTab } from "./components/AppointmentsTabs";
import { useMyAppointments } from "./hooks/useMyAppointments";

function formatDate(dateStr: string): string {
  return new Intl.DateTimeFormat("es-AR", {
    weekday: "long", day: "numeric", month: "long",
  }).format(new Date(`${dateStr}T00:00:00`));
}

function AppointmentCard({ appointment, onCancelled }: { appointment: Appointment; onCancelled: () => void }) {
  const [confirming, setConfirming] = useState(false);
  const [cancelling, setCancelling] = useState(false);
  const now = new Date();
  const appointmentEnd = new Date(`${appointment.date}T${appointment.endTime}`);
  const isPast = appointment.cancelled || appointmentEnd < now;

  const handleCancel = async () => {
    setCancelling(true);
    try {
      await api.del(`/client/appointments/${appointment.id}`);
      onCancelled();
    } catch {
      alert("No se pudo cancelar el turno.");
    } finally {
      setCancelling(false);
      setConfirming(false);
    }
  };

  return (
    <div
      className="pt-card pt-appointment-card"
      style={{
        padding: "20px 24px",
        marginBottom: 12,
        borderLeft: isPast ? undefined : "4px solid var(--pt-teal)",
        opacity: isPast ? 0.75 : 1,
        display: "flex",
        justifyContent: "space-between",
        alignItems: "flex-start",
      }}
    >
      <div>
        <div style={{ fontSize: 17, fontWeight: 700, marginBottom: 4 }}>{appointment.serviceName}</div>
        <div style={{ display: "flex", flexDirection: "column", gap: 4, marginBottom: 12 }}>
          <div style={{ fontSize: 14, color: "var(--pt-gray-600)" }}>
            📅 {formatDate(appointment.date)} · {appointment.startTime.slice(0, 5)} – {appointment.endTime.slice(0, 5)}
          </div>
          <div style={{ fontSize: 14, color: "var(--pt-gray-600)" }}>
            👤 {appointment.employeeName ?? "Cualquier disponible"}
          </div>
          {appointment.cancelled && appointment.cancellationReason && (
            <div style={{ fontSize: 13, color: "var(--pt-danger, #dc3545)" }}>
              Cancelado: {appointment.cancellationReason}
            </div>
          )}
        </div>
        {!appointment.cancelled && !isPast && (
          confirming ? (
            <div style={{ display: "flex", gap: 8, alignItems: "center" }}>
              <span style={{ fontSize: 13, color: "var(--pt-gray-600)" }}>¿Cancelar este turno?</span>
              <button className="pt-btn pt-btn-danger pt-btn-sm" onClick={handleCancel} disabled={cancelling}>
                {cancelling ? "Cancelando..." : "Sí, cancelar"}
              </button>
              <button className="pt-btn pt-btn-ghost pt-btn-sm" onClick={() => setConfirming(false)}>
                No
              </button>
            </div>
          ) : (
            <button className="pt-btn pt-btn-danger pt-btn-sm" onClick={() => setConfirming(true)}>
              Cancelar turno
            </button>
          )
        )}
      </div>
      <span
        className={`pt-badge ${appointment.cancelled ? "pt-badge-gray" : isPast ? "pt-badge-gray" : "pt-badge-teal"}`}
        style={{ fontSize: 12, padding: "5px 12px", whiteSpace: "nowrap" }}
      >
        {appointment.cancelled ? "Cancelado" : isPast ? "Pasado" : "Próximo"}
      </span>
    </div>
  );
}

export default function MyAppointmentsPage() {
  const { user } = useAuth();
  const [tab, setTab] = useState<AppointmentsTab>("upcoming");
  const { upcoming, past, loading, error, refetch } = useMyAppointments();

  const list: Appointment[] = tab === "upcoming" ? upcoming : past;

  const initials = user?.nombre
    ? user.nombre.split(" ").map((n: string) => n[0]).join("").slice(0, 2).toUpperCase()
    : user?.username?.[0]?.toUpperCase() ?? "?";

  return (
    <PublicShell authenticated userInitials={initials}>
      <div className="pt-container">
        <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 28 }}>
          <div>
            <h1 style={{ fontSize: 28, fontWeight: 700, color: "var(--pt-navy)" }}>Mis turnos</h1>
            <div className="pt-text-muted">{user?.username}</div>
          </div>
          <Link to="/reservar" className="pt-btn pt-btn-primary pt-btn-lg">+ Reservar nuevo turno</Link>
        </div>

        <AppointmentsTabs active={tab} upcomingCount={upcoming.length} onChange={setTab} />

        {loading && <p className="pt-text-muted" style={{ fontSize: 14 }}>Cargando tus turnos...</p>}
        {error && <p style={{ fontSize: 14, color: "#dc3545" }}>{error}</p>}

        {!loading && !error && list.map((appt) => (
          <AppointmentCard key={appt.id} appointment={appt} onCancelled={refetch} />
        ))}

        {!loading && !error && list.length === 0 && (
          <div className="pt-card pt-text-center" style={{ color: "var(--pt-gray-500)" }}>
            {tab === "upcoming" ? "No tenés turnos próximos." : "No tenés turnos pasados."}
          </div>
        )}
      </div>
    </PublicShell>
  );
}
