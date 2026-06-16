import { useCallback, useEffect, useRef, useState } from "react";
import { useNavigate } from "react-router-dom";

import {
  clearPublicBookingHold,
  readPublicBookingDraft,
  readPublicBookingProvider,
  savePublicBookingDraft,
} from "@/screens/PublicHome/publicBookingStorage";
import { publicBookingApi } from "@/services/publicBookingApi";

import { formatCountdown, useSlotHoldCountdown } from "./useSlotHoldCountdown";

export function useBookDetailsPage() {
  const navigate = useNavigate();
  const provider = readPublicBookingProvider();
  const draft = readPublicBookingDraft();

  const [expired, setExpired] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [isConfirmed, setIsConfirmed] = useState(false);

  const service = provider?.services.find((s) => s.id === draft.serviceId) ?? provider?.services[0];
  const isDepositRequired = service?.depositRequired === true;

  const keepHoldRef = useRef(false);

  const releaseCurrentHold = useCallback(() => {
    const { holdToken } = readPublicBookingDraft();
    if (provider?.slug && holdToken) {
      publicBookingApi.releaseHold(provider.slug, holdToken).catch(() => {});
    }
  }, [provider?.slug]);

  const handleExpire = useCallback(() => {
    releaseCurrentHold();
    clearPublicBookingHold();
    setExpired(true);
  }, [releaseCurrentHold]);

  const remaining = useSlotHoldCountdown(draft.holdExpiresAt, handleExpire);
  const countdownLabel = formatCountdown(remaining);

  useEffect(() => {
    return () => {
      if (keepHoldRef.current) return;
      releaseCurrentHold();
      clearPublicBookingHold();
    };
  }, [releaseCurrentHold]);

  useEffect(() => {
    if (isConfirmed) return;
    if (!expired && (!draft.holdToken || !draft.holdExpiresAt)) {
      navigate("/reservar/horario", { replace: true });
    }
  }, [expired, draft.holdToken, draft.holdExpiresAt, navigate, isConfirmed]);

  useEffect(() => {
    if (!provider?.slug || !draft.holdToken) return;
    publicBookingApi.getHold(provider.slug, draft.holdToken).catch(() => handleExpire());
  }, [provider?.slug, draft.holdToken, handleExpire]);

  const handleContinue = async () => {
    const freshDraft = readPublicBookingDraft();
    const shouldPay = isDepositRequired || freshDraft.payOption === "full";

    if (shouldPay) {
      keepHoldRef.current = true;
      navigate("/pago");
      return;
    }

    if (!provider?.slug || !freshDraft.serviceId || !freshDraft.date || !freshDraft.time || !freshDraft.clientName) {
      alert("Faltan datos obligatorios para confirmar la reserva. Por favor, completá tus datos.");
      return;
    }

    setIsSubmitting(true);
    try {
      const svc = provider.services.find((s) => s.id === freshDraft.serviceId) ?? provider.services[0];
      const totalPrice = svc ? Number(svc.price) : 0;

      await publicBookingApi.createAppointment(provider.slug, {
        catalogServiceId: freshDraft.serviceId,
        employeeId: freshDraft.employeeId ?? null,
        date: freshDraft.date,
        startTime: freshDraft.time,
        clientName: freshDraft.clientName,
        clientLastName: freshDraft.clientLastName,
        clientEmail: freshDraft.clientEmail,
        clientPhone: freshDraft.clientPhone,
        telegramChatId: freshDraft.telegramChatId,
        holdToken: freshDraft.holdToken,
        paymentStatus: "PENDING",
        amountPaid: 0,
        paymentMethod: "CASH",
      });

      const txId = `CASH-${Math.random().toString(36).substring(2, 11).toUpperCase()}`;
      savePublicBookingDraft({
        paymentReceiptId: txId,
        paymentReceiptStatus: "APPROVED",
        paymentReceiptMethod: "CASH",
        paymentReceiptMessage: `Reserva sin pago previo. Abonás $${totalPrice.toLocaleString("es-AR")} al llegar al local.`,
        paymentReceiptCreatedAt: new Date().toISOString(),
      });

      keepHoldRef.current = true;
      setIsConfirmed(true);
      clearPublicBookingHold();
      navigate("/reserva/confirmada");
    } catch (error) {
      console.error("Error al crear la reserva", error);
      alert("Hubo un error al confirmar la reserva. Por favor, intentá nuevamente o el horario ya no está disponible.");
    } finally {
      setIsSubmitting(false);
    }
  };

  return {
    provider,
    draft,
    expired,
    isSubmitting,
    isDepositRequired,
    countdownLabel,
    navigate,
    handleContinue,
  };
}

export type UseBookDetailsPageReturn = ReturnType<typeof useBookDetailsPage>;
