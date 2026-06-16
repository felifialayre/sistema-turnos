import { Alert, Modal } from "react-bootstrap";

import Pagination from "@/components/Pagination/Pagination";
import type { Employee, EmployeeServiceRemovalImpact, Service } from "@/services/types";

import type { UseEmployeeServicesModalReturn } from "./hooks/useEmployeeServicesModal";

interface Props extends UseEmployeeServicesModalReturn {
  employee: Employee | null;
  services: Service[];
  assignedIds: Set<string>;
  loading: boolean;
  saving: boolean;
  checkingImpact: boolean;
  error: string | null;
  removalImpact: { serviceId: string; impact: EmployeeServiceRemovalImpact } | null;
  onClose: () => void;
  onToggle: (id: string) => void;
  onConfirmRemoval: () => void;
  onCancelRemoval: () => void;
  onSave: () => void;
}

export function EmployeeServicesModalView({
  employee, loading, saving, checkingImpact, error, removalImpact,
  assignedIds, onClose, onToggle, onSave,
  page, setPage, totalPages, visibleServices,
}: Props) {
  const disabled = saving || checkingImpact;

  return (
    <Modal show={Boolean(employee)} onHide={onClose} centered>
      <Modal.Header closeButton>
        <Modal.Title style={{ fontSize: 18 }}>Servicios de {employee?.name}</Modal.Title>
      </Modal.Header>
      <Modal.Body>
        {error && (
          <Alert variant="danger" className="py-2" style={{ fontSize: 13 }}>
            {error}
          </Alert>
        )}
        {removalImpact && (
          <Alert variant="danger" className="py-2" style={{ fontSize: 13 }}>
            <div className="fw-medium mb-2">
              No se puede quitar este servicio sin afectar {removalImpact.impact.affectedFutureAppointments} turno(s) futuro(s). Primero debes eliminar los turnos afectados.
            </div>
          </Alert>
        )}
        {loading ? (
          <p className="mb-0" style={{ color: "var(--gray-600)", fontSize: 14 }}>Cargando servicios...</p>
        ) : visibleServices.length === 0 && totalPages === 0 ? (
          <p className="mb-0" style={{ color: "var(--gray-600)", fontSize: 14 }}>No hay servicios activos para asignar.</p>
        ) : (
          <>
            <div className="d-grid gap-2">
              {visibleServices.map((service) => (
                <div
                  key={service.id}
                  className="d-flex align-items-center justify-content-between border rounded px-3 py-2"
                  style={{ cursor: disabled ? "default" : "pointer" }}
                  onClick={() => !disabled && onToggle(service.id)}
                >
                  <span>
                    <span className="d-block fw-medium">{service.name}</span>
                    <span style={{ color: "var(--gray-500)", fontSize: 12 }}>
                      {service.durationMinutes} min · ${service.price}
                    </span>
                  </span>
                  <div className="form-check form-switch mb-0">
                    <input
                      className="form-check-input"
                      type="checkbox"
                      role="switch"
                      checked={assignedIds.has(service.id)}
                      onChange={() => onToggle(service.id)}
                      disabled={disabled}
                      onClick={(e) => e.stopPropagation()}
                    />
                  </div>
                </div>
              ))}
            </div>
            <Pagination
              page={page}
              totalPages={totalPages}
              totalElements={visibleServices.length}
              pageSize={8}
              onPageChange={setPage}
              className="mt-3"
            />
          </>
        )}
      </Modal.Body>
      <Modal.Footer>
        <button type="button" className="btn btn-link" style={{ color: "var(--gray-600)" }} onClick={onClose} disabled={disabled}>
          Cerrar
        </button>
        <button type="button" className="btn-teal" onClick={onSave} disabled={loading || disabled}>
          {saving ? "Guardando..." : checkingImpact ? "Consultando..." : "Guardar"}
        </button>
      </Modal.Footer>
    </Modal>
  );
}
