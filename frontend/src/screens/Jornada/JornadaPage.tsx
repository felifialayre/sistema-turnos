import { useEffect, useState } from "react";
import { Alert } from "react-bootstrap";
import { useParams, Link } from "react-router-dom";
import { ScheduleConfig, scheduleApi } from "@/services/scheduleApi";

const DAYS_ES = ["", "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"];

// Función para calcular los slots en tiempo real (Criterio de aceptación)
function generatePreviewSlots(start: string, end: string, duration: number, pause: number) {
  const slots: string[] = [];
  const [sh, sm] = start.split(":").map(Number);
  const [eh, em] = end.split(":").map(Number);

  let currentMinutes = sh * 60 + sm;
  const endMinutes = eh * 60 + em;

  while (currentMinutes + duration <= endMinutes) {
    const hh = Math.floor(currentMinutes / 60).toString().padStart(2, "0");
    const mm = (currentMinutes % 60).toString().padStart(2, "0");
    slots.push(`${hh}:${mm}`);
    currentMinutes += duration + pause;
  }
  return slots;
}

export default function JornadaPage() {
  const { serviceId } = useParams(); // Sacamos el ID de la URL
  const [configs, setConfigs] = useState<ScheduleConfig[]>([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState(false);

  useEffect(() => {
    if (!serviceId) return;

    scheduleApi.getByService(serviceId)
        .then((res) => {
          setConfigs(res);
          setLoading(false);
        })
        .catch(() => {
          setError("Error al cargar la jornada.");
          setLoading(false);
        });
  }, [serviceId]);

  const handleChange = (dayOfWeek: number, field: keyof ScheduleConfig, value: any) => {
    setConfigs((prev) =>
        prev.map((c) => (c.dayOfWeek === dayOfWeek ? { ...c, [field]: value } : c))
    );
  };

  const handleSave = async () => {
    if (!serviceId) return;
    setSaving(true);
    setError(null);
    setSuccess(false);
    try {
      // Validar que hora de fin sea mayor que inicio
      const valid = configs.every(c => {
        if(!c.active) return true;
        return c.endTime > c.startTime;
      });
      if (!valid) throw new Error("La hora de fin debe ser posterior a la de inicio en los días activos.");

      const updated = await scheduleApi.updateAll(serviceId, configs);
      setConfigs(updated);
      setSuccess(true);
      setTimeout(() => setSuccess(false), 3000);
    } catch (err: any) {
      setError(err.message || "Error al guardar");
    } finally {
      setSaving(false);
    }
  };

  if (loading) return <div className="p-4">Cargando jornada...</div>;

  return (
      <div className="container-fluid p-0">
        <div className="mb-3">
          <Link to="/servicios" style={{ color: "var(--gray-400)", textDecoration: "none", fontSize: 14 }}>
            ← Volver a Servicios
          </Link>
        </div>
        <div className="d-flex justify-content-between align-items-end mb-4">
          <div>
            <h1 style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }} className="mb-1">Jornada Laboral</h1>
            <p className="mb-0" style={{ color: "var(--gray-400)", fontSize: 14 }}>
              Configura tus días, horarios de atención y pausas.
            </p>
          </div>
          <button className="btn-teal" onClick={handleSave} disabled={saving}>
            {saving ? "Guardando..." : "Guardar cambios"}
          </button>
        </div>

        {error && <Alert variant="danger">{error}</Alert>}
        {success && <Alert variant="success">¡Jornada guardada con éxito!</Alert>}

        <div className="card-soft p-4">
          {configs.map((config) => {
            const slots = config.active ? generatePreviewSlots(config.startTime, config.endTime, config.slotDurationMinutes, config.pauseMinutes) : [];

            return (
                <div key={config.dayOfWeek} className="row align-items-center mb-4 pb-4 border-bottom">
                  {/* Día y Checkbox */}
                  <div className="col-12 col-md-2 mb-2 mb-md-0">
                    <div className="form-check form-switch d-flex align-items-center gap-2">
                      <input
                          className="form-check-input mt-0" type="checkbox" role="switch"
                          checked={config.active}
                          onChange={(e) => handleChange(config.dayOfWeek, "active", e.target.checked)}
                      />
                      <label className="form-check-label fw-medium" style={{ opacity: config.active ? 1 : 0.5 }}>
                        {DAYS_ES[config.dayOfWeek]}
                      </label>
                    </div>
                  </div>

                  {/* Controles de Hora y Duración */}
                  <div className="col-12 col-md-10" style={{ opacity: config.active ? 1 : 0.4, pointerEvents: config.active ? 'auto' : 'none' }}>
                    <div className="row g-2 align-items-end">
                      <div className="col-6 col-sm-auto">
                        <label style={{ fontSize: 12, color: "var(--gray-600)" }}>Inicio</label>
                        <input type="time" className="form-control" value={config.startTime.slice(0,5)}
                               onChange={(e) => handleChange(config.dayOfWeek, "startTime", e.target.value + ":00")} />
                      </div>
                      <div className="col-6 col-sm-auto">
                        <label style={{ fontSize: 12, color: "var(--gray-600)" }}>Fin</label>
                        <input type="time" className="form-control" value={config.endTime.slice(0,5)}
                               onChange={(e) => handleChange(config.dayOfWeek, "endTime", e.target.value + ":00")} />
                      </div>
                      <div className="col-6 col-sm-auto">
                        <label style={{ fontSize: 12, color: "var(--gray-600)" }}>Duración turno</label>
                        <select className="form-select" value={config.slotDurationMinutes}
                                onChange={(e) => handleChange(config.dayOfWeek, "slotDurationMinutes", Number(e.target.value))}>
                          <option value={30}>30 min</option>
                          <option value={45}>45 min</option>
                          <option value={60}>60 min</option>
                        </select>
                      </div>
                      <div className="col-6 col-sm-auto">
                        <label style={{ fontSize: 12, color: "var(--gray-600)" }}>Pausa entre turnos</label>
                        <select className="form-select" value={config.pauseMinutes}
                                onChange={(e) => handleChange(config.dayOfWeek, "pauseMinutes", Number(e.target.value))}>
                          <option value={0}>Sin pausa</option>
                          <option value={5}>5 min</option>
                          <option value={10}>10 min</option>
                          <option value={15}>15 min</option>
                        </select>
                      </div>
                    </div>

                    {/* Vista previa generada automáticamente (Criterio: El sistema calcula los slots automáticamente) */}
                    {config.active && (
                        <div className="mt-3">
                          <div style={{ fontSize: 12, color: "var(--gray-600)", marginBottom: 8 }}>
                            Preview de turnos generados ({slots.length}):
                          </div>
                          <div className="d-flex flex-wrap gap-2">
                            {slots.length > 0 ? slots.map((s) => (
                                <span key={s} className="chip">{s}</span>
                            )) : (
                                <span className="chip chip-error">Rango inválido</span>
                            )}
                          </div>
                        </div>
                    )}
                  </div>
                </div>
            );
          })}
        </div>
      </div>
  );
}