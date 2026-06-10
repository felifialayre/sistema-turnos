import { useEffect, useState, useCallback } from "react";
import { Alert } from "react-bootstrap";

import { ScheduleConfig, scheduleApi } from "@/services/scheduleApi";
import { api } from "@/services/apiClient";
import { servicesApi, LS_SERVICES_SYNC } from "@/services/servicesApi";
import { type PageResponse } from "@/services/pagination";
import type { Service } from "@/services/types";
import Pagination from "@/components/Pagination/Pagination";

const DAY_LABELS = ["", "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"];
const PAGE_SIZE = 10;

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
  const [totalServices, setTotalServices] = useState(0);
  const [loadingServices, setLoadingServices] = useState(true);
  const [errorServices, setErrorServices] = useState<string | null>(null);
  const [page, setPage] = useState(0);

  const [selectedServiceId, setSelectedServiceId] = useState<string | null>(null);

  const [configs, setConfigs] = useState<ScheduleConfig[]>([]);
  const [loadingSchedule, setLoadingSchedule] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState(false);
  const [apertura, setApertura] = useState<string | null>(null);
  const [cierre, setCierre] = useState<string | null>(null);
  const [diasHabilitados, setDiasHabilitados] = useState<number[] | null>(null);
  const [horariosPorDia, setHorariosPorDia] = useState<Record<number, { apertura: string; cierre: string }> | null>(null);

  const loadServices = useCallback(() => {
    servicesApi
      .list(page, PAGE_SIZE)
      .then((response: PageResponse<Service>) => {
        setServices(response.content);
        setTotalServices(response.totalElements);
        setLoadingServices(false);
      })
      .catch(() => {
        setErrorServices("Error al cargar los servicios.");
        setLoadingServices(false);
      });
  }, [page]);

  useEffect(() => {
    loadServices();
    api.get<{ horarioApertura: string | null; horarioCierre: string | null; diasAtencion: number[] | null; horariosPorDia: Record<number, { apertura: string; cierre: string }> | null }>("/profile")
      .then((p) => { setApertura(p.horarioApertura); setCierre(p.horarioCierre); setDiasHabilitados(p.diasAtencion); setHorariosPorDia(p.horariosPorDia ?? null); })
      .catch(() => {});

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
    setConfigs([]);
    setError(null);
    setSuccess(false);

    scheduleApi
      .getByService(id)
      .then((response) => {
        const adjusted = response.map((config) => {
          return config;
        });
        setConfigs(adjusted);
      })
      .catch(() => setError("Error al cargar los horarios."))
      .finally(() => setLoadingSchedule(false));
  };

  const handleChange = (dayOfWeek: number, field: string, value: string | number | boolean) => {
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
      const updated = await scheduleApi.updateAll(selectedServiceId, configs);
      setConfigs(updated);
      setSuccess(true);
      setTimeout(() => setSuccess(false), 3000);
    } catch {
      setError("Error al guardar los horarios.");
    } finally {
      setSaving(false);
    }
  };

  if (loadingServices) return <div className="p-4">Cargando datos...</div>;

  const sortedServices = [...services].sort((firstService, secondService) => {
    if (firstService.active !== secondService.active) return firstService.active ? -1 : 1;
    return firstService.name.localeCompare(secondService.name);
  });

  const totalPages = Math.ceil(totalServices / PAGE_SIZE);
  const pagedServices = sortedServices;

  const selectedOnCurrentPage = pagedServices.some((s) => s.id === selectedServiceId);
  const selectedService = selectedServiceId ? services.find((s) => s.id === selectedServiceId) : null;

  return (
    <div className="container-fluid p-0">
      <div className="mb-4">
        <h1 style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }} className="mb-1">
          Jornada Laboral
        </h1>
        <p className="mb-0" style={{ color: "var(--gray-400)", fontSize: 14 }}>
          Configurá los días y horarios de atención para cada servicio. Estos horarios determinan qué slots van a estar disponibles para que tus clientes reserven.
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
          {selectedService && !selectedOnCurrentPage && (
            <div key={`pinned-${selectedService.id}`} className="card-soft overflow-hidden" style={{ padding: 0, outline: "2px solid var(--teal-400)" }}>
              <ServiceRow
                service={selectedService}
                selected
                configs={configs}
                loadingSchedule={loadingSchedule}
                error={error}
                success={success}
                saving={saving}
                apertura={apertura}
                cierre={cierre}
                diasHabilitados={diasHabilitados}
                horariosPorDia={horariosPorDia}
                onSelect={handleSelectService}
                onChange={handleChange}
                onSave={handleSave}
              />
            </div>
          )}

          {pagedServices.map((service) => (
            <div key={service.id} className="card-soft overflow-hidden" style={{ padding: 0 }}>
              <ServiceRow
                service={service}
                selected={selectedServiceId === service.id}
                configs={selectedServiceId === service.id ? configs : []}
                loadingSchedule={selectedServiceId === service.id ? loadingSchedule : false}
                error={selectedServiceId === service.id ? error : null}
                success={selectedServiceId === service.id ? success : false}
                saving={selectedServiceId === service.id ? saving : false}
                apertura={apertura}
                cierre={cierre}
                diasHabilitados={diasHabilitados}
                horariosPorDia={horariosPorDia}
                onSelect={handleSelectService}
                onChange={handleChange}
                onSave={handleSave}
              />
            </div>
          ))}

          <Pagination
            page={page}
            totalPages={totalPages}
            totalElements={totalServices}
            pageSize={PAGE_SIZE}
            onPageChange={(p) => {
              setPage(p);
              window.scrollTo({ top: 0, behavior: "smooth" });
            }}
          />
        </div>
      )}
    </div>
  );
}

interface ServiceRowProps {
  service: Service;
  selected: boolean;
  configs: ScheduleConfig[];
  loadingSchedule: boolean;
  error: string | null;
  success: boolean;
  saving: boolean;
  apertura: string | null;
  cierre: string | null;
  diasHabilitados: number[] | null;
  horariosPorDia: Record<number, { apertura: string; cierre: string }> | null;
  onSelect: (id: string) => void;
  onChange: (dayOfWeek: number, field: string, value: string | number | boolean) => void;
  onSave: () => void;
}

function ServiceRow({
  service, selected, configs, loadingSchedule, error, success, saving,
  apertura, cierre, diasHabilitados, horariosPorDia, onSelect, onChange, onSave,
}: ServiceRowProps) {
  return (
    <>
      <div
        className="p-3 d-flex justify-content-between align-items-center"
        style={{
          cursor: "pointer",
          background: selected ? "var(--teal-50)" : "transparent",
          transition: "background 0.2s",
        }}
        onClick={() => onSelect(service.id)}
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
              transform: selected ? "rotate(180deg)" : "rotate(0deg)",
              transition: "transform 0.2s",
            }}
          >
            ▼
          </span>
        </div>
      </div>

      {selected && (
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
                <button className="btn-teal" onClick={onSave} disabled={saving}>
                  {saving ? "Guardando..." : "Guardar cambios"}
                </button>
              </div>

              {error && <Alert variant="danger">{error}</Alert>}
              {success && <Alert variant="success">¡Jornada guardada con éxito!</Alert>}
              {(apertura || diasHabilitados || horariosPorDia) && (
                <div className="alert alert-info d-flex align-items-center gap-2 py-2 mb-3" style={{ fontSize: 13 }}>
                  <span>ℹ️</span>
                  <span>
                    {horariosPorDia
                      ? <>Horario del local configurado por día. Los días sin configurar están deshabilitados.</>
                      : <>Horario del local: <strong>{apertura ?? "–"} – {cierre ?? "–"}</strong></>
                    }
                    {diasHabilitados && (
                      <> · Días habilitados: <strong>{diasHabilitados.map(d => ["","Lu","Ma","Mi","Ju","Vi","Sa","Do"][d]).join(", ")}</strong></>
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
                        <div className="form-check form-switch d-flex align-items-center gap-2">
                          <input
                            className="form-check-input mt-0"
                            type="checkbox"
                            role="switch"
                            checked={config.active}
                            disabled={diasHabilitados !== null && !diasHabilitados.includes(config.dayOfWeek)}
                            title={diasHabilitados !== null && !diasHabilitados.includes(config.dayOfWeek) ? "Este día no está habilitado en el perfil del local" : undefined}
                            onChange={(event) => onChange(config.dayOfWeek, "active", event.target.checked)}
                          />
                          <label
                            className="form-check-label fw-medium"
                            style={{ opacity: config.active && (diasHabilitados === null || diasHabilitados.includes(config.dayOfWeek)) ? 1 : 0.4 }}
                          >
                            {DAY_LABELS[config.dayOfWeek]}
                            {diasHabilitados !== null && !diasHabilitados.includes(config.dayOfWeek) && (
                              <span style={{ marginLeft: 4, fontSize: 11, color: "var(--gray-400)" }}>🚫</span>
                            )}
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
                        <div className="row g-2 align-items-start">
                          <div className="col-6 col-sm-auto">
                            <label style={{ fontSize: 12, color: "var(--gray-600)" }}>Inicio</label>
                            {(() => {
                              const diaApertura = horariosPorDia?.[config.dayOfWeek]?.apertura ?? apertura;
                              const fueraDeRango = diaApertura && config.startTime.slice(0, 5) < diaApertura;
                              return (
                                <>
                                  <input
                                    type="time"
                                    className="form-control"
                                    value={config.startTime.slice(0, 5)}
                                    style={{
                                      borderColor: fueraDeRango ? "#dc3545" : undefined,
                                      boxShadow: fueraDeRango ? "0 0 0 2px rgba(220,53,69,.15)" : undefined,
                                    }}
                                    onChange={(event) => onChange(config.dayOfWeek, "startTime", event.target.value + ":00")}
                                  />
                                  <div style={{ fontSize: 11, color: "#dc3545", marginTop: 3, minHeight: 16 }}>
                                    {fueraDeRango ? `Mínimo ${diaApertura}` : ""}
                                  </div>
                                </>
                              );
                            })()}
                          </div>
                          <div className="col-6 col-sm-auto">
                            <label style={{ fontSize: 12, color: "var(--gray-600)" }}>Fin</label>
                            {(() => {
                              const diaCierre = horariosPorDia?.[config.dayOfWeek]?.cierre ?? cierre;
                              const superaCierre = diaCierre && config.endTime.slice(0, 5) > diaCierre;
                              const antesDeInicio = config.endTime.slice(0, 5) <= config.startTime.slice(0, 5);
                              return (
                                <>
                                  <input
                                    type="time"
                                    className="form-control"
                                    value={config.endTime.slice(0, 5)}
                                    style={{
                                      borderColor: superaCierre || antesDeInicio ? "#dc3545" : undefined,
                                      boxShadow: superaCierre || antesDeInicio ? "0 0 0 2px rgba(220,53,69,.15)" : undefined,
                                    }}
                                    onChange={(event) => onChange(config.dayOfWeek, "endTime", event.target.value + ":00")}
                                  />
                                  <div style={{ fontSize: 11, color: "#dc3545", marginTop: 3, minHeight: 16 }}>
                                    {superaCierre
                                      ? `Máximo ${diaCierre}`
                                      : antesDeInicio
                                      ? "Debe ser posterior al inicio"
                                      : ""}
                                  </div>
                                </>
                              );
                            })()}
                          </div>
                          <div className="col-6 col-sm-auto">
                            <label style={{ fontSize: 12, color: "var(--gray-600)" }}>Duración turno</label>
                            <select
                              className="form-select"
                              value={config.slotDurationMinutes}
                              onChange={(event) => onChange(config.dayOfWeek, "slotDurationMinutes", Number(event.target.value))}
                            >
                              <option value={30}>30 min</option>
                              <option value={45}>45 min</option>
                              <option value={60}>60 min</option>
                            </select>
                            <div style={{ minHeight: 16 }} />
                          </div>
                          <div className="col-6 col-sm-auto">
                            <label style={{ fontSize: 12, color: "var(--gray-600)" }}>Pausa</label>
                            <select
                              className="form-select"
                              value={config.pauseMinutes}
                              onChange={(event) => onChange(config.dayOfWeek, "pauseMinutes", Number(event.target.value))}
                            >
                              <option value={0}>Sin pausa</option>
                              <option value={5}>5 min</option>
                              <option value={10}>10 min</option>
                              <option value={15}>15 min</option>
                            </select>
                            <div style={{ minHeight: 16 }} />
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
    </>
  );
}
