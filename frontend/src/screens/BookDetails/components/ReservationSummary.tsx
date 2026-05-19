const SUMMARY = [
  ["Servicio", "Corte de pelo"],
  ["Fecha", "Mar 13 mayo"],
  ["Horario", "09:00 – 09:30"],
  ["Profesional", "Carla López"],
  ["Local", "Iramos Estética"],
];

export default function ReservationSummary() {
  return (
    <div className="pt-sidebar">
      <div style={{ fontSize: 15, fontWeight: 600, marginBottom: 16, color: "var(--pt-navy)" }}>Resumen de tu reserva</div>
      <div style={{ display: "flex", flexDirection: "column", gap: 10, marginBottom: 20 }}>
        {SUMMARY.map(([k, v]) => (
          <div key={k} style={{ display: "flex", justifyContent: "space-between", fontSize: 14 }}>
            <span style={{ color: "var(--pt-gray-500)" }}>{k}</span>
            <strong>{v}</strong>
          </div>
        ))}
      </div>
      <div style={{ borderTop: "1px solid var(--pt-gray-200)", paddingTop: 16 }}>
        <div style={{ display: "flex", justifyContent: "space-between", fontSize: 14, marginBottom: 6 }}>
          <span style={{ color: "var(--pt-gray-500)" }}>Total</span>
          <span>$3.500</span>
        </div>
        <div style={{ display: "flex", justifyContent: "space-between", fontSize: 16, fontWeight: 700, color: "var(--pt-teal-dark)" }}>
          <span>Seña ahora</span>
          <span>$1.050</span>
        </div>
        <div style={{ display: "flex", justifyContent: "space-between", fontSize: 13, color: "var(--pt-gray-400)", marginTop: 4 }}>
          <span>Al llegar</span>
          <span>$2.450</span>
        </div>
      </div>
    </div>
  );
}
