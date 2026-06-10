import { useCallback, useEffect, useState } from "react";

import type { NotificationToast } from "@/components/Layout/useNotificationsWatcher";
import {
  type BlockDayPreview,
  type BlockedDayDetail,
  type BlockedTimeRange,
  appointmentsApi,
} from "@/services/appointmentsApi";

interface Args {
  blockedDetailsByDate: Record<string, BlockedDayDetail[]>;
  blockedRangesByDate: Record<string, BlockedTimeRange[]>;
  onChanged: () => void | Promise<void>;
}

export function useBlockDay({ blockedDetailsByDate, blockedRangesByDate, onChanged }: Args) {
  const [blockingDay, setBlockingDay] = useState<string | null>(null);
  const [blockPreview, setBlockPreview] = useState<BlockDayPreview | null>(null);
  const [blockReason, setBlockReason] = useState("bloqueado por el prestador");
  const [blockLoading, setBlockLoading] = useState(false);
  const [blockError, setBlockError] = useState<string | null>(null);
  const [blockToast, setBlockToast] = useState<NotificationToast | null>(null);
  const [blockMode, setBlockMode] = useState<"day" | "range">("day");

  const dismissBlockToast = useCallback(() => setBlockToast(null), []);
  const [blockTab, setBlockTab] = useState<"create" | "existing">("create");
  const [rangeStart, setRangeStart] = useState<string>("09:00");
  const [rangeEnd, setRangeEnd] = useState<string>("10:00");
  const [selectedEmployeeId, setSelectedEmployeeId] = useState<string>("all");

  const getEmployeeId = () => (selectedEmployeeId === "all" ? null : Number(selectedEmployeeId));

  const open = async (day: string) => {
    setBlockingDay(day);
    setBlockPreview(null);
    setBlockError(null);
    setBlockReason("bloqueado por el prestador");
    setBlockLoading(true);

    try {
      const preview = await appointmentsApi.previewBlock(day, getEmployeeId());

      setBlockPreview(preview);
    } catch {
      setBlockError("Error al consultar los turnos afectados.");
    } finally {
      setBlockLoading(false);
    }
  };

  const close = () => {
    setBlockingDay(null);
    setBlockPreview(null);
    setBlockError(null);
    setBlockMode("day");
    setBlockTab("create");
    setRangeStart("09:00");
    setRangeEnd("10:00");
  };

  const refetchPreview = useCallback(async () => {
    if (!blockingDay) return;

    try {
      const preview = await appointmentsApi.previewBlock(blockingDay, getEmployeeId());

      setBlockPreview(preview);
    } catch {
      setBlockPreview((cur) => cur);
    }
  }, [blockingDay, selectedEmployeeId]);

  const confirmBlockTimeRange = async () => {
    if (!blockingDay) return;
    setBlockError(null);

    if (rangeEnd <= rangeStart) {
      setBlockError("La hora de fin debe ser posterior a la hora de inicio.");
      return;
    }

    const employeeId = getEmployeeId();
    setBlockLoading(true);
    try {
      await appointmentsApi.createBlock({
        date: blockingDay,
        startTime: rangeStart,
        endTime: rangeEnd,
        reason: blockReason || undefined,
        employeeId,
      });
      onChanged();
    } catch (err) {
      setBlockError(err instanceof Error ? err.message : "Error al crear el bloqueo.");
    } finally {
      setBlockLoading(false);
    }
  };

  const findDayBlockId = (employeeId: number | null): number | null => {
    if (!blockingDay) return null;
    const details = blockedDetailsByDate[blockingDay] ?? [];
    const match = details.find((d) => d.employeeId === employeeId);
    return match ? match.id : null;
  };

  const deleteBlockedTimeRange = async (id: number) => {
    setBlockError(null);
    try {
      await appointmentsApi.deleteBlock(id);
      onChanged();
      await refetchPreview();
    } catch (err) {
      setBlockError(err instanceof Error ? err.message : "Error al eliminar el bloqueo.");
    }
  };

  const deleteDayBlock = async (id: number) => {
    setBlockError(null);
    try {
      await appointmentsApi.deleteBlock(id);
      onChanged();
      await refetchPreview();
    } catch (err) {
      setBlockError(err instanceof Error ? err.message : "Error al eliminar el bloqueo de día.");
    }
  };

  const confirmBlockDay = async (cancelExisting = false) => {
    if (!blockingDay || blockLoading) return;

    setBlockLoading(true);
    setBlockError(null);

    const employeeId = getEmployeeId();

    try {
      const result = await appointmentsApi.createBlock(
        {
          date: blockingDay,
          reason: blockReason,
          employeeId,
        },
        cancelExisting,
      );

      if (cancelExisting && result && result.cancelled > 0) {
        const notifiedText = `${result.notified} ${result.notified === 1 ? "cliente fue notificado" : "clientes fueron notificados"}`;
        const failedText = `${result.failed} no ${result.failed === 1 ? "tenía" : "tenían"} medios de contacto vinculados`;
        setBlockToast({
          id: `block-${Date.now()}`,
          title: "Jornada cancelada",
          body: result.failed > 0 ? `${notifiedText}, ${failedText}.` : `${notifiedText}.`,
        });
      }

      await onChanged();

      const freshPreview = await appointmentsApi.previewBlock(blockingDay, employeeId);

      setBlockPreview(freshPreview);

      setBlockReason("");

      close();
    } catch (err) {
      try {
        const fresh = await appointmentsApi.previewBlock(blockingDay, employeeId);

        setBlockPreview(fresh);

        setBlockError(err instanceof Error ? err.message : "Hubo un error al bloquear el día.");
      } catch {
        setBlockError("Hubo un error al bloquear el día.");
      }
    } finally {
      setBlockLoading(false);
    }
  };

  const unblockDay = async () => {
    if (!blockingDay) return;
    setBlockError(null);
    try {
      const id = findDayBlockId(getEmployeeId());
      if (id === null) {
        setBlockError("No se encontró el bloqueo de día a eliminar.");
        return;
      }
      await appointmentsApi.deleteBlock(id);
      onChanged();
      await refetchPreview();
    } catch (err) {
      setBlockError(err instanceof Error ? err.message : "Error al desbloquear el día.");
    }
  };

  // Keep the active tab valid when there are no existing blocks left.
  useEffect(() => {
    if (!blockingDay || blockTab !== "existing") return;
    const day = blockedDetailsByDate[blockingDay] ?? [];
    const ranges = blockedRangesByDate[blockingDay] ?? [];
    if (day.length === 0 && ranges.length === 0) setBlockTab("create");
  }, [blockingDay, blockTab, blockedDetailsByDate, blockedRangesByDate]);

  // Refresh the preview when the selected employee changes.
  useEffect(() => {
    setBlockError(null);

    if (!blockingDay) return;

    const loadPreview = async () => {
      setBlockLoading(true);

      try {
        const data = await appointmentsApi.previewBlock(blockingDay, getEmployeeId());

        setBlockPreview(data);
      } catch {
        setBlockError("Error al obtener la información actualizada.");
      } finally {
        setBlockLoading(false);
      }
    };

    loadPreview();
  }, [blockingDay, selectedEmployeeId]);

  return {
    blockingDay,
    blockPreview,
    blockReason,
    setBlockReason,
    blockLoading,
    blockError,
    blockMode,
    setBlockMode,
    blockTab,
    setBlockTab,
    rangeStart,
    setRangeStart,
    rangeEnd,
    setRangeEnd,
    selectedEmployeeId,
    setSelectedEmployeeId,
    blockToast,
    dismissBlockToast,
    open,
    close,
    confirmBlockTimeRange,
    deleteBlockedTimeRange,
    deleteDayBlock,
    confirmBlockDay,
    unblockDay,
  };
}
