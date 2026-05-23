import { Alert, Modal } from "react-bootstrap";

import type { Employee, EmployeeAvailabilityConfig, EmployeeAvailabilityImpact } from "@/services/types";

import { dayLabels, formatDate } from "./utils/utils";

interface Props {
  employee: Employee | null;
  configs: EmployeeAvailabilityConfig[];
  loading: boolean;
  saving: boolean;
  checkingImpact: boolean;
  impact: EmployeeAvailabilityImpact | null;
  error: string | null;
  onClose: () => void;
  onUpdate: (dayOfWeek: number, patch: Partial<EmployeeAvailabilityConfig>) => void;
  onSave: () => void;
  apertura?: string | null;
  cierre?: string | null;
}

export function EmployeeAvailabilityModal({
  employee,
  configs,
  loading,
  saving,
  checkingImpact,
  impact,
  error,
  onClose,
  onUpdate,
  onSave,
  apertura,
  cierre,
}: Props) {
  const disabled = saving || checkingImpact;

  return (
    <Modal show={Boolean(employee)} onHide={onClose} centered size="lg">
      <Modal.Header closeButton>
        <Modal.Title style={{ fontSize: 18 }}>Disponibilidad de {employee?.name}</Modal.Title>
      </Modal.Header>
      <Modal.Body>
        {error && (
          <Alert variant="danger" className="py-2" style={{ fontSize: 13 }}>
            {error}
          </Alert>
        )}

        {impact && impact.affectedFutureAppointments > 0 && (
          <Alert variant="warning" className="py-2" style={{ fontSize: 13 }}>
            <div className="fw-medium mb-2">
              Este cambio dejaría {impact.affectedFutureAppointments} turno(s) futuro(s) fuera de disponibilidad. Los
              turnos no se cancelan.
            </div>
            <div className="d-grid gap-2">
              {impact.appointmentsOutsideAvailability.map((appointment) => (
                <div
                  key={appointment.id}
                  className="rounded border bg-white px-2 py-2 d-flex flex-column flex-md-row justify-content-between gap-1"
                >
                  <span>
                    <strong>{appointment.clientName}</strong> · {appointment.serviceName}
                  </span>
                  <span style={{ color: "var(--gray-600)" }}>
                    {formatDate(appointment.date)} · {appointment.startTime.slice(0, 5)}-
                    {appointment.endTime.slice(0, 5)}
                  </span>
                </div>
              ))}
            </div>
          </Alert>
        )}

        {(apertura || cierre) && (
          <div className="alert alert-info d-flex align-items-center gap-2 py-2 mb-3" style={{ fontSize: 13 }}>
            <span>ℹ️</span>
            <span>Horario del local: <strong>{apertura ?? "–"} – {cierre ?? "–"}</strong></span>
          </div>
        )}

        {loading ? (
          <p className="mb-0" style={{ color: "var(--gray-600)", fontSize: 14 }}>
            Cargando disponibilidad...
          </p>
        ) : (
          <div className="d-grid gap-2">
            {configs.map((config) => (
              <div key={config.dayOfWeek} className="border rounded px-3 py-2">
                <div className="row g-2 align-items-center">
                  <div className="col-12 col-md-3">
                    <div className="form-check form-switch d-flex align-items-center gap-2 mb-0">
                      <input
                        className="form-check-input mt-0"
                        type="checkbox"
                        role="switch"
                        checked={config.active}
                        disabled={disabled}
                        onChange={(event) => onUpdate(config.dayOfWeek, { active: event.target.checked })}
                      />
                      <label className="form-check-label fw-medium">
                        {dayLabels[config.dayOfWeek - 1]}
                      </label>
                    </div>
                  </div>
                  <div className="col-6 col-md-3">
                    <label className="form-label mb-1" style={{ fontSize: 11 }}>
                      Inicio
                    </label>
                    <input
                      type="time"
                      className="form-control"
                      value={config.startTime.slice(0, 5)}
                      disabled={!config.active || disabled}
                      style={{
                        borderColor: apertura && config.startTime.slice(0, 5) < apertura ? "#dc3545" : undefined,
                        boxShadow: apertura && config.startTime.slice(0, 5) < apertura ? "0 0 0 2px rgba(220,53,69,.15)" : undefined,
                      }}
                      onChange={(event) => onUpdate(config.dayOfWeek, { startTime: `${event.target.value}:00` })}
                    />
                    <div style={{ fontSize: 11, color: "#dc3545", marginTop: 3, minHeight: 16 }}>
                      {apertura && config.startTime.slice(0, 5) < apertura ? `Mínimo ${apertura}` : ""}
                    </div>
                  </div>
                  <div className="col-6 col-md-3">
                    <label className="form-label mb-1" style={{ fontSize: 11 }}>
                      Fin
                    </label>
                    <input
                      type="time"
                      className="form-control"
                      value={config.endTime.slice(0, 5)}
                      disabled={!config.active || disabled}
                      style={{
                        borderColor: (cierre && config.endTime.slice(0, 5) > cierre) || config.endTime.slice(0, 5) <= config.startTime.slice(0, 5) ? "#dc3545" : undefined,
                        boxShadow: (cierre && config.endTime.slice(0, 5) > cierre) || config.endTime.slice(0, 5) <= config.startTime.slice(0, 5) ? "0 0 0 2px rgba(220,53,69,.15)" : undefined,
                      }}
                      onChange={(event) => onUpdate(config.dayOfWeek, { endTime: `${event.target.value}:00` })}
                    />
                    <div style={{ fontSize: 11, color: "#dc3545", marginTop: 3, minHeight: 16 }}>
                      {cierre && config.endTime.slice(0, 5) > cierre
                        ? `Máximo ${cierre}`
                        : config.endTime.slice(0, 5) <= config.startTime.slice(0, 5)
                        ? "Debe ser posterior al inicio"
                        : ""}
                    </div>
                  </div>
                </div>
                {/* lunch */}
                {config.active && (
                  <div className="row g-2 align-items-center mt-1 pt-2 border-top">
                    <div className="col-12 col-md-3">
                      <div className="form-check form-switch d-flex align-items-center gap-2 mb-0">
                        <input
                          className="form-check-input mt-0"
                          type="checkbox"
                          role="switch"
                          checked={config.hasBreak ?? false}
                          disabled={disabled}
                          onChange={(event) => onUpdate(config.dayOfWeek, { hasBreak: event.target.checked })}
                        />
                        <label className="form-check-label" style={{ fontSize: 13 }}>
                          Almuerzo/Descanso
                        </label>
                      </div>
                    </div>
                    {config.hasBreak && (
                      <>
                        <div className="col-6 col-md-3">
                          <label className="form-label mb-1" style={{ fontSize: 11 }}>
                            Inicio almuerzo
                          </label>
                          <input
                            type="time"
                            className="form-control"
                            value={(config.breakStartTime ?? "13:00:00").slice(0, 5)}
                            disabled={disabled}
                            onChange={(event) => onUpdate(config.dayOfWeek, { breakStartTime: `${event.target.value}:00` })}
                          />
                        </div>
                        <div className="col-6 col-md-3">
                          <label className="form-label mb-1" style={{ fontSize: 11 }}>
                            Fin almuerzo
                          </label>
                          <input
                            type="time"
                            className="form-control"
                            value={(config.breakEndTime ?? "14:00:00").slice(0, 5)}
                            disabled={disabled}
                            onChange={(event) => onUpdate(config.dayOfWeek, { breakEndTime: `${event.target.value}:00` })}
                          />
                        </div>
                      </>
                    )}
                  </div>
                )}
              </div>
            ))}
          </div>
        )}
      </Modal.Body>
      <Modal.Footer>
        <button
          type="button"
          className="btn btn-link"
          style={{ color: "var(--gray-600)" }}
          onClick={onClose}
          disabled={disabled}
        >
          Cerrar
        </button>
        <button type="button" className="btn-teal" onClick={onSave} disabled={loading || disabled}>
          {saving ? "Guardando..." : checkingImpact ? "Consultando..." : impact ? "Guardar de todos modos" : "Guardar"}
        </button>
      </Modal.Footer>
    </Modal>
  );
}
