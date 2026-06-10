import { useEffect, useState } from "react";
import { Alert } from "react-bootstrap";

import { useAuth } from "@/models/auth/AuthContext";
import { api } from "@/services/apiClient";

interface DaySchedule { apertura: string; cierre: string; }

interface ProviderProfile {
  nombre: string;
  username: string;
  rubro: string;
  nombreLocal: string | null;
  horarioApertura: string | null;
  horarioCierre: string | null;
  diasAtencion: number[] | null;
  horariosPorDia: Record<number, DaySchedule> | null;
  transferAlias: string | null;
}

const DIAS = [
  { num: 1, label: "Lunes",     short: "Lu" },
  { num: 2, label: "Martes",    short: "Ma" },
  { num: 3, label: "Miércoles", short: "Mi" },
  { num: 4, label: "Jueves",    short: "Ju" },
  { num: 5, label: "Viernes",   short: "Vi" },
  { num: 6, label: "Sábado",    short: "Sa" },
  { num: 7, label: "Domingo",   short: "Do" },
];

const DEFAULT_APERTURA = "09:00";
const DEFAULT_CIERRE   = "18:00";

function buildDefaultSchedule(dias: number[]): Record<number, DaySchedule> {
  return Object.fromEntries(dias.map((d) => [d, { apertura: DEFAULT_APERTURA, cierre: DEFAULT_CIERRE }]));
}

export default function ProviderProfilePage() {
  const { user } = useAuth();
  const [profile, setProfile] = useState<ProviderProfile | null>(null);
  const [form, setForm] = useState({
    nombreLocal: "",
    transferAlias: "",
    diasAtencion: [1, 2, 3, 4, 5] as number[],
    horariosPorDia: buildDefaultSchedule([1, 2, 3, 4, 5]) as Record<number, DaySchedule>,
  });
  const [saving, setSaving] = useState(false);
  const [saved,  setSaved]  = useState(false);
  const [error,  setError]  = useState("");

  useEffect(() => {
    api.get<ProviderProfile>("/profile").then((data) => {
      setProfile(data);
      const dias = data.diasAtencion ?? [1, 2, 3, 4, 5];
      const horariosPorDia: Record<number, DaySchedule> =
        data.horariosPorDia
          ? Object.fromEntries(
              Object.entries(data.horariosPorDia).map(([k, v]) => [Number(k), v])
            )
          : buildDefaultSchedule(dias);
      dias.forEach((d) => {
        if (!horariosPorDia[d]) {
          horariosPorDia[d] = {
            apertura: data.horarioApertura ?? DEFAULT_APERTURA,
            cierre:   data.horarioCierre   ?? DEFAULT_CIERRE,
          };
        }
      });
      setForm({ 
        nombreLocal: data.nombreLocal ?? "", 
        transferAlias: data.transferAlias ?? "",
        diasAtencion: dias, 
        horariosPorDia 
      });
    });
  }, []);

  const toggleDia = (num: number) => {
    setForm((prev) => {
      const activo = prev.diasAtencion.includes(num);
      const nuevasDias = activo
        ? prev.diasAtencion.filter((d) => d !== num)
        : [...prev.diasAtencion, num].sort((a, b) => a - b);
      const nuevosHorarios = { ...prev.horariosPorDia };
      if (!activo && !nuevosHorarios[num]) {
        nuevosHorarios[num] = { apertura: DEFAULT_APERTURA, cierre: DEFAULT_CIERRE };
      }
      return { ...prev, diasAtencion: nuevasDias, horariosPorDia: nuevosHorarios };
    });
  };

  const setDaySchedule = (dia: number, field: keyof DaySchedule, value: string) => {
    setForm((prev) => ({
      ...prev,
      horariosPorDia: {
        ...prev.horariosPorDia,
        [dia]: { ...prev.horariosPorDia[dia], [field]: value },
      },
    }));
  };

  const handleSave = async () => {
    setSaving(true);
    setError("");
    setSaved(false);

    if (!form.transferAlias || form.transferAlias.trim() === "") {
      setError("El Alias de transferencia es obligatorio.");
      setSaving(false);
      return;
    }

    if (form.transferAlias.length > 20) {
      setError("El Alias no puede exceder los 20 caracteres.");
      setSaving(false);
      return;
    }

    const aliasRegex = /^[a-zA-Z0-9.-]+$/;
    if (!aliasRegex.test(form.transferAlias)) {
      setError("El Alias tiene un formato inválido. Solo puede contener letras, números, puntos y guiones.");
      setSaving(false);
      return;
    }

    for (const d of form.diasAtencion) {
      const h = form.horariosPorDia[d];
      if (h && h.cierre <= h.apertura) {
        setError(`El horario de cierre del ${DIAS.find((x) => x.num === d)?.label} debe ser posterior al de apertura.`);
        setSaving(false);
        return;
      }
    }

    try {
      const horariosFiltrados = Object.fromEntries(
        form.diasAtencion
          .filter((d) => form.horariosPorDia[d])
          .map((d) => [d, form.horariosPorDia[d]])
      );
      const updated = await api.put<ProviderProfile>("/profile", {
        nombreLocal: form.nombreLocal,
        transferAlias: form.transferAlias.trim(),
        diasAtencion: form.diasAtencion,
        horariosPorDia: horariosFiltrados,
      });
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
    return form.diasAtencion.map((d) => DIAS.find((x) => x.num === d)?.short ?? "").join(" · ");
  };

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

              {/* Name of the store */}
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

              {/* Alias */}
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
                  onChange={(e) => {
                    const validValue = e.target.value.replace(/[^a-zA-Z0-9.-]/g, "");
                    setForm({ ...form, transferAlias: validValue });
                  }}
                  style={{ fontSize: 14 }}
                />
                <div className="form-text text-muted mt-1" style={{ fontSize: 11 }}>
                  Máximo 20 caracteres. Solo letras, números, puntos y guiones.
                </div>
              </div>

              {/* Days and times per day */}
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

                {/* Schedule of active days */}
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
                          {invalido && (
                            <span style={{ fontSize: 11, color: "#dc3545", flexShrink: 0 }}>Cierre &gt; apertura</span>
                          )}
                        </div>
                      );
                    })}
                  </div>
                )}
              </div>

              {/* Preview */}
              <div style={{
                background: "#f8f9fa", border: "1px dashed #dee2e6",
                borderRadius: 8, padding: "12px 14px", marginBottom: 16,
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
                  <span>📅</span>
                  <span style={{ color: "#9ba3ac" }}>Días:</span>
                  <span className="fw-medium" style={{ color: "#1a3a4a" }}>{diasLabel()}</span>
                </div>
                {form.diasAtencion.length > 0 && (
                  <div style={{ fontSize: 12, color: "#5c6470", marginTop: 4, paddingLeft: 20 }}>
                    {form.diasAtencion.map((num) => {
                      const dia = DIAS.find((d) => d.num === num)!;
                      const h = form.horariosPorDia[num];
                      return h ? (
                        <div key={num}>{dia.short}: {h.apertura} – {h.cierre} hs</div>
                      ) : null;
                    })}
                  </div>
                )}
              </div>

              {error  && <Alert variant="danger"  className="py-2 small">{error}</Alert>}
              {saved  && <Alert variant="success" className="py-2 small">✓ Perfil guardado correctamente.</Alert>}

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