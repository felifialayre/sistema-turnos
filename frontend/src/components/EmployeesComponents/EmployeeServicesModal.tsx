import { Alert, Modal } from "react-bootstrap";

import type { Employee, Service } from "@/services/types";

interface Props {
  employee: Employee | null;
  services: Service[];
  assignedIds: Set<string>;
  loading: boolean;
  saving: boolean;
  checkingImpact: boolean;
  error: string | null;
  onClose: () => void;
  onToggle: (id: string) => void;
  onSave: () => void;
}

export function EmployeeServicesModal({
  employee,
  services,
  assignedIds,
  loading,
  saving,
  checkingImpact,
  error,
  onClose,
  onToggle,
  onSave,
}: Props) {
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

        {loading ? (
          <p className="mb-0" style={{ color: "var(--gray-600)", fontSize: 14 }}>
            Cargando servicios...
          </p>
        ) : services.length === 0 ? (
          <p className="mb-0" style={{ color: "var(--gray-600)", fontSize: 14 }}>
            No hay servicios activos para asignar.
          </p>
        ) : (
          <div className="d-grid gap-2">
            {services.map((service) => (
              <label
                key={service.id}
                className="d-flex align-items-center justify-content-between border rounded px-3 py-2"
                style={{ cursor: "pointer" }}
              >
                <span>
                  <span className="d-block fw-medium">{service.name}</span>
                  <span style={{ color: "var(--gray-500)", fontSize: 12 }}>
                    {service.durationMinutes} min · ${service.price}
                  </span>
                </span>
                <input
                  type="checkbox"
                  checked={assignedIds.has(service.id)}
                  onChange={() => onToggle(service.id)}
                  disabled={saving || checkingImpact}
                />
              </label>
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
          disabled={saving || checkingImpact}
        >
          Cerrar
        </button>
        <button
          type="button"
          className="btn-teal"
          onClick={onSave}
          disabled={loading || saving || checkingImpact}
        >
          {saving ? "Guardando..." : checkingImpact ? "Consultando..." : "Guardar"}
        </button>
      </Modal.Footer>
    </Modal>
  );
}
