export default function PersonalInfoCard() {
  return (
    <div className="pt-card" style={{ marginBottom: 24 }}>
      <div style={{ fontSize: 15, fontWeight: 600, marginBottom: 16 }}>Información personal</div>
      <div className="pt-form-row">
        <div className="pt-form-group">
          <label className="pt-form-label">Nombre</label>
          <input type="text" className="pt-form-input" defaultValue="Ana" />
        </div>
        <div className="pt-form-group">
          <label className="pt-form-label">Apellido</label>
          <input type="text" className="pt-form-input" defaultValue="García" />
        </div>
      </div>
      <div className="pt-form-group">
        <label className="pt-form-label">Email *</label>
        <input type="email" className="pt-form-input" defaultValue="ana@email.com" />
      </div>
      <div className="pt-form-group" style={{ marginBottom: 0 }}>
        <label className="pt-form-label">
          Teléfono <span style={{ fontWeight: 400, textTransform: "none", color: "var(--pt-gray-400)" }}>(opcional)</span>
        </label>
        <input type="tel" className="pt-form-input" placeholder="+54 11 xxxx xxxx" />
      </div>
    </div>
  );
}
