const ROWS: { label: string; value: string; muted?: boolean }[] = [
  { label: "Nombre", value: "Ana" },
  { label: "Apellido", value: "García" },
  { label: "Email", value: "ana@email.com" },
  { label: "Teléfono", value: "No configurado", muted: true },
];

export default function PersonalInfoSection() {
  return (
    <div className="pt-card" style={{ padding: 28, marginBottom: 20 }}>
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 20 }}>
        <div style={{ fontSize: 17, fontWeight: 600 }}>Datos personales</div>
        <button className="pt-btn pt-btn-ghost pt-btn-sm">Editar</button>
      </div>
      <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 16 }}>
        {ROWS.map((row) => (
          <div key={row.label}>
            <div
              style={{
                fontSize: 12,
                color: "var(--pt-gray-400)",
                fontWeight: 600,
                textTransform: "uppercase",
                letterSpacing: ".5px",
                marginBottom: 4,
              }}
            >
              {row.label}
            </div>
            <div style={{ fontWeight: row.muted ? 400 : 500, color: row.muted ? "var(--pt-gray-400)" : "inherit" }}>
              {row.value}
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}
