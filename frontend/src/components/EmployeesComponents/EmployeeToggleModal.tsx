import { Alert, Modal } from "react-bootstrap";
import type { Employee, EmployeeAvailabilityImpact } from "@/services/types";
import { formatDate } from "./utils/utils";

interface Props {
  employee: Employee | null;
  impact: EmployeeAvailabilityImpact | null;
  checking: boolean;
  loading: boolean;
  onConfirm: () => void;
  onClose: () => void;
}

export function EmployeeToggleModal({ employee, impact, checking, loading, onConfirm, onClose }: Props) {
  if (!employee) return null;

  const title = employee.providerProfile ? "Dejar de atender" : "Desactivar persona";

  return (
    <Modal show={Boolean(employee)} onHide={onClose} centered size="lg">
      <Modal.Header closeButton>
        <Modal.Title style={{ fontSize: 18 }}>{title}</Modal.Title>
      </Modal.Header>
      <Modal.Body>
        {checking ? (
          <p className="mb-0 text-muted">Consultando turnos afectados...</p>
        ) : (
          <>
            {impact && impact.affectedFutureAppointments > 0 ? (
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
                        <strong>{appointment.clientName}</strong> • {appointment.serviceName}
                      </span>
                      <span style={{ color: "var(--gray-600)" }}>
                        {formatDate(appointment.date)} • {appointment.startTime.slice(0, 5)}-
                        {appointment.endTime.slice(0, 5)}
                      </span>
                    </div>
                  ))}
                </div>
              </Alert>
            ) : (
              <p style={{ fontSize: 14 }}>
                ¿Estás seguro que querés {employee.providerProfile ? "dejar de atender turnos" : "desactivar a esta persona"}? No tiene turnos futuros asignados.
              </p>
            )}
          </>
        )}
      </Modal.Body>
      <Modal.Footer>
        <button
          type="button"
          className="btn btn-link text-decoration-none"
          style={{ color: "var(--gray-600)" }}
          onClick={onClose}
          disabled={loading || checking}
        >
          Cancelar
        </button>
        <button
          type="button"
          className="btn btn-danger"
          onClick={onConfirm}
          disabled={loading || checking}
        >
          {loading ? "Actualizando..." : "Confirmar"}
        </button>
      </Modal.Footer>
    </Modal>
  );
}