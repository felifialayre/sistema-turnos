import { type FormEvent } from "react";
import { Alert, Modal } from "react-bootstrap";

import type { FormState } from "./utils/utils";

interface Props {
  show: boolean;
  editing: boolean;
  form: FormState;
  error: string | null;
  loading: boolean;
  onChange: (form: FormState) => void;
  onClose: () => void;
  onSubmit: (event: FormEvent) => void;
}

export function EmployeeFormModal({ show, editing, form, error, loading, onChange, onClose, onSubmit }: Props) {
  return (
    <Modal show={show} onHide={onClose} centered>
      <Modal.Header closeButton>
        <Modal.Title style={{ fontSize: 18 }}>{editing ? "Editar persona" : "Nueva persona"}</Modal.Title>
      </Modal.Header>
      <form onSubmit={onSubmit}>
        <Modal.Body>
          {error && (
            <Alert variant="danger" className="py-2" style={{ fontSize: 13 }}>
              {error}
            </Alert>
          )}
          <div className="mb-3">
            <label className="form-label" style={{ fontSize: 12 }}>
              Nombre completo
            </label>
            <input
              className="form-control"
              value={form.name || ""}
              maxLength={100}
              onChange={(event) => onChange({ ...form, name: event.target.value })}
              required
            />
          </div>
          <div className="mb-3">
            <label className="form-label" style={{ fontSize: 12 }}>
              Rol
            </label>
            <input
              className="form-control"
              value={form.role || ""}
              maxLength={100}
              onChange={(event) => onChange({ ...form, role: event.target.value })}
              required
            />
          </div>
          <div>
            <label className="form-label" style={{ fontSize: 12 }}>
              Contacto
            </label>
            <input
              className="form-control"
              value={form.contact || ""}
              maxLength={120}
              placeholder="mail@ejemplo.com o +54 11 1234-5678"
              onChange={(event) => onChange({ ...form, contact: event.target.value })}
              required
            />
          </div>
        </Modal.Body>
        <Modal.Footer>
          <button type="button" className="btn btn-link" style={{ color: "var(--gray-600)" }} onClick={onClose}>
            Cancelar
          </button>
          <button type="submit" className="btn-teal" disabled={loading}>
            {loading ? "Guardando..." : "Guardar"}
          </button>
        </Modal.Footer>
      </form>
    </Modal>
  );
}