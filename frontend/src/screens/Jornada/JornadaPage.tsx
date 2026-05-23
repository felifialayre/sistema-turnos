import { useEffect, useState, useCallback } from "react";
import { Alert } from "react-bootstrap";
import Flatpickr from "react-flatpickr";
import { Spanish } from "flatpickr/dist/l10n/es.js";
import "flatpickr/dist/flatpickr.min.css";

import { ScheduleConfig, scheduleApi } from "@/services/scheduleApi";
import { servicesApi, LS_SERVICES_SYNC } from "@/services/servicesApi";
import type { Service } from "@/services/types";
import { api } from "@/services/apiClient";

interface ProviderProfile {
  horarioApertura: string | null;
  horarioCierre: string | null;
  diasAtencion: number[] | null;
}

const DAY_LABELS = ["", "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"];

function generatePreviewSlots(start: string, end: string, duration: number, pause: number) {
  const slots: string[] = [];
  const [startHour, startMinute] = start.split(":").map(Number);
  const [endHour, endMinute] = end.split(":").map(Number);

  let currentMinutes = startHour * 60 + startMinute;
  const endMinutes = endHour * 60 + endMinute;

  while (currentMinutes + duration <= endMinutes) {
    const hour = Math.floor(currentMinutes / 60).toString().padStart(2, "0");
    const minute = (currentMinutes % 60).toString().padStart(2, "0");
    slots.push(`${hour}:${minute}`);
    currentMinutes += duration + pause;
  }
  return slots;
}

export default function WorkdayPage() {
  const [services, setServices] = useState<Service[]>([]);
  const [loadingServices, setLoadingServices] = useState(true);
  const [errorServices, setErrorServices] = useState<string | null>(null);

  const [profile, setProfile] = useState<ProviderProfile | null>(null);

  const diasHabilitados = profile?.diasAtencion ?? null;
  const apertura = profile?.horarioApertura ?? null;
  const cierre = profile?.horarioCierre ?? null;

  const [selectedServiceId, setSelectedServiceId] = useState<string | null>(null);

  const [configs, setConfigs] = useState<ScheduleConfig[]>([]);
  const [loadingSchedule, setLoadingSchedule] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState(false);

  const loadServices = useCallback(() => {
    servicesApi
      .list()
      .then((response) => {
        setServices(response);
        setLoadingServices(false);
      })
      .catch(() => {
        setErrorServices("Error al cargar los servicios.");
        setLoadingServices(false);
      });
  }, []);

  useEffect(() => {
    loadServices();
    api.get<ProviderProfile>("/profile").then(setProfile).catch(() => {});

    const handleSync = (event: StorageEvent) => {
      if (event.key === LS_SERVICES_SYNC) {
        loadServices();
      }
    };

    window.addEventListener("storage", handleSync);
    return () => window.removeEventListener("storage", handleSync);
  }, [loadServices]);

  const handleSelectService = (id: string) => {
    if (selectedServiceId === id) {
      setSelectedServiceId(null);
      return;
    }

    setSelectedServiceId(id);
    setLoadingSchedule(true);
    setError(null);
    setSuccess(false);

    scheduleApi
      .getByService(id)
      .then((response) => {
        setConfigs(response);
        setLoadingSchedule(false);
      })
      .catch(() => {
        setError("Error al cargar la jornada de este servicio.");
        setLoadingSchedule(false);
      });
  };

  const handleChange = (
    dayOfWeek: number,
    field: keyof ScheduleConfig,
    value: ScheduleConfig[keyof ScheduleConfig],
  ) => {
    setConfigs((previousConfigs) =>
      previousConfigs.map((config) => (config.dayOfWeek === dayOfWeek ? { ...config, [field]: value } : config)),
    );
  };

  const handleSave = async () => {
    if (!selectedServiceId) return;
    setSaving(true);
    setError(null);
    setSuccess(false);

    try {
      const valid = configs.every((config) => {
        if (!config.active) return true;
        return config.endTime > config.startTime;
      });
      if (!valid) throw new Error("La hora de fin debe ser posterior a la de inicio en los días activos.");

      const updated = await scheduleApi.updateAll(selectedServiceId, configs);
      setConfigs(updated);
      setSuccess(true);
      
      localStorage.setItem(LS_SERVICES_SYNC, Date.now().toString()); 
      
      setTimeout(() => setSuccess(false), 3000);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : "Error al guardar");
    } finally {
      setSaving(false);
    }
  };

  if (loadingServices) return <div className="p-4">Cargando datos...</div>;
  
  const sortedServices = [...services].sort((firstService, secondService) => {
    if (firstService.active !== secondService.active) return firstService.active ? -1 : 1;
    return firstService.name.localeCompare(secondService.name);
  });

  return (
    <div className="container-fluid p-0">
      <div className="mb-4">
        <h1 style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }} className="mb-1">
          Jornada Laboral
        </h1>
        <p className="mb-0" style={{ color: "var(--gray-400)", fontSize: 14 }}>
          Seleccioná un servicio para configurar sus días y horarios de atención.
        </p>
      </div>

      {errorServices && <Alert variant="danger">{errorServices}</Alert>}

      {services.length === 0 && !errorServices ? (
        <div className="card-soft p-5 text-center">
          <span style={{ fontSize: 40, display: "block", marginBottom: 12 }}>🛎️</span>
          <h5 className="fw-bold mb-2" style={{ color: "var(--navy-900)" }}>
            Aún no tenés servicios creados
          </h5>
          <p style={{ color: "var(--gray-600)", maxWidth: 400, margin: "0 auto" }}>
            Para configurar tu jornada laboral y horarios de atención, primero necesitás ir a la pestaña{" "}
            <b>Servicios</b> y crear al menos uno.
          </p>
        </div>
      ) : (
        <div className="d-flex flex-column gap-3">
          {sortedServices.map((service) => (
            <div key={service.id} className="card-soft overflow-hidden" style={{ padding: 0 }}>
              <div
                className="p-3 d-flex justify-content-between align-items-center"
                style={{
                  cursor: "pointer",
                  background: selectedServiceId === service.id ? "var(--teal-50)" : "transparent",
                  transition: "background 0.2s",
                }}
                onClick={() => handleSelectService(service.id)}
              >
                <div style={{ opacity: service.active ? 1 : 0.6 }}>
                  <div className="fw-bold" style={{ color: "var(--navy-900)", fontSize: 16 }}>
                    {service.name}
                  </div>
                  <div style={{ fontSize: 13, color: "var(--gray-600)" }}>
                    {service.durationMinutes} min · ${service.price.toLocaleString("es-AR")}
                  </div>
                </div>
                <div className="d-flex align-items-center gap-3">
                  <span className={`chip ${service.active ? "" : "chip-muted"}`}>{service.active ? "Activo" : "Inactivo"}</span>
                  <span
                    style={{
                      color: "var(--gray-400)",
                      transform: selectedServiceId === service.id ? "rotate(180deg)" : "rotate(0deg)",
                      transition: "transform 0.2s",
                    }}
                  >
                    ▼
                  </span>
                </div>
              </div>

              {selectedServiceId === service.id && (
                <div className="p-4 border-top" style={{ background: "#fff" }}>
                  {loadingSchedule ? (
                    <div className="text-center p-3" style={{ color: "var(--gray-400)" }}>
                      Cargando horarios...
                    </div>
                  ) : (
                    <>
                      <div className="d-flex justify-content-between align-items-center mb-4">
                        <h5 className="mb-0 fw-bold" style={{ color: "var(--navy-900)" }}>
                          Horarios para {service.name}
                        </h5>
                        <button className="btn-teal" onClick={handleSave} disabled={saving}>
                          {saving ? "Guardando..." : "Guardar cambios"}
                        </button>
                      </div>

                      {error && <Alert variant="danger">{error}</Alert>}
                      {success && <Alert variant="success">¡Jornada guardada con éxito!</Alert>}
                      {(apertura || diasHabilitados) && (
                        <div className="alert alert-info d-flex align-items-center gap-2 py-2 small mb-3" style={{ fontSize: 13 }}>
                          <span>ℹ️</span>
                          <span>
                            Horario del local: <strong>{apertura ?? "–"} – {cierre ?? "–"}</strong>
                            {diasHabilitados && (
                              <> · Días habilitados: <strong>{diasHabilitados.map(d => ["", "Lu", "Ma", "Mi", "Ju", "Vi", "Sa", "Do"][d]).join(", ")}</strong></>
                            )}
                          </span>
                        </div>
                      )}

                      <div>
                        {configs.map((config) => {
                          const slots = config.active
                            ? generatePreviewSlots(
                                config.startTime,
                                config.endTime,
                                config.slotDurationMinutes,
                                config.pauseMinutes,
                              )
                            : [];
                          return (
                            <div key={config.dayOfWeek} className="row align-items-center mb-4 pb-4 border-bottom">
                              <div className="col-12 col-md-2 mb-2 mb-md-0">
                                {(() => {
                                  const diaHabilitado = !diasHabilitados || diasHabilitados.includes(config.dayOfWeek);
                                  return (
                                    <div className="form-check form-switch d-flex align-items-center gap-2">
                                      <input
                                        className="form-check-input mt-0"
                                        type="checkbox"
                                        role="switch"
                                        checked={config.active}
                                        disabled={!diaHabilitado}
                                        title={!diaHabilitado ? "Este día no está habilitado en tu perfil del local" : undefined}
                                        onChange={(event) => handleChange(config.dayOfWeek, "active", event.target.checked)}
                                      />
                                      <label
                                        className="form-check-label fw-medium"
                                        style={{ opacity: config.active && diaHabilitado ? 1 : 0.4 }}
                                      >
                                        {DAY_LABELS[config.dayOfWeek]}
                                        {!diaHabilitado && (
                                          <span title="No habilitado en perfil del local" style={{ marginLeft: 4, fontSize: 11, color: "var(--gray-400)" }}>🚫</span>
                                        )}
                                      </label>
                                    </div>
                                  );
                                })()}
                              </div>

                              <div
                                className="col-12 col-md-10"
                                style={{
                                  opacity: config.active ? 1 : 0.4,
                                  pointerEvents: config.active ? "auto" : "none",
                                }}
                              >
                                <div className="row g-2 align-items-end">
                                  <div className="col-6 col-sm-auto">
                                    <label style={{ fontSize: 12, color: "var(--gray-600)" }}>Inicio</label>
                                    <Flatpickr
                                      className="form-control"
                                      value={config.startTime.slice(0, 5)}
                                      options={{
                                        enableTime: true,
                                        noCalendar: true,
                                        dateFormat: "H:i",
                                        time_24hr: true,
                                        minuteIncrement: 5,
                                        minTime: apertura ?? "00:00",
                                        maxTime: cierre ?? "23:59",
                                        locale: Spanish,
                                      }}
                                      onChange={([date]) => {
                                        if (!date) return;
                                        const h = date.getHours().toString().padStart(2, "0");
                                        const m = date.getMinutes().toString().padStart(2, "0");
                                        handleChange(config.dayOfWeek, "startTime", `${h}:${m}:00`);
                                      }}
                                    />
                                  </div>
                                  <div className="col-6 col-sm-auto">
                                    <label style={{ fontSize: 12, color: "var(--gray-600)" }}>Fin</label>
                                    <Flatpickr
                                      className="form-control"
                                      value={config.endTime.slice(0, 5)}
                                      options={{
                                        enableTime: true,
                                        noCalendar: true,
                                        dateFormat: "H:i",
                                        time_24hr: true,
                                        minuteIncrement: 5,
                                        minTime: config.startTime.slice(0, 5),
                                        maxTime: cierre ?? "23:59",
                                        locale: Spanish,
                                      }}
                                      onChange={([date]) => {
                                        if (!date) return;
                                        const h = date.getHours().toString().padStart(2, "0");
                                        const m = date.getMinutes().toString().padStart(2, "0");
                                        handleChange(config.dayOfWeek, "endTime", `${h}:${m}:00`);
                                      }}
                                    />
                                  </div>
                                  <div className="col-6 col-sm-auto">
                                    <label style={{ fontSize: 12, color: "var(--gray-600)" }}>Duración turno</label>
                                    <select
                                      className="form-select"
                                      value={config.slotDurationMinutes}
                                      onChange={(event) =>
                                        handleChange(config.dayOfWeek, "slotDurationMinutes", Number(event.target.value))
                                      }
                                    >
                                      <option value={30}>30 min</option>
                                      <option value={45}>45 min</option>
                                      <option value={60}>60 min</option>
                                    </select>
                                  </div>
                                  <div className="col-6 col-sm-auto">
                                    <label style={{ fontSize: 12, color: "var(--gray-600)" }}>Pausa</label>
                                    <select
                                      className="form-select"
                                      value={config.pauseMinutes}
                                      onChange={(event) =>
                                        handleChange(config.dayOfWeek, "pauseMinutes", Number(event.target.value))
                                      }
                                    >
                                      <option value={0}>Sin pausa</option>
                                      <option value={5}>5 min</option>
                                      <option value={10}>10 min</option>
                                      <option value={15}>15 min</option>
                                    </select>
                                  </div>
                                </div>
                                {config.active && (
                                  <div className="mt-3">
                                    <div style={{ fontSize: 12, color: "var(--gray-600)", marginBottom: 8 }}>
                                      Preview de turnos ({slots.length}):
                                    </div>
                                    <div className="d-flex flex-wrap gap-2">
                                      {slots.length > 0 ? (
                                        slots.map((slot) => (
                                          <span key={slot} className="chip">
                                            {slot}
                                          </span>
                                        ))
                                      ) : (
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
                    </>
                  )}
                </div>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
