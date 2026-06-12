import { useEffect, useState } from "react";

import ActionErrorModal from "@/components/Notifications/ActionErrorModal";
import RejectTransferModal from "@/components/Notifications/RejectTransferModal";
import Pagination from "@/components/Pagination/Pagination";
import { API_URL, LS_ACCESS, LS_CLIENT_ACCESS } from "@/config";
import { ApiError } from "@/services/apiClient";
import { appointmentsApi } from "@/services/appointmentsApi";
import { notificationsApi } from "@/services/dataApi";
import { type PageResponse } from "@/services/pagination";
import type { AppNotification } from "@/services/types";

function extractErrorMessage(error: unknown): string {
  if (error instanceof ApiError) return error.message;
  if (error instanceof Error) return error.message;
  return "Ocurrió un error inesperado. Intentá nuevamente.";
}

const PAGE_SIZE = 10;

export default function NotificationsPage() {
  const [items, setItems] = useState<AppNotification[]>([]);
  const [totalItems, setTotalItems] = useState(0);
  const [page, setPage] = useState(0);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [rejectTarget, setRejectTarget] = useState<AppNotification | null>(null);
  const [rejecting, setRejecting] = useState(false);
  const [actionError, setActionError] = useState<string | null>(null);

  const reload = (pageNum: number) => {
    notificationsApi.list(pageNum, PAGE_SIZE).then((response: PageResponse<AppNotification>) => {
      setItems(response.content);
      setTotalItems(response.totalElements);
    });
  };

  useEffect(() => {
    reload(page);
  }, [page]);

  const unread = items.filter((n) => !n.read).length;

  const markAll = async () => {
    await notificationsApi.markAllRead();
    reload(0);
    setPage(0);
  };

  const totalPages = Math.ceil(totalItems / PAGE_SIZE);

  const handlePageChange = (newPage: number) => {
    setPage(newPage);
    window.scrollTo({ top: 0, behavior: "smooth" });
  };

  const handleDownloadReceipt = async (appointmentId: number) => {
    const token = localStorage.getItem(LS_ACCESS) ?? localStorage.getItem(LS_CLIENT_ACCESS);
    const res = await fetch(`${API_URL}/appointments/${appointmentId}/transfer-receipt`, {
      headers: token ? { Authorization: `Bearer ${token}` } : {},
    });
    if (!res.ok) return;
    const blob = await res.blob();
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = `comprobante_turno_${appointmentId}`;
    a.click();
    URL.revokeObjectURL(url);
  };

  const confirmTransfer = async (n: AppNotification) => {
    if (!n.appointmentId) return;
    try {
      setBusyId(n.id);
      await appointmentsApi.confirmTransfer(n.appointmentId);
      reload(page);
    } catch (error) {
      setActionError(extractErrorMessage(error));
    } finally {
      setBusyId(null);
    }
  };

  const handleRejectConfirmed = async (reason: string) => {
    if (!rejectTarget?.appointmentId) return;
    try {
      setRejecting(true);
      await appointmentsApi.rejectTransfer(rejectTarget.appointmentId, reason);
      setRejectTarget(null);
      reload(page);
    } catch (error) {
      setRejectTarget(null);
      setActionError(extractErrorMessage(error));
    } finally {
      setRejecting(false);
    }
  };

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
          <button className="btn-outline-teal" onClick={markAll}>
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
                    {new Date(n.date).toLocaleString("es-AR")}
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
                          onClick={() => n.appointmentId != null && handleDownloadReceipt(n.appointmentId)}
                          style={{
                            padding: "6px 12px",
                            fontSize: 13,
                            borderRadius: 8,
                            border: "1.5px solid var(--teal-400)",
                            background: "white",
                            color: "var(--teal-700)",
                            fontWeight: 500,
                            cursor: "pointer",
                            display: "inline-flex",
                            alignItems: "center",
                            gap: 4,
                          }}
                        >
                          📎 Ver comprobante
                        </button>
                      )}
                      <button
                        type="button"
                        className="btn-outline-teal"
                        onClick={() => confirmTransfer(n)}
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
