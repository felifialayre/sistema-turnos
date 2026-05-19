const STATS = [
  { value: 5, label: "turnos totales", bg: "var(--pt-teal-light)", color: "var(--pt-teal-dark)" },
  { value: 4, label: "completados", bg: "var(--pt-success-light)", color: "var(--pt-success)" },
  { value: 1, label: "cancelados", bg: "var(--pt-gray-100)", color: "var(--pt-gray-600)" },
];

export default function ClientStatsSection() {
  return (
    <div className="pt-card" style={{ padding: 28 }}>
      <div style={{ fontSize: 17, fontWeight: 600, marginBottom: 20 }}>Estadísticas</div>
      <div style={{ display: "grid", gridTemplateColumns: "repeat(3,1fr)", gap: 16 }}>
        {STATS.map((s) => (
          <div key={s.label} style={{ textAlign: "center", padding: 20, background: s.bg, borderRadius: "var(--pt-radius)" }}>
            <div style={{ fontSize: 28, fontWeight: 700, color: s.color }}>{s.value}</div>
            <div style={{ fontSize: 13, color: "var(--pt-gray-500)" }}>{s.label}</div>
          </div>
        ))}
      </div>
    </div>
  );
}
