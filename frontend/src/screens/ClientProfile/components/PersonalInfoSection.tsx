export default function PersonalInfoSection() {
  const field = (label: string, value: string) => (
    <div className="pt-form-group" style={{ marginBottom: 0 }}>
      <label className="pt-form-label">{label}</label>
      <input className="pt-form-input" defaultValue={value} />
    </div>
  );

  return (
    <div className="pt-card">
      <h2 style={{ fontSize: 16, fontWeight: 600, marginBottom: 16, color: "var(--pt-navy)" }}>Datos personales</h2>
      <div className="pt-grid-2">
        {field("Nombre", "Ana")}
        {field("Apellido", "García")}
        {field("Email", "ana@email.com")}
        {field("Teléfono", "+54 11 5555-1234")}
      </div>
      <button className="pt-btn pt-btn-primary" style={{ marginTop: 18 }}>Guardar cambios</button>
    </div>
  );
}
