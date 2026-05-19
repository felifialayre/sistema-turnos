export default function ConfirmationDetailsCard() {
  const item = (label: string, value: string) => (
    <div>
      <div style={{ fontSize: 11, fontWeight: 600, color: "var(--pt-gray-500)", textTransform: "uppercase", letterSpacing: ".5px", marginBottom: 4 }}>{label}</div>
      <div style={{ fontSize: 15, fontWeight: 600, color: "var(--pt-navy)" }}>{value}</div>
    </div>
  );

  return (
    <div className="pt-card">
      <div className="pt-grid-2" style={{ rowGap: 18 }}>
        {item("Servicio", "Corte de pelo")}
        {item("Profesional", "María López")}
        {item("Fecha y hora", "Mié 22 May · 14:30")}
        {item("Lugar", "Av. Corrientes 1234")}
      </div>
    </div>
  );
}
