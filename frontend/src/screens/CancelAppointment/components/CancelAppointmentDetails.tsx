const ROWS = [
  ["📅 Fecha", "Martes 13 de mayo"],
  ["🕐 Hora", "09:00 – 09:30"],
  ["👤 Profesional", "Carla López"],
  ["📍 Local", "Iramos Estética"],
];

export default function CancelAppointmentDetails() {
  return (
    <div style={{ background: "var(--pt-gray-50)", borderRadius: "var(--pt-radius)", padding: 20, textAlign: "left", marginBottom: 24 }}>
      <div style={{ fontWeight: 700, fontSize: 16, color: "var(--pt-teal-dark)", marginBottom: 14 }}>Corte de pelo</div>
      <div style={{ display: "flex", flexDirection: "column", gap: 8 }}>
        {ROWS.map(([k, v]) => (
          <div key={k} style={{ display: "flex", justifyContent: "space-between", fontSize: 14 }}>
            <span style={{ color: "var(--pt-gray-500)" }}>{k}</span>
            <strong>{v}</strong>
          </div>
        ))}
        <div
          style={{
            borderTop: "1px solid var(--pt-gray-200)",
            paddingTop: 10,
            display: "flex",
            justifyContent: "space-between",
            fontSize: 14,
          }}
        >
          <span style={{ color: "var(--pt-gray-500)" }}>💳 Seña pagada</span>
          <strong style={{ color: "var(--pt-warning)" }}>$1.050</strong>
        </div>
      </div>
    </div>
  );
}
