import { Alert } from "react-bootstrap";

import { DEFAULT_APERTURA, DEFAULT_CIERRE, DIAS, type UseProviderProfilePageReturn } from "./hooks/useProviderProfilePage";

export default function ProviderProfileView({
  user,
  profile,
  form,
  setForm,
  saving,
  saved,
  error,
  diasLabel,
  toggleDia,
  setDaySchedule,
  handleSave,
}: UseProviderProfilePageReturn) {
  return (
    <div>
      <h1 style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }} className="mb-1 text-dark">Mi perfil</h1>
      <p className="mb-4" style={{ color: "var(--gray-400)", fontSize: 14 }}>
        Editá los datos de tu local: nombre, horario de atención por día y días activos. Esta información se muestra en tu página pública.
      </p>

      <div className="row g-4">

        {/* Account details */}
        <div className="col-12 col-md-5">
          <div className="card border-0 shadow-sm h-100">
            <div className="card-header bg-white border-bottom d-flex align-items-center gap-2 py-3">
              <span style={{ fontSize: 18 }}>👤</span>
              <span className="fw-semibold" style={{ fontSize: 14 }}>Datos de la cuenta</span>
            </div>
            <div className="card-body">
              <div className="d-flex align-items-center gap-3 mb-4 pb-3 border-bottom">
                <div style={{
                  width: 52, height: 52, borderRadius: "50%",
                  background: "#e1f5ee", display: "flex", alignItems: "center",
                  justifyContent: "center", fontSize: 18, fontWeight: 600,
                  color: "#0f6e56", flexShrink: 0,
                }}>
                  {user?.nombre?.split(" ").map((n) => n[0]).slice(0, 2).join("").toUpperCase() ?? "?"}
                </div>
                <div>
                  <div className="fw-semibold" style={{ fontSize: 15 }}>{user?.nombre}</div>
                  <div className="text-muted small">{user?.rubro}</div>
                  <span style={{
                    display: "inline-flex", alignItems: "center", gap: 4,
                    fontSize: 11, fontWeight: 500, color: "#0f6e56",
                    background: "#e1f5ee", borderRadius: 20, padding: "2px 9px", marginTop: 4,
                  }}>✓ Cuenta verificada</span>
                </div>
              </div>
              {[
                { label: "Nombre", value: user?.nombre ?? "", icon: "👤" },
                { label: "Email",  value: user?.username ?? "", icon: "✉️" },
                { label: "Rubro",  value: user?.rubro ?? "", icon: "🏷️" },
              ].map(({ label, value, icon }) => (
                <div className="mb-3" key={label}>
                  <label className="form-label small fw-medium text-uppercase text-muted" style={{ letterSpacing: ".5px", fontSize: 11 }}>{label}</label>
                  <div className="form-control bg-light border d-flex align-items-center gap-2" style={{ fontSize: 14, color: "#2d3340" }}>
                    <span style={{ fontSize: 14 }}>{icon}</span>{value}
                  </div>
                </div>
              ))}
            </div>
          </div>
        </div>

        {/* Store details */}
        <div className="col-12 col-md-7">
          <div className="card border-0 shadow-sm h-100">
            <div className="card-header bg-white border-bottom d-flex align-items-center gap-2 py-3">
              <span style={{ fontSize: 18 }}>🏪</span>
              <span className="fw-semibold" style={{ fontSize: 14 }}>Datos del local</span>
            </div>
            <div className="card-body d-flex flex-column">

              <div className="mb-3">
                <label className="form-label small fw-medium text-uppercase text-muted" style={{ letterSpacing: ".5px", fontSize: 11 }}>
                  Nombre del local
                </label>
                <input
                  type="text"
                  className="form-control"
                  placeholder="Ej: Peluquería Ana García"
                  value={form.nombreLocal}
                  onChange={(e) => setForm({ ...form, nombreLocal: e.target.value })}
                  style={{ fontSize: 14 }}
                />
              </div>

              <div className="mb-3">
                <label className="form-label small fw-medium text-uppercase text-muted" style={{ letterSpacing: ".5px", fontSize: 11 }}>
                  Alias de Transferencia (Obligatorio)
                </label>
                <input
                  type="text"
                  className="form-control"
                  placeholder="Ej: mi.alias.mp"
                  value={form.transferAlias}
                  maxLength={20}
                  onChange={(e) => setForm({ ...form, transferAlias: e.target.value.replace(/[^a-zA-Z0-9.-]/g, "") })}
                  style={{ fontSize: 14 }}
                />
                <div className="form-text text-muted mt-1" style={{ fontSize: 11 }}>
                  Máximo 20 caracteres. Solo letras, números, puntos y guiones.
                </div>
              </div>

              <div className="mb-3">
                <label className="form-label small fw-medium text-uppercase text-muted" style={{ letterSpacing: ".5px", fontSize: 11 }}>
                  Días y horarios de atención
                </label>
                <div className="d-flex flex-wrap gap-2 mb-3">
                  {DIAS.map(({ num, label }) => {
                    const selected = form.diasAtencion.includes(num);
                    return (
                      <button
                        key={num}
                        type="button"
                        onClick={() => toggleDia(num)}
                        style={{
                          padding: "5px 12px", borderRadius: 20, fontSize: 13,
                          fontWeight: selected ? 500 : 400,
                          border: selected ? "1.5px solid #2a9d8f" : "1.5px solid #dee2e6",
                          background: selected ? "#e1f5ee" : "white",
                          color: selected ? "#0f6e56" : "#6c757d",
                          cursor: "pointer", transition: "all .15s",
                        }}
                      >
                        {label}
                      </button>
                    );
                  })}
                </div>

                {form.diasAtencion.length > 0 && (
                  <div className="d-flex flex-column gap-2">
                    {form.diasAtencion.map((num) => {
                      const dia = DIAS.find((d) => d.num === num)!;
                      const h = form.horariosPorDia[num] ?? { apertura: DEFAULT_APERTURA, cierre: DEFAULT_CIERRE };
                      const invalido = h.cierre <= h.apertura;
                      return (
                        <div key={num} className="d-flex align-items-center gap-2 p-2 rounded" style={{ background: "#f8f9fa", border: "1px solid #e9ecef" }}>
                          <span style={{ width: 80, fontSize: 13, fontWeight: 500, color: "#1a3a4a", flexShrink: 0 }}>
                            {dia.label}
                          </span>
                          <input
                            type="time"
                            className="form-control form-control-sm"
                            value={h.apertura}
                            onChange={(e) => setDaySchedule(num, "apertura", e.target.value)}
                            style={{ maxWidth: 110, borderColor: invalido ? "#dc3545" : undefined }}
                          />
                          <span style={{ fontSize: 12, color: "#9ba3ac" }}>–</span>
                          <input
                            type="time"
                            className="form-control form-control-sm"
                            value={h.cierre}
                            onChange={(e) => setDaySchedule(num, "cierre", e.target.value)}
                            style={{ maxWidth: 110, borderColor: invalido ? "#dc3545" : undefined }}
                          />
                          {invalido && <span style={{ fontSize: 11, color: "#dc3545", flexShrink: 0 }}>Cierre &gt; apertura</span>}
                        </div>
                      );
                    })}
                  </div>
                )}
              </div>

              {/* Preview */}
              <div style={{ background: "#f8f9fa", border: "1px dashed #dee2e6", borderRadius: 8, padding: "12px 14px", marginBottom: 16 }}>
                <div style={{ fontSize: 11, fontWeight: 500, color: "#9ba3ac", textTransform: "uppercase", letterSpacing: ".6px", marginBottom: 8 }}>
                  Vista previa en página pública
                </div>
                <div className="d-flex align-items-center gap-2 mb-1" style={{ fontSize: 13, color: "#5c6470" }}>
                  <span>🏪</span>
                  <span style={{ color: "#9ba3ac" }}>Nombre:</span>
                  <span className="fw-medium" style={{ color: "#1a3a4a" }}>
                    {form.nombreLocal || <span style={{ color: "#ccc", fontStyle: "italic" }}>sin nombre</span>}
                  </span>
                </div>
                <div className="d-flex align-items-center gap-2 mb-1" style={{ fontSize: 13, color: "#5c6470" }}>
                  <span>📅</span>
                  <span style={{ color: "#9ba3ac" }}>Días:</span>
                  <span className="fw-medium" style={{ color: "#1a3a4a" }}>{diasLabel()}</span>
                </div>
                {form.diasAtencion.length > 0 && (
                  <div style={{ fontSize: 12, color: "#5c6470", marginTop: 4, paddingLeft: 20 }}>
                    {form.diasAtencion.map((num) => {
                      const dia = DIAS.find((d) => d.num === num)!;
                      const h = form.horariosPorDia[num];
                      return h ? <div key={num}>{dia.short}: {h.apertura} – {h.cierre} hs</div> : null;
                    })}
                  </div>
                )}
              </div>

              {error && <Alert variant="danger"  className="py-2 small">{error}</Alert>}
              {saved  && <Alert variant="success" className="py-2 small">✓ Perfil guardado correctamente.</Alert>}

              <button
                className="btn btn-primary w-100 mt-auto"
                onClick={() => void handleSave()}
                disabled={saving || !profile}
                style={{ background: "#2a9d8f", borderColor: "#2a9d8f" }}
              >
                {saving ? "Guardando..." : "💾 Guardar cambios"}
              </button>
            </div>
          </div>
        </div>

      </div>
    </div>
  );
}
