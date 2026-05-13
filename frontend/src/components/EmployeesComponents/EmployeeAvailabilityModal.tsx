import { Alert, Modal } from "react-bootstrap";

import type {
  Employee,
  EmployeeAvailabilityConfig,
  EmployeeAvailabilityImpact,
} from "@/services/types";

import { dayLabels, formatDate } from "../utils";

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
              Este cambio dejaría {impact.affectedFutureAppointments} turno(s) futuro(s) fuera de
              disponibilidad. Los turnos no se cancelan.
            </div>
            <div className="d-grid gap-2">
              {impact.appointmentsOutsideAvailability.map((a) => (
                <div
                  key={a.id}
                  className="rounded border bg-white px-2 py-2 d-flex flex-column flex-md-row justify-content-between gap-1"
                >
                  <span>
                    <strong>{a.clientName}</strong> · {a.serviceName}
                  </span>
                  <span style={{ color: "var(--gray-600)" }}>
                    {formatDate(a.date)} · {a.startTime.slice(0, 5)}-{a.endTime.slice(0, 5)}
                  </span>
                </div>
              ))}
            </div>
          </Alert>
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
                    <label className="d-flex align-items-center gap-2 mb-0 fw-medium">
                      <input
                        type="checkbox"
                        checked={config.active}
                        disabled={disabled}
                        onChange={(e) =>
                          onUpdate(config.dayOfWeek, { active: e.target.checked })
                        }
                      />
                      {dayLabels[config.dayOfWeek - 1]}
                    </label>
                  </div>
                  <div className="col-6 col-md-3">
                    <label className="form-label mb-1" style={{ fontSize: 11 }}>Inicio</label>
                    <input
                      type="time"
                      className="form-control"
                      value={config.startTime.slice(0, 5)}
                      disabled={!config.active || disabled}
                      onChange={(e) =>
                        onUpdate(config.dayOfWeek, { startTime: `${e.target.value}:00` })
                      }
                    />
                  </div>
                  <div className="col-6 col-md-3">
                    <label className="form-label mb-1" style={{ fontSize: 11 }}>Fin</label>
                    <input
                      type="time"
                      className="form-control"
                      value={config.endTime.slice(0, 5)}
                      disabled={!config.active || disabled}
                      onChange={(e) =>
                        onUpdate(config.dayOfWeek, { endTime: `${e.target.value}:00` })
                      }
                    />
                  </div>
                  <div className="col-12 col-md-3">
                    <label className="form-label mb-1" style={{ fontSize: 11 }}>Pausa</label>
                    <input
                      type="number"
                      min={0}
                      className="form-control"
                      value={config.pauseMinutes}
                      disabled={disabled}
                      onChange={(e) =>
                        onUpdate(config.dayOfWeek, { pauseMinutes: Number(e.target.value) })
                      }
                    />
                  </div>
                </div>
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
        <button
          type="button"
          className="btn-teal"
          onClick={onSave}
          disabled={loading || disabled}
        >
          {saving
            ? "Guardando..."
            : checkingImpact
              ? "Consultando..."
              : impact
                ? "Guardar de todos modos"
                : "Guardar"}
        </button>
      </Modal.Footer>
    </Modal>
  );
}
