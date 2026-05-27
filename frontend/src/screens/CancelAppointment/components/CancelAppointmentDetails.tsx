import { type Appointment } from "@/services/appointmentsApi";

function formatDate(dateStr: string): string {
  return new Intl.DateTimeFormat("es-AR", {
    weekday: "long", day: "numeric", month: "long",
  }).format(new Date(`${dateStr}T00:00:00`));
}

export default function CancelAppointmentDetails({ appointment }: { appointment: Appointment }) {
  const rows: [string, string][] = [
    ["📅 Fecha", formatDate(appointment.date)],
    ["🕐 Hora", `${appointment.startTime.slice(0, 5)} – ${appointment.endTime.slice(0, 5)}`],
    ["👤 Profesional", appointment.employeeName ?? "Cualquier disponible"],
    ["💆 Servicio", appointment.serviceName],
  ];

  return (
    <div style={{ background: "var(--pt-gray-50)", borderRadius: "var(--pt-radius)", padding: 20, textAlign: "left", marginBottom: 24 }}>
      <div style={{ fontWeight: 700, fontSize: 16, color: "var(--pt-teal-dark)", marginBottom: 14 }}>{appointment.serviceName}</div>
      <div style={{ display: "flex", flexDirection: "column", gap: 8 }}>
        {rows.map(([k, v]) => (
          <div key={k} style={{ display: "flex", justifyContent: "space-between", fontSize: 14 }}>
            <span style={{ color: "var(--pt-gray-500)" }}>{k}</span>
            <strong>{v}</strong>
          </div>
        ))}
        {appointment.depositRequired && appointment.depositAmount && (
          <div style={{ borderTop: "1px solid var(--pt-gray-200)", paddingTop: 10, display: "flex", justifyContent: "space-between", fontSize: 14 }}>
            <span style={{ color: "var(--pt-gray-500)" }}>💳 Seña pagada</span>
            <strong style={{ color: "var(--pt-warning)" }}>
              ${Number(appointment.depositAmount).toLocaleString("es-AR", { minimumFractionDigits: 2 })}
            </strong>
          </div>
        )}
      </div>
    </div>
  );
}
