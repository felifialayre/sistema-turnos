export default function ClientStatsSection() {
  const stat = (value: string, label: string) => (
    <div className="pt-card pt-text-center" style={{ padding: "20px 12px" }}>
      <div style={{ fontSize: 28, fontWeight: 700, color: "var(--pt-teal)" }}>{value}</div>
      <div style={{ fontSize: 13, color: "var(--pt-gray-500)", marginTop: 4 }}>{label}</div>
    </div>
  );

  return (
    <div>
      <h2 style={{ fontSize: 16, fontWeight: 600, marginBottom: 12, color: "var(--pt-navy)" }}>Mi actividad</h2>
      <div className="pt-grid-3">
        {stat("12", "Turnos totales")}
        {stat("9", "Completados")}
        {stat("$ 14.500", "Total gastado")}
      </div>
    </div>
  );
}
