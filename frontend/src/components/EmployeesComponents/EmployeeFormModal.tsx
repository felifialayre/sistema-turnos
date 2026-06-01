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

  const handleTextChange = (field: "name" | "lastName" | "role", value: string) => {
    if (/^[a-zA-ZáéíóúÁÉÍÓÚñÑ\s\'-]*$/.test(value)) {
      onChange({ ...form, [field]: value });
    }
  };

  const handlePhoneChange = (value: string) => {
    if (/^[0-9+\-() ]*$/.test(value)) {
      onChange({ ...form, phone: value });
    }
  };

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
          <div className="row g-3 mb-3">
            <div className="col-6">
              <label className="form-label" style={{ fontSize: 12 }}>Nombre *</label>
              <input
                className="form-control"
                value={form.name}
                maxLength={100}
                onChange={(event) => handleTextChange("name", event.target.value)}
              />
            </div>
            <div className="col-6">
              <label className="form-label" style={{ fontSize: 12 }}>Apellido</label>
              <input
                className="form-control"
                value={form.lastName}
                maxLength={100}
                onChange={(event) => handleTextChange("lastName", event.target.value)}
              />
            </div>
          </div>
          <div className="mb-3">
            <label className="form-label" style={{ fontSize: 12 }}>Rol *</label>
            <input
              className="form-control"
              value={form.role || ""}
              maxLength={100}
              onChange={(event) => handleTextChange("role", event.target.value)}
              required
            />
          </div>
          <div className="mb-3">
            <label className="form-label" style={{ fontSize: 12 }}>Teléfono</label>
            <input
              className="form-control"
              type="tel"
              value={form.phone}
              maxLength={20} 
              placeholder="+54 11 xxxx xxxx"
              onChange={(event) => handlePhoneChange(event.target.value)}
            />
          </div>
          <div>
            <label className="form-label" style={{ fontSize: 12 }}>Email</label>
            <input
              className="form-control"
              type="email"
              value={form.email}
              maxLength={120}
              placeholder="mail@ejemplo.com"
              onChange={(event) => onChange({ ...form, email: event.target.value })}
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