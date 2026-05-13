import { Modal } from "react-bootstrap";

import type { Employee } from "@/services/types";

interface Props {
  employee: Employee | null;
  loading: boolean;
  onConfirm: () => void;
  onClose: () => void;
}

export function EmployeeDeleteModal({ employee, loading, onConfirm, onClose }: Props) {
  return (
    <Modal show={Boolean(employee)} onHide={onClose} centered>
      <Modal.Header closeButton>
        <Modal.Title style={{ fontSize: 18 }}>Eliminar persona</Modal.Title>
      </Modal.Header>
      <Modal.Body>
        <p className="mb-0" style={{ fontSize: 14, color: "var(--gray-600)" }}>
          ¿Estás seguro que querés eliminar a{" "}
          <span className="fw-semibold" style={{ color: "var(--gray-900)" }}>
            {employee?.name}
          </span>
          ? Esta acción no se puede deshacer.
        </p>
      </Modal.Body>
      <Modal.Footer>
        <button
          type="button"
          className="btn btn-link"
          style={{ color: "var(--gray-600)" }}
          onClick={onClose}
          disabled={loading}
        >
          Cancelar
        </button>
        <button
          type="button"
          className="btn btn-danger"
          style={{ fontSize: 14 }}
          onClick={onConfirm}
          disabled={loading}
        >
          {loading ? "Eliminando..." : "Sí, eliminar"}
        </button>
      </Modal.Footer>
    </Modal>
  );
}