import { type FormEvent, useEffect, useState } from "react";
import { Alert, Modal } from "react-bootstrap";

import { LS_SERVICES_SYNC, servicesApi } from "@/services/servicesApi";
import type { Service } from "@/services/types";

interface FormState {
  name: string;
  durationMin: string;
  price: string;
}
const empty: FormState = { name: "", durationMin: "30", price: "" };

export default function ServicesPage() {
  const [items, setItems] = useState<Service[]>([]);
  const [showModal, setShow] = useState(false);
  const [editing, setEditing] = useState<Service | null>(null);
  const [form, setForm] = useState<FormState>(empty);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const reload = () => servicesApi.list().then(setItems);

  useEffect(() => {
    reload();

    const handleSync = (e: StorageEvent) => {
      if (e.key === LS_SERVICES_SYNC) {
        reload();
      }
    };

    window.addEventListener("storage", handleSync);
    return () => window.removeEventListener("storage", handleSync);
  }, []);

  const openCreate = () => {
    setEditing(null);
    setForm(empty);
    setError(null);
    setShow(true);
  };
  const openEdit = (s: Service) => {
    setEditing(s);
    setForm({ name: s.name, durationMin: String(s.durationMinutes), price: String(s.price) });
    setError(null);
    setShow(true);
  };

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    const name = form.name.trim();
    const dur = Number(form.durationMin);
    const price = Number(form.price);

    if (!name) return setError("El nombre no puede estar vacío.");
    if (name.length > 100) return setError("El nombre no puede superar los 100 caracteres.");
    if (!Number.isFinite(dur) || dur <= 0) return setError("La duración debe ser un número positivo.");
    if (!Number.isFinite(price) || price <= 0) return setError("El precio debe ser un número positivo.");

    setLoading(true);
    try {
      if (editing) await servicesApi.update(editing.id, { name, durationMinutes: dur, price });
      else await servicesApi.create({ name, durationMinutes: dur, price });
      await reload();
      setShow(false);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Error al guardar el servicio");
    } finally {
      setLoading(false);
    }
  };

  const toggle = async (s: Service) => {
    await servicesApi.toggleActive(s.id);
    reload();
  };

  const handleDelete = async (s: Service) => {
    if (!window.confirm(`¿Estás seguro que querés eliminar el servicio "${s.name}"?`)) return;
    setLoading(true);
    try {
      await servicesApi.del(s.id);
      await reload();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Error al eliminar el servicio");
    } finally {
      setLoading(false);
    }
  };
  
  const sortedItems = [...items].sort((a, b) => {
    if (a.active !== b.active) return a.active ? -1 : 1;
    return a.name.localeCompare(b.name);
  });

  return (
    <div className="container-fluid p-0">
      <div className="d-flex flex-wrap justify-content-between align-items-end mb-4 gap-2">
        <div>
          <h1 style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }} className="mb-1">
            Servicios
          </h1>
          <p className="mb-0" style={{ color: "var(--gray-400)", fontSize: 14 }}>
            {items.length} {items.length === 1 ? "servicio" : "servicios"} · {items.filter((s) => s.active).length}{" "}
            activos
          </p>
        </div>
        <button className="btn-teal" onClick={openCreate}>
          + Nuevo servicio
        </button>
      </div>

      {items.length === 0 ? (
        <div className="card-soft p-4 text-center">
          <p className="mb-3" style={{ color: "var(--gray-600)" }}>
            Todavía no creaste ningún servicio.
          </p>
          <button className="btn-teal" onClick={openCreate}>
            Crear el primero
          </button>
        </div>
      ) : (
        <div className="card-soft p-0">
          <div className="table-responsive">
            <table className="table align-middle mb-0">
              <thead>
                <tr style={{ fontSize: 12, color: "var(--gray-400)", textTransform: "uppercase" }}>
                  <th className="ps-4">Servicio</th>
                  <th>Duración</th>
                  <th>Precio</th>
                  <th>Estado</th>
                  <th className="text-end pe-4">Acciones</th>
                </tr>
              </thead>
              <tbody>
                {sortedItems.map((s) => (
                  <tr key={s.id}>
                    <td className="ps-4 fw-medium" style={{ opacity: s.active ? 1 : 0.5 }}>
                      {s.name}
                    </td>
                    <td style={{ opacity: s.active ? 1 : 0.5 }}>{s.durationMinutes} min</td>
                    <td style={{ opacity: s.active ? 1 : 0.5 }}>${s.price.toLocaleString("es-AR")}</td>

                    <td>
                      <span className={`chip ${s.active ? "" : "chip-muted"}`}>{s.active ? "activo" : "inactivo"}</span>
                    </td>

                    <td className="text-end pe-4">
                      <button
                        className="btn btn-link p-0 me-3"
                        style={{ color: "var(--error)", fontWeight: 500, textDecoration: "none" }}
                        onClick={() => handleDelete(s)}
                      >
                        Eliminar
                      </button>

                      <button
                        className="btn btn-link p-0 me-3"
                        style={{ color: "var(--teal-600)", fontWeight: 500, textDecoration: "none" }}
                        onClick={() => openEdit(s)}
                      >
                        Editar
                      </button>
                      
                      <button
                        className="btn btn-link p-0"
                        style={{ color: "var(--gray-600)", fontWeight: 500, textDecoration: "none" }}
                        onClick={() => toggle(s)}
                      >
                        {s.active ? "Desactivar" : "Activar"}
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      <Modal show={showModal} onHide={() => setShow(false)} centered>
        <Modal.Header closeButton>
          <Modal.Title style={{ fontSize: 18 }}>{editing ? "Editar servicio" : "Nuevo servicio"}</Modal.Title>
        </Modal.Header>
        <form onSubmit={submit}>
          <Modal.Body>
            {error && (
              <Alert variant="danger" className="py-2" style={{ fontSize: 13 }}>
                {error}
              </Alert>
            )}
            <div className="mb-3">
              <label className="form-label" style={{ fontSize: 12 }}>
                Nombre
              </label>
              <input
                className="form-control"
                value={form.name}
                maxLength={100}
                onChange={(e) => setForm({ ...form, name: e.target.value })}
              />
            </div>
            <div className="row g-3">
              <div className="col-6">
                <label className="form-label" style={{ fontSize: 12 }}>
                  Duración (min)
                </label>
                <input
                  type="number"
                  min={1}
                  className="form-control"
                  value={form.durationMin}
                  onChange={(e) => setForm({ ...form, durationMin: e.target.value })}
                />
              </div>
              <div className="col-6">
                <label className="form-label" style={{ fontSize: 12 }}>
                  Precio ($)
                </label>
                <input
                  type="number"
                  min={1}
                  step={1}
                  className="form-control"
                  value={form.price}
                  onChange={(e) => setForm({ ...form, price: e.target.value })}
                />
              </div>
            </div>
          </Modal.Body>
          <Modal.Footer>
            <button
              type="button"
              className="btn btn-link"
              style={{ color: "var(--gray-600)" }}
              onClick={() => setShow(false)}
            >
              Cancelar
            </button>
            <button type="submit" className="btn-teal" disabled={loading}>
              {loading ? "Guardando…" : "Guardar"}
            </button>
          </Modal.Footer>
        </form>
      </Modal>
    </div>
  );
}
