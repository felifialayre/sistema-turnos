import ActionErrorModal from "@/components/Notifications/ActionErrorModal";
import RejectTransferModal from "@/components/Notifications/RejectTransferModal";
import Pagination from "@/components/Pagination/Pagination";

import { PAGE_SIZE, type UseNotificationsPageReturn } from "./hooks/useNotificationsPage";

export default function NotificationsView({
  items,
  totalItems,
  page,
  busyId,
  rejectTarget,
  setRejectTarget,
  rejecting,
  actionError,
  setActionError,
  unread,
  totalPages,
  markAll,
  handlePageChange,
  confirmTransfer,
  handleDownloadReceipt,
  handleRejectConfirmed,
}: UseNotificationsPageReturn) {
  return (
    <div className="container-fluid p-0">
      <div className="d-flex flex-wrap justify-content-between align-items-end mb-4 gap-2">
        <div>
          <h1 style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }} className="mb-1">
            Notificaciones
          </h1>
          <p className="mb-0" style={{ color: "var(--gray-400)", fontSize: 14 }}>
            Revisá los avisos de nuevos turnos, cancelaciones y otros eventos importantes de tu local.
          </p>
          <p className="mb-0" style={{ color: "var(--gray-400)", fontSize: 14 }}>
            {unread > 0 ? `${unread} sin leer` : "Estás al día"} · {totalItems} en total
          </p>
        </div>
        {unread > 0 && (
          <button className="btn-outline-teal" onClick={() => void markAll()}>
            Marcar todas como leídas
          </button>
        )}
      </div>

      <div className="card-soft p-0">
        {totalItems === 0 && (
          <div className="p-4 text-center" style={{ color: "var(--gray-400)" }}>
            Sin notificaciones.
          </div>
        )}
        {items.map((n) => {
          const isTransfer = n.type === "transfer_pending" && !!n.appointmentId && n.actionRequired;
          const isBusy = busyId === n.id;
          return (
            <div key={n.id} className="d-flex gap-3 p-3" style={{ borderBottom: "1px solid var(--gray-200)" }}>
              <div
                style={{
                  width: 10,
                  height: 10,
                  borderRadius: "50%",
                  marginTop: 7,
                  flexShrink: 0,
                  background: n.read ? "var(--gray-200)" : "var(--teal-400)",
                }}
              />
              <div className="flex-grow-1">
                <div className="d-flex justify-content-between gap-3">
                  <div className="fw-semibold">{n.title}</div>
                  <small style={{ color: "var(--gray-400)", whiteSpace: "nowrap" }}>
                    {new Date(n.date).toLocaleString("es-AR", {
                      timeZone: "America/Argentina/Buenos_Aires",
                      hour12: false,
                      year: "numeric",
                      month: "2-digit",
                      day: "2-digit",
                      hour: "2-digit",
                      minute: "2-digit",
                      second: "2-digit",
                    })}
                  </small>
                </div>
                <div style={{ fontSize: 14, color: "var(--gray-600)" }}>{n.body}</div>
                <div className="d-flex flex-wrap align-items-center gap-2 mt-2">
                  <span className="chip chip-muted">{n.type}</span>
                  {isTransfer && (
                    <div className="d-flex gap-2 ms-auto flex-wrap">
                      {n.hasTransferReceipt && (
                        <button
                          type="button"
                          onClick={() => void handleDownloadReceipt(n.appointmentId!)}
                          style={{
                            padding: "6px 12px",
                            fontSize: 13,
                            borderRadius: 8,
                            border: "1.5px solid var(--teal-400)",
                            background: "white",
                            color: "var(--teal-700)",
                            fontWeight: 500,
                            display: "inline-flex",
                            alignItems: "center",
                            gap: 4,
                            cursor: "pointer",
                          }}
                        >
                          📎 Ver comprobante
                        </button>
                      )}
                      <button
                        type="button"
                        className="btn-outline-teal"
                        onClick={() => void confirmTransfer(n)}
                        disabled={isBusy}
                        style={{ padding: "6px 12px", fontSize: 13 }}
                      >
                        {isBusy ? "…" : "Confirmar pago"}
                      </button>
                      <button
                        type="button"
                        onClick={() => setRejectTarget(n)}
                        disabled={isBusy}
                        style={{
                          padding: "6px 12px",
                          fontSize: 13,
                          borderRadius: 8,
                          border: "1.5px solid #fecaca",
                          background: "#fff",
                          color: "#dc2626",
                          fontWeight: 500,
                          cursor: isBusy ? "not-allowed" : "pointer",
                        }}
                      >
                        Rechazar
                      </button>
                    </div>
                  )}
                </div>
              </div>
            </div>
          );
        })}
      </div>

      <Pagination
        page={page}
        totalPages={totalPages}
        totalElements={totalItems}
        pageSize={PAGE_SIZE}
        onPageChange={handlePageChange}
      />

      <RejectTransferModal
        open={!!rejectTarget}
        loading={rejecting}
        appointmentLabel={rejectTarget?.title ?? null}
        onClose={() => !rejecting && setRejectTarget(null)}
        onConfirm={handleRejectConfirmed}
      />

      <ActionErrorModal open={actionError !== null} message={actionError} onClose={() => setActionError(null)} />
    </div>
  );
}
