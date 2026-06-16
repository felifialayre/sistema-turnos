import Pagination from "@/components/Pagination/Pagination";

import { HISTORY_PAGE_SIZE, PAGE_SIZE, type UseClientsPageReturn } from "./hooks/useClientsPage";

export default function ClientsView({
  filtered,
  totalItems,
  page,
  query,
  totalPages,
  history,
  setHistory,
  loadingHistory,
  historyPage,
  setHistoryPage,
  historyTotalPages,
  pagedCancellations,
  handleSearch,
  handlePageChange,
  openHistory,
}: UseClientsPageReturn) {
  return (
    <div className="container-fluid p-0">
      <div className="d-flex flex-wrap justify-content-between align-items-end mb-4 gap-2">
        <div>
          <h1 style={{ fontSize: 26, fontWeight: 600 }} className="mb-1">Clientes</h1>
          <p className="mb-0" style={{ color: "var(--gray-400)", fontSize: 14 }}>
            Revisá el historial de clientes que reservaron al menos una vez en tu local.
          </p>
          <p className="mb-0" style={{ color: "var(--gray-400)", fontSize: 14 }}>
            {filtered.length} {query ? "encontrados" : "en total"}
          </p>
        </div>
        <input
          className="form-control"
          style={{ maxWidth: 280 }}
          placeholder="Buscar por nombre o email…"
          value={query}
          onChange={(e) => handleSearch(e.target.value)}
        />
      </div>

      <div className="card-soft p-0 overflow-hidden border">
        <div className="table-responsive">
          <table className="table align-middle mb-0">
            <thead>
              <tr style={{ fontSize: 12, color: "var(--gray-400)", textTransform: "uppercase" }}>
                <th className="ps-4">Cliente</th><th>Email</th><th>Teléfono</th>
                <th>Visitas</th><th>Última</th><th className="pe-4"></th>
              </tr>
            </thead>
            <tbody>
              {filtered.map((c) => (
                <tr key={c.id}>
                  <td className="ps-4 fw-medium">{c.name}</td>
                  <td>{c.email}</td>
                  <td>{c.phone}</td>
                  <td><span className="chip">{c.visits}</span></td>
                  <td>{c.lastVisit ?? "—"}</td>
                  <td className="pe-4 text-end">
                    <button className="btn btn-sm btn-outline-secondary" onClick={() => void openHistory(c)}>
                      Ver cancelaciones
                    </button>
                  </td>
                </tr>
              ))}
              {filtered.length === 0 && (
                <tr>
                  <td colSpan={6} className="text-center py-4" style={{ color: "var(--gray-400)" }}>
                    Sin resultados.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>

      <Pagination
        page={page}
        totalPages={totalPages}
        totalElements={totalItems}
        pageSize={PAGE_SIZE}
        onPageChange={handlePageChange}
      />

      {history && (
        <div
          style={{ position: "fixed", inset: 0, background: "rgba(0,0,0,.4)", zIndex: 1000, display: "flex", alignItems: "center", justifyContent: "center" }}
          onClick={() => setHistory(null)}
        >
          <div
            className="card-soft p-4"
            style={{ width: "100%", maxWidth: 580, background: "#fff", borderRadius: 16, maxHeight: "85vh", display: "flex", flexDirection: "column" }}
            onClick={(e) => e.stopPropagation()}
          >
            <div className="d-flex justify-content-between align-items-center mb-3">
              <h5 className="mb-0 fw-bold">Cancelaciones — {history.clientName || history.clientId}</h5>
              <button onClick={() => setHistory(null)} style={{ background: "none", border: "none", fontSize: 20 }}>×</button>
            </div>

            <div className="d-flex gap-2 mb-3">
              <span className="chip">Total: {history.total}</span>
              <span className="chip" style={{ background: "#fde2e2", color: "#9b1c1c" }}>Por cliente: {history.byClient}</span>
              <span className="chip" style={{ background: "#e0e7ff", color: "#1e3a8a" }}>Por prestador: {history.byProvider}</span>
            </div>

            <div style={{ overflowY: "auto", flex: 1 }}>
              {loadingHistory && <div className="text-muted">Cargando…</div>}
              {!loadingHistory && history.cancellations.length === 0 && (
                <div className="text-muted">Este cliente no tiene cancelaciones.</div>
              )}
              <ul className="list-unstyled mb-0">
                {pagedCancellations.map((c) => (
                  <li key={c.appointmentId} className="py-2" style={{ borderBottom: "1px solid var(--gray-100)" }}>
                    <div style={{ fontWeight: 600 }}>
                      {c.date} · {c.startTime?.slice(0, 5)}–{c.endTime?.slice(0, 5)} · {c.serviceName ?? "—"}
                    </div>
                    <div style={{ fontSize: 13, color: "var(--gray-600)" }}>
                      Canceló: <b>{c.cancelledBy === "CLIENT" ? "Cliente" : c.cancelledBy === "PROVIDER" ? "Prestador" : "Sistema"}</b>
                      {c.cancelledAt && <> · {new Date(c.cancelledAt).toLocaleString("es-AR")}</>}
                    </div>
                    {c.cancellationReason && (
                      <div style={{ fontSize: 13, color: "var(--gray-500)" }}>Motivo: {c.cancellationReason}</div>
                    )}
                  </li>
                ))}
              </ul>
            </div>

            {historyTotalPages > 1 && (
              <div style={{ borderTop: "1px solid var(--gray-100)", paddingTop: 12 }}>
                <Pagination
                  page={historyPage}
                  totalPages={historyTotalPages}
                  totalElements={history.cancellations.length}
                  pageSize={HISTORY_PAGE_SIZE}
                  onPageChange={setHistoryPage}
                />
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
