import { useEffect, useState } from "react";

import { ApiError } from "@/services/apiClient";
import { appointmentsApi } from "@/services/appointmentsApi";
import { notificationsApi } from "@/services/notificationsApi";
import { type PageResponse } from "@/services/pagination";
import type { AppNotification } from "@/services/types";

export const PAGE_SIZE = 10;

function extractErrorMessage(error: unknown): string {
  if (error instanceof ApiError) return error.message;
  if (error instanceof Error) return error.message;
  return "Ocurrió un error inesperado. Intentá nuevamente.";
}

export function useNotificationsPage() {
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
  const totalPages = Math.ceil(totalItems / PAGE_SIZE);

  const markAll = async () => {
    await notificationsApi.markAllRead();
    reload(0);
    setPage(0);
  };

  const handlePageChange = (newPage: number) => {
    setPage(newPage);
    window.scrollTo({ top: 0, behavior: "smooth" });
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

  const handleDownloadReceipt = async (appointmentId: number) => {
    try {
      const blob = await appointmentsApi.downloadTransferReceipt(appointmentId);
      const url = window.URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = `comprobante_turno_${appointmentId}`;
      document.body.appendChild(a);
      a.click();
      a.remove();
      window.URL.revokeObjectURL(url);
    } catch {
      setActionError("No se pudo descargar el archivo.");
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

  return {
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
  };
}

export type UseNotificationsPageReturn = ReturnType<typeof useNotificationsPage>;
