import { Alert, Modal } from "react-bootstrap";

import Pagination from "@/components/Pagination/Pagination";

import { PAGE_SIZE, type UseServicesPageReturn } from "./hooks/useServicesPage";

export default function ServicesView({
  sortedItems,
  totalItems,
  activeCount,
  showModal,
  setShow,
  editing,
  form,
  setForm,
  error,
  loading,
  deleteTarget,
  setDeleteTarget,
  deleteError,
  setDeleteError,
  page,
  setPage,
  totalPages,
  depositLabel,
  openCreate,
  openEdit,
  submit,
  toggle,
  handleDelete,
  confirmDelete,
}: UseServicesPageReturn) {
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
            {totalItems} {totalItems === 1 ? "servicio" : "servicios"} · {activeCount} activos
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
                            onClick={() => void toggle(service)}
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

      {/* Delete confirmation modal */}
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
          <button type="button" className="btn btn-danger" onClick={() => void confirmDelete()} disabled={loading}>
            {loading ? "Eliminando…" : "Eliminar"}
          </button>
        </Modal.Footer>
      </Modal>

      {/* Create / edit modal */}
      <Modal show={showModal} onHide={() => setShow(false)} centered>
        <Modal.Header closeButton>
          <Modal.Title style={{ fontSize: 18 }}>{editing ? "Editar servicio" : "Nuevo servicio"}</Modal.Title>
        </Modal.Header>
        <form onSubmit={(e) => void submit(e)}>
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
                onChange={(e) => setForm({ ...form, name: e.target.value })}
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
                  onChange={(e) => setForm({ ...form, durationMin: e.target.value })}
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
                  onChange={(e) => setForm({ ...form, price: e.target.value })}
                />
              </div>
            </div>

            <div className="form-check form-switch mb-3">
              <input
                className="form-check-input"
                type="checkbox"
                id="depositRequired"
                checked={form.depositRequired}
                onChange={(e) =>
                  setForm({ ...form, depositRequired: e.target.checked, depositPercentage: "", depositRefundable: false })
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
                    onChange={(e) => setForm({ ...form, depositPercentage: e.target.value })}
                  />
                </div>
                <div className="col-6 d-flex align-items-end pb-2">
                  <div className="form-check form-switch">
                    <input
                      className="form-check-input"
                      type="checkbox"
                      id="depositRefundable"
                      checked={form.depositRefundable}
                      onChange={(e) => setForm({ ...form, depositRefundable: e.target.checked })}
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
                onChange={(e) => setForm({ ...form, cancellationWindowHours: e.target.value })}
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
