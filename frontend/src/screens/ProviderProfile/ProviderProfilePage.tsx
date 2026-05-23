import { useEffect, useState } from "react";
import { Alert } from "react-bootstrap";

import { useAuth } from "@/models/auth/AuthContext";
import { api } from "@/services/apiClient";

interface ProviderProfile {
  nombre: string;
  username: string;
  rubro: string;
  nombreLocal: string | null;
  horarioApertura: string | null;
  horarioCierre: string | null;
  diasAtencion: number[] | null;
}

const DIAS = [
  { num: 1, label: "Lunes", short: "Lu" },
  { num: 2, label: "Martes", short: "Ma" },
  { num: 3, label: "Miércoles", short: "Mi" },
  { num: 4, label: "Jueves", short: "Ju" },
  { num: 5, label: "Viernes", short: "Vi" },
  { num: 6, label: "Sábado", short: "Sa" },
  { num: 7, label: "Domingo", short: "Do" },
];

export default function ProviderProfilePage() {
  const { user } = useAuth();
  const [profile, setProfile] = useState<ProviderProfile | null>(null);
  const [form, setForm] = useState({
    nombreLocal: "",
    horarioApertura: "",
    horarioCierre: "",
    diasAtencion: [1, 2, 3, 4, 5] as number[],
  });
  const [saving, setSaving] = useState(false);
  const [saved, setSaved] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    api.get<ProviderProfile>("/profile").then((data) => {
      setProfile(data);
      setForm({
        nombreLocal: data.nombreLocal ?? "",
        horarioApertura: data.horarioApertura ?? "09:00",
        horarioCierre: data.horarioCierre ?? "18:00",
        diasAtencion: data.diasAtencion ?? [1, 2, 3, 4, 5],
      });
    });
  }, []);

  const toggleDia = (num: number) => {
    setForm((prev) => ({
      ...prev,
      diasAtencion: prev.diasAtencion.includes(num)
        ? prev.diasAtencion.filter((d) => d !== num)
        : [...prev.diasAtencion, num].sort(),
    }));
  };

  const handleSave = async () => {
    setSaving(true);
    setError("");
    setSaved(false);
    try {
      const updated = await api.put<ProviderProfile>("/profile", form);
      setProfile(updated);
      setSaved(true);
      setTimeout(() => setSaved(false), 3000);
    } catch {
      setError("No se pudo guardar el perfil.");
    } finally {
      setSaving(false);
    }
  };

  const diasLabel = () => {
    if (form.diasAtencion.length === 0) return "Sin días configurados";
    const nombres = form.diasAtencion.map((d) => DIAS.find((x) => x.num === d)?.short ?? "");
    return nombres.join(" · ");
  };

  return (
    <div>
      <h1 style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }} className="mb-1 text-dark">Mi perfil</h1>
      <p className="text-muted small mb-4">Administrá los datos de tu cuenta y del local.</p>

      <div className="row g-4">

        {/* Datos de la cuenta */}
        <div className="col-12 col-md-6">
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
                  }}>
                    ✓ Cuenta verificada
                  </span>
                </div>
              </div>

              {[
                { label: "Nombre", value: user?.nombre ?? "", icon: "👤" },
                { label: "Email", value: user?.username ?? "", icon: "✉️" },
                { label: "Rubro", value: user?.rubro ?? "", icon: "🏷️" },
              ].map(({ label, value, icon }) => (
                <div className="mb-3" key={label}>
                  <label className="form-label small fw-medium text-uppercase text-muted" style={{ letterSpacing: ".5px", fontSize: 11 }}>
                    {label}
                  </label>
                  <div className="form-control bg-light border d-flex align-items-center gap-2" style={{ fontSize: 14, color: "#2d3340" }}>
                    <span style={{ fontSize: 14 }}>{icon}</span>
                    {value}
                  </div>
                </div>
              ))}
            </div>
          </div>
        </div>

        {/* Datos del local */}
        <div className="col-12 col-md-6">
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
                  placeholder="Ej: Peluquería Mailen"
                  value={form.nombreLocal}
                  onChange={(e) => setForm({ ...form, nombreLocal: e.target.value })}
                  style={{ fontSize: 14 }}
                />
              </div>

              <div className="mb-3">
                <label className="form-label small fw-medium text-uppercase text-muted" style={{ letterSpacing: ".5px", fontSize: 11 }}>
                  Horario de atención
                </label>
                <div className="row g-2">
                  <div className="col-6">
                    <label className="form-label small text-muted" style={{ fontSize: 12 }}>Apertura</label>
                    <input
                      type="time"
                      className="form-control"
                      value={form.horarioApertura}
                      onChange={(e) => setForm({ ...form, horarioApertura: e.target.value })}
                      style={{ fontSize: 14 }}
                    />
                  </div>
                  <div className="col-6">
                    <label className="form-label small text-muted" style={{ fontSize: 12 }}>Cierre</label>
                    <input
                      type="time"
                      className="form-control"
                      value={form.horarioCierre}
                      onChange={(e) => setForm({ ...form, horarioCierre: e.target.value })}
                      style={{ fontSize: 14 }}
                    />
                  </div>
                </div>
              </div>

              <div className="mb-3">
                <label className="form-label small fw-medium text-uppercase text-muted" style={{ letterSpacing: ".5px", fontSize: 11 }}>
                  Días de atención
                </label>
                <div className="d-flex flex-wrap gap-2">
                  {DIAS.map(({ num, label }) => {
                    const selected = form.diasAtencion.includes(num);
                    return (
                      <button
                        key={num}
                        type="button"
                        onClick={() => toggleDia(num)}
                        style={{
                          padding: "5px 12px",
                          borderRadius: 20,
                          fontSize: 13,
                          fontWeight: selected ? 500 : 400,
                          border: selected ? "1.5px solid #2a9d8f" : "1.5px solid #dee2e6",
                          background: selected ? "#e1f5ee" : "white",
                          color: selected ? "#0f6e56" : "#6c757d",
                          cursor: "pointer",
                          transition: "all .15s",
                        }}
                      >
                        {label}
                      </button>
                    );
                  })}
                </div>
              </div>

              {/* Vista previa */}
              <div style={{
                background: "#f8f9fa",
                border: "1px dashed #dee2e6",
                borderRadius: 8,
                padding: "12px 14px",
                marginBottom: 16,
              }}>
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
                  <span>🕒</span>
                  <span style={{ color: "#9ba3ac" }}>Horario:</span>
                  <span className="fw-medium" style={{ color: "#1a3a4a" }}>
                    {form.horarioApertura && form.horarioCierre
                      ? `${form.horarioApertura} – ${form.horarioCierre} hs`
                      : <span style={{ color: "#ccc", fontStyle: "italic" }}>sin horario</span>}
                  </span>
                </div>
                <div className="d-flex align-items-start gap-2" style={{ fontSize: 13, color: "#5c6470" }}>
                  <span>📅</span>
                  <span style={{ color: "#9ba3ac" }}>Días:</span>
                  <span className="fw-medium" style={{ color: "#1a3a4a" }}>
                    {diasLabel()}
                  </span>
                </div>
              </div>

              {error && <Alert variant="danger" className="py-2 small">{error}</Alert>}
              {saved && <Alert variant="success" className="py-2 small">✓ Perfil guardado correctamente.</Alert>}

              <button
                className="btn btn-primary w-100 mt-auto"
                onClick={handleSave}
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