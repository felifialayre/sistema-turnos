const ROWS = [
  ["📅", "Fecha", "Martes 13 de mayo, 2026"],
  ["🕐", "Horario", "09:00 – 09:30 (30 min)"],
  ["👤", "Profesional", "Carla López"],
  ["📍", "Local", "Iramos Estética · Buenos Aires"],
];

export default function ConfirmationDetailsCard() {
  return (
    <div className="pt-card" style={{ marginBottom: 20 }}>
      <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 24 }}>
        <div>
          <div style={{ fontSize: 20, fontWeight: 700, color: "var(--pt-teal-dark)", marginBottom: 16 }}>Corte de pelo</div>
          <div style={{ display: "flex", flexDirection: "column", gap: 12 }}>
            {ROWS.map(([icon, k, v]) => (
              <div key={k} style={{ display: "flex", alignItems: "center", gap: 10 }}>
                <span style={{ fontSize: 18 }}>{icon}</span>
                <div>
                  <div style={{ fontSize: 12, color: "var(--pt-gray-400)" }}>{k}</div>
                  <div style={{ fontWeight: 600 }}>{v}</div>
                </div>
              </div>
            ))}
          </div>
        </div>
        <div style={{ background: "var(--pt-gray-50)", borderRadius: "var(--pt-radius)", padding: 20 }}>
          <div style={{ fontSize: 13, fontWeight: 600, color: "var(--pt-gray-500)", textTransform: "uppercase", letterSpacing: ".5px", marginBottom: 14 }}>
            Estado del pago
          </div>
          <div style={{ display: "flex", justifyContent: "space-between", fontSize: 14, marginBottom: 8 }}>
            <span style={{ color: "var(--pt-gray-500)" }}>Total</span><span>$3.500</span>
          </div>
          <div style={{ display: "flex", justifyContent: "space-between", fontSize: 14, marginBottom: 8 }}>
            <span style={{ color: "var(--pt-gray-500)" }}>Seña pagada</span>
            <span style={{ color: "var(--pt-success)", fontWeight: 700 }}>$1.050 ✓</span>
          </div>
          <div style={{ borderTop: "1px solid var(--pt-gray-200)", paddingTop: 10, display: "flex", justifyContent: "space-between", fontSize: 14 }}>
            <span style={{ color: "var(--pt-gray-500)" }}>Resto al llegar</span><strong>$2.450</strong>
          </div>
          <div style={{ marginTop: 14, padding: "10px 12px", background: "var(--pt-warning-light)", borderRadius: 8, fontSize: 12, color: "#856404" }}>
            ℹ️ La seña no es reembolsable si cancelás con menos de 24hs.
          </div>
        </div>
      </div>
    </div>
  );
}
