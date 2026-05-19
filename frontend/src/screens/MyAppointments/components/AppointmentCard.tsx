import { Link } from "react-router-dom";

import { type PublicAppointment } from "@/screens/PublicHome/publicMockData";

interface AppointmentCardProps {
  appointment: PublicAppointment;
}

export default function AppointmentCard({ appointment }: AppointmentCardProps) {
  return (
    <div
      className="pt-card"
      style={{
        padding: "20px 24px",
        marginBottom: 12,
        display: "grid",
        gridTemplateColumns: "1fr auto",
        gap: 16,
        alignItems: "start",
        borderLeft: appointment.past ? undefined : "4px solid var(--pt-teal)",
        opacity: appointment.past ? 0.75 : 1,
      }}
    >
      <div>
        <div style={{ fontSize: 17, fontWeight: 700, marginBottom: 4 }}>{appointment.serviceName}</div>
        <div style={{ display: "flex", flexDirection: "column", gap: 4, marginBottom: 12 }}>
          <div style={{ fontSize: 14, color: "var(--pt-gray-600)" }}>📅 {appointment.date} · {appointment.time}</div>
          <div style={{ fontSize: 14, color: "var(--pt-gray-600)" }}>👤 {appointment.employee} · {appointment.venue}</div>
          <div
            style={{
              fontSize: 14,
              color: appointment.paymentTone === "success" ? "var(--pt-success)" : "var(--pt-gray-400)",
              fontWeight: appointment.paymentTone === "success" ? 500 : 400,
            }}
          >
            {appointment.paymentTone === "success" ? "💳 " : ""}{appointment.paymentLine}
          </div>
        </div>
        <Link to={`/cancelar/${appointment.id}`} className="pt-btn pt-btn-danger pt-btn-sm">Cancelar turno</Link>
      </div>
      <span
        className={`pt-badge ${appointment.statusTone === "teal" ? "pt-badge-teal" : "pt-badge-gray"}`}
        style={{ fontSize: 12, padding: "5px 12px" }}
      >
        {appointment.statusLabel}
      </span>
    </div>
  );
}
