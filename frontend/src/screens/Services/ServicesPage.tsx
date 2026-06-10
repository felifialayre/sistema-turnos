import { type FormEvent, useEffect, useState } from "react";
import { Alert, Modal } from "react-bootstrap";

import { LS_SERVICES_SYNC, servicesApi, type ServiceInput } from "@/services/servicesApi";
import type { Service } from "@/services/types";
import { type PageResponse } from "@/services/pagination";
import Pagination from "@/components/Pagination/Pagination";

interface FormState {
  name: string;
  durationMin: string;
  price: string;
  depositRequired: boolean;
  depositPercentage: string;
  depositRefundable: boolean;
  cancellationWindowHours: string;
}
const empty: FormState = {
  name: "",
  durationMin: "30",
  price: "",
  depositRequired: false,
  depositPercentage: "",
  depositRefundable: false,
  cancellationWindowHours: "24",
};

const PAGE_SIZE = 10;

export default function ServicesPage() {
  const [items, setItems] = useState<Service[]>([]);
  const [totalItems, setTotalItems] = useState(0);
  const [showModal, setShow] = useState(false);
  const [editing, setEditing] = useState<Service | null>(null);
  const [form, setForm] = useState<FormState>(empty);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const [deleteTarget, setDeleteTarget] = useState<Service | null>(null);
  const [deleteError, setDeleteError] = useState<string | null>(null);
  const [page, setPage] = useState(0);

  const reload = (pageNum: number) => {
    servicesApi.list(pageNum, PAGE_SIZE).then((response: PageResponse<Service>) => {
      setItems(response.content);
      setTotalItems(response.totalElements);
    });
  };

  useEffect(() => {
    reload(page);

    const handleSync = (event: StorageEvent) => {
      if (event.key === LS_SERVICES_SYNC) {
        reload(0);
        setPage(0);
      }
    };

    window.addEventListener("storage", handleSync);
    return () => window.removeEventListener("storage", handleSync);
  }, [page]);

  const openCreate = () => {
    setEditing(null);
    setForm(empty);
    setError(null);
    setShow(true);
  };

  const openEdit = (service: Service) => {
    setEditing(service);
    setForm({
      name: service.name,
      durationMin: String(service.durationMinutes),
      price: String(service.price),
      depositRequired: service.depositRequired,
      depositPercentage: service.depositPercentage ?? "",
      depositRefundable: service.depositRefundable ?? false,
      cancellationWindowHours: service.cancellationWindowHours != null ? String(service.cancellationWindowHours) : "24",
    });
    setError(null);
    setShow(true);
  };

  const submit = async (event: FormEvent) => {
    event.preventDefault();
    setError(null);
    const name = form.name.trim();
    const duration = Number(form.durationMin);
    const price = Number(form.price);

    if (!name) return setError("El nombre no puede estar vacío.");
    if (name.length > 100) return setError("El nombre no puede superar los 100 caracteres.");
    if (!Number.isFinite(duration) || duration <= 0) return setError("La duración debe ser un número positivo.");
    if (!Number.isFinite(price) || price <= 0) return setError("El precio debe ser un número positivo.");

    if (form.depositRequired) {
      const percentage = Number(form.depositPercentage);
      if (!form.depositPercentage || !Number.isFinite(percentage) || percentage < 1 || percentage > 100)
        return setError("El porcentaje de seña debe ser un número entre 1 y 100.");
    }

    const windowHours = Number(form.cancellationWindowHours);
    if (!Number.isFinite(windowHours) || windowHours < 0 || windowHours > 720) {
      return setError("El plazo de cancelación debe ser entre 0 y 720 horas (30 días).");
    }

    const payload: ServiceInput = {
      name,
      durationMinutes: duration,
      price,
      depositRequired: form.depositRequired,
      depositPercentage: form.depositRequired ? Number(form.depositPercentage) : null,
      depositRefundable: form.depositRequired ? form.depositRefundable : null,
      cancellationWindowHours: windowHours,
    };

    setLoading(true);
    try {
      if (editing) await servicesApi.update(editing.id, payload);
      else await servicesApi.create(payload);
      await reload(0);
      setPage(0);
      setShow(false);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Error al guardar el servicio");
    } finally {
      setLoading(false);
    }
  };

  const toggle = async (service: Service) => {
    await servicesApi.toggleActive(service.id);
    reload(page);
  };

  const handleDelete = (service: Service) => {
    setDeleteTarget(service);
    setDeleteError(null);
  };

  const confirmDelete = async () => {
    if (!deleteTarget) return;
    setDeleteError(null);
    setLoading(true);
    try {
      await servicesApi.del(deleteTarget.id);
      setDeleteTarget(null);
      await reload(0);
      setPage(0);
    } catch (err) {
      setDeleteError(err instanceof Error ? err.message : "Error al eliminar el servicio");
    } finally {
      setLoading(false);
    }
  };

  const sortedItems = [...items].sort((firstService, secondService) => {
    if (firstService.active !== secondService.active) return firstService.active ? -1 : 1;
    return firstService.name.localeCompare(secondService.name);
  });

  const totalPages = Math.ceil(totalItems / PAGE_SIZE);

  const depositLabel = (service: Service) => {
    if (!service.depositRequired || !service.depositPercentage) return "—";
    const refund = service.depositRefundable ? "reembolsable" : "no reembolsable";
    return `${service.depositPercentage}% · ${refund}`;
  };

  return (
    <div className="container-fluid p-0">
      <div className="d-flex flex-wrap justify-content-between align-items-end mb-4 gap-2">
        <div>
          <h1 className="mb-1" style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }}>
            Servicios
          </h1>
          <p className="mb-0" style={{ color: "var(--gray-400)", fontSize: 14 }}>
            Administrá los servicios que ofrecés: nombre, duración, precio y si requieren seña. Solo los servicios activos aparecen en tu página pública.
          </p>
          <p className="mb-0 text-secondary" style={{ fontSize: 14 }}>
            {totalItems} {totalItems === 1 ? "servicio" : "servicios"} · {items.filter((service) => service.active).length}{" "}
            activos
          </p>
        </div>
        <button className="btn-teal" onClick={openCreate}>
          + Nuevo servicio
        </button>
      </div>

      {totalItems === 0 ? (
        <div className="card-soft p-4 text-center">
          <p className="mb-3 text-muted">Todavía no creaste ningún servicio.</p>
          <button className="btn-teal" onClick={openCreate}>
            Crear el primero
          </button>
        </div>
      ) : (
        <>
          <div className="card-soft p-0 overflow-hidden border">
            <div className="table-responsive">
              <table className="table align-middle mb-0">
                <thead className="bg-light">
                  <tr className="text-uppercase text-muted" style={{ fontSize: 12 }}>
                    <th className="ps-4 py-3">Servicio</th>
                    <th className="py-3">Duración</th>
                    <th className="py-3">Precio</th>
                    <th className="py-3">Seña</th>
                    <th className="py-3">Estado</th>
                    <th className="text-end pe-4 py-3">Acciones</th>
                  </tr>
                </thead>
                <tbody>
                  {sortedItems.map((service) => (
                    <tr key={service.id}>
                      <td className={`ps-4 fw-medium ${!service.active && "opacity-50"}`}>{service.name}</td>
                      <td className={`${!service.active && "opacity-50"}`}>{service.durationMinutes} min</td>
                      <td className={`${!service.active && "opacity-50"}`}>${service.price.toLocaleString("es-AR")}</td>
                      <td className={`${!service.active && "opacity-50"}`} style={{ fontSize: 13 }}>
                        {depositLabel(service)}
                      </td>
                      <td>
                        <span className={`chip ${!service.active && "chip-muted"}`}>{service.active ? "activo" : "inactivo"}</span>
                      </td>
                      <td className="text-end pe-4">
                        <div className="d-flex justify-content-end gap-3">
                          <button
                            className="btn btn-link p-0 text-decoration-none fw-medium"
                            style={{ color: "var(--teal-600)", fontSize: 14 }}
                            onClick={() => openEdit(service)}
                          >
                            Editar
                          </button>
                          <button
                            className="btn btn-link p-0 text-danger text-decoration-none fw-medium"
                            style={{ fontSize: 14 }}
                            onClick={() => handleDelete(service)}
                          >
                            Eliminar
                          </button>
                          <button
                            className="btn btn-link p-0 text-muted text-decoration-none fw-medium"
                            style={{ fontSize: 14 }}
                            onClick={() => toggle(service)}
                          >
                            {service.active ? "Desactivar" : "Activar"}
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>

          <Pagination
            page={page}
            totalPages={totalPages}
            totalElements={totalItems}
            pageSize={PAGE_SIZE}
            onPageChange={(p) => {
              setPage(p);
              window.scrollTo({ top: 0, behavior: "smooth" });
            }}
          />
        </>
      )}

      <Modal show={!!deleteTarget} onHide={() => { setDeleteTarget(null); setDeleteError(null); }} centered>
        <Modal.Header closeButton>
          <Modal.Title style={{ fontSize: 18 }}>Eliminar servicio</Modal.Title>
        </Modal.Header>
        <Modal.Body>
          {deleteError && (
            <Alert variant="danger" className="py-2" style={{ fontSize: 13 }}>
              {deleteError}
            </Alert>
          )}
          <p style={{ fontSize: 14 }}>
            ¿Estás seguro que querés eliminar el servicio <b>"{deleteTarget?.name}"</b>? Esta acción no se puede deshacer.
          </p>
        </Modal.Body>
        <Modal.Footer>
          <button
            type="button"
            className="btn btn-link"
            style={{ color: "var(--gray-600)" }}
            onClick={() => setDeleteTarget(null)}
            disabled={loading}
          >
            Cancelar
          </button>
          <button
            type="button"
            className="btn btn-danger"
            onClick={confirmDelete}
            disabled={loading}
          >
            {loading ? "Eliminando…" : "Eliminar"}
          </button>
        </Modal.Footer>
      </Modal>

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
              <label className="form-label" style={{ fontSize: 12 }}>Nombre</label>
              <input
                className="form-control"
                value={form.name}
                maxLength={100}
                onChange={(event) => setForm({ ...form, name: event.target.value })}
              />
            </div>
            <div className="row g-3 mb-3">
              <div className="col-6">
                <label className="form-label" style={{ fontSize: 12 }}>Duración (min)</label>
                <input
                  type="number"
                  min={1}
                  className="form-control"
                  value={form.durationMin}
                  onChange={(event) => setForm({ ...form, durationMin: event.target.value })}
                />
              </div>
              <div className="col-6">
                <label className="form-label" style={{ fontSize: 12 }}>Precio ($)</label>
                <input
                  type="number"
                  min={1}
                  step={1}
                  className="form-control"
                  value={form.price}
                  onChange={(event) => setForm({ ...form, price: event.target.value })}
                />
              </div>
            </div>

            <div className="form-check form-switch mb-3">
              <input
                className="form-check-input"
                type="checkbox"
                id="depositRequired"
                checked={form.depositRequired}
                onChange={(event) =>
                  setForm({ ...form, depositRequired: event.target.checked, depositPercentage: "", depositRefundable: false })
                }
              />
              <label className="form-check-label" htmlFor="depositRequired" style={{ fontSize: 14 }}>
                Requiere seña
              </label>
            </div>

            {form.depositRequired && (
              <div className="row g-3 ps-1">
                <div className="col-6">
                  <label className="form-label" style={{ fontSize: 12 }}>Porcentaje de seña (%)</label>
                  <input
                    type="number"
                    min={1}
                    max={100}
                    className="form-control"
                    placeholder="ej: 30"
                    value={form.depositPercentage}
                    onChange={(event) => setForm({ ...form, depositPercentage: event.target.value })}
                  />
                </div>
                <div className="col-6 d-flex align-items-end pb-2">
                  <div className="form-check form-switch">
                    <input
                      className="form-check-input"
                      type="checkbox"
                      id="depositRefundable"
                      checked={form.depositRefundable}
                      onChange={(event) => setForm({ ...form, depositRefundable: event.target.checked })}
                    />
                    <label className="form-check-label" htmlFor="depositRefundable" style={{ fontSize: 14 }}>
                      Reembolsable
                    </label>
                  </div>
                </div>
              </div>
            )}

            <div className="mt-3">
              <label className="form-label" style={{ fontSize: 12 }}>Plazo de cancelación con reembolso (horas)</label>
              <input
                type="number"
                min={0}
                max={720}
                className="form-control"
                placeholder="24"
                value={form.cancellationWindowHours}
                onChange={(event) => setForm({ ...form, cancellationWindowHours: event.target.value })}
              />
              <div className="form-text" style={{ fontSize: 11 }}>
                Cuántas horas antes del turno el cliente puede cancelar y recibir reembolso. Default: 24h.
              </div>
            </div>
          </Modal.Body>
          <Modal.Footer>
            <button
              type="button"
              className="btn btn-link"
              style={{ color: "var(--gray-600)", textDecoration: "none" }}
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
