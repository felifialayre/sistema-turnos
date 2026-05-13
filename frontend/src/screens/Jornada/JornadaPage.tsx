import { useEffect, useState, useCallback } from "react";
import { Alert } from "react-bootstrap";

import { ScheduleConfig, scheduleApi } from "@/services/scheduleApi";
import { servicesApi, LS_SERVICES_SYNC } from "@/services/servicesApi";
import type { Service } from "@/services/types";

const DAY_LABELS = ["", "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"];

function generatePreviewSlots(start: string, end: string, duration: number, pause: number, 
  hasBreak: boolean, breakStart: string, breakEnd: string) {

  const slots: string[] = [];
  const [startHour, startMinute] = start.split(":").map(Number);
  const [endHour, endMinute] = end.split(":").map(Number);

  let currentMinutes = startHour * 60 + startMinute;
  const endMinutes = endHour * 60 + endMinute;

  let breakStartMinutes = 0;
  let breakEndMinutes = 0;
  if (hasBreak && breakStart && breakEnd) {
    const [breakStartHour, breakStartMinute] = breakStart.split(":").map(Number);
    const [breakEndHour, breakEndMinute] = breakEnd.split(":").map(Number);
    breakStartMinutes = breakStartHour * 60 + breakStartMinute;
    breakEndMinutes = breakEndHour * 60 + breakEndMinute;
  }

  while (currentMinutes + duration <= endMinutes) {
    const slotEndMinutes = currentMinutes + duration;

    if (hasBreak && currentMinutes < breakEndMinutes && slotEndMinutes > breakStartMinutes) {
      currentMinutes = breakEndMinutes;
      continue; 
    }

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
        if (config.endTime <= config.startTime) return false;
        if (config.hasBreak) {
          if (config.breakEndTime <= config.breakStartTime) return false;
          if (config.breakStartTime < config.startTime || config.breakEndTime > config.endTime) return false;
        }
        return true;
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

                      <div>
                        {configs.map((config) => {
                          const slots = config.active
                            ? generatePreviewSlots(
                                config.startTime,
                                config.endTime,
                                config.slotDurationMinutes,
                                config.pauseMinutes,
                                config.hasBreak,
                                config.breakStartTime,
                                config.breakEndTime
                              )
                            : [];
                          return (
                            <div key={config.dayOfWeek} className="row align-items-center mb-4 pb-4 border-bottom">
                              <div className="col-12 col-md-2 mb-2 mb-md-0">
                                <div className="form-check form-switch d-flex align-items-center gap-2">
                                  <input
                                    className="form-check-input mt-0"
                                    type="checkbox"
                                    role="switch"
                                    checked={config.active}
                                    onChange={(event) => handleChange(config.dayOfWeek, "active", event.target.checked)}
                                  />
                                  <label
                                    className="form-check-label fw-medium"
                                    style={{ opacity: config.active ? 1 : 0.5 }}
                                  >
                                    {DAY_LABELS[config.dayOfWeek]}
                                  </label>
                                </div>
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
                                    <input
                                      type="time"
                                      className="form-control"
                                      value={config.startTime.slice(0, 5)}
                                      onChange={(event) =>
                                        handleChange(config.dayOfWeek, "startTime", event.target.value + ":00")
                                      }
                                    />
                                  </div>
                                  <div className="col-6 col-sm-auto">
                                    <label style={{ fontSize: 12, color: "var(--gray-600)" }}>Fin</label>
                                    <input
                                      type="time"
                                      className="form-control"
                                      value={config.endTime.slice(0, 5)}
                                      onChange={(event) =>
                                        handleChange(config.dayOfWeek, "endTime", event.target.value + ":00")
                                      }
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
                                <div className="row g-2 align-items-end mt-3">
                                  <div className="col-12 col-sm-auto">
                                    <div className="form-check form-switch d-flex align-items-center gap-2 mb-2 mb-sm-0">
                                      <input
                                        className="form-check-input mt-0"
                                        type="checkbox"
                                        role="switch"
                                        checked={config.hasBreak}
                                        onChange={(event) => handleChange(config.dayOfWeek, "hasBreak", event.target.checked)}
                                      />
                                      <label className="form-check-label" style={{ fontSize: 13, color: "var(--navy-900)" }}>
                                        Añadir almuerzo/descanso
                                      </label>
                                    </div>
                                  </div>
                                  
                                  {config.hasBreak && (
                                    <>
                                      <div className="col-6 col-sm-auto ms-sm-3">
                                        <label style={{ fontSize: 12, color: "var(--gray-600)" }}>Inicio descanso</label>
                                        <input
                                          type="time"
                                          className="form-control"
                                          value={config.breakStartTime?.slice(0, 5) || "13:00"}
                                          onChange={(event) =>
                                            handleChange(config.dayOfWeek, "breakStartTime", event.target.value + ":00")
                                          }
                                        />
                                      </div>
                                      <div className="col-6 col-sm-auto">
                                        <label style={{ fontSize: 12, color: "var(--gray-600)" }}>Fin descanso</label>
                                        <input
                                          type="time"
                                          className="form-control"
                                          value={config.breakEndTime?.slice(0, 5) || "14:00"}
                                          onChange={(event) =>
                                            handleChange(config.dayOfWeek, "breakEndTime", event.target.value + ":00")
                                          }
                                        />
                                      </div>
                                    </>
                                  )}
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
