import { useCallback, useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";

import { formatCountdown, useSlotHoldCountdown } from "@/screens/BookDetails/hooks/useSlotHoldCountdown";
import {
  clearPublicBookingHold,
  readPublicBookingDraft,
  readPublicBookingProvider,
  savePublicBookingDraft,
} from "@/screens/PublicHome/publicBookingStorage";
import { paymentApi } from "@/services/paymentApi";
import { publicBookingApi } from "@/services/publicBookingApi";

export function useMockMercadoPagoPage() {
  const navigate = useNavigate();
  const provider = readPublicBookingProvider();
  const draft = readPublicBookingDraft();
  const service = provider?.services.find((s) => s.id === draft.serviceId) ?? provider?.services[0];

  const [walletBalance, setWalletBalance] = useState(0);
  const [walletEmail, setWalletEmail] = useState<string | null>(null);
  const [isLoadingWallet, setIsLoadingWallet] = useState(true);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [errorModal, setErrorModal] = useState<{ title: string; message: string } | null>(null);
  const [topUpLoading, setTopUpLoading] = useState<number | null>(null);

  const handleExpire = useCallback(() => {
    const { holdToken } = readPublicBookingDraft();
    if (provider?.slug && holdToken) {
      publicBookingApi.releaseHold(provider.slug, holdToken).catch(() => {});
    }
    clearPublicBookingHold();
    navigate("/reservar/horario", { replace: true });
  }, [navigate, provider?.slug]);

  const remaining = useSlotHoldCountdown(draft.holdExpiresAt, handleExpire);

  useEffect(() => {
    if (!provider?.slug || !draft.holdToken) return;
    publicBookingApi.getHold(provider.slug, draft.holdToken).catch(() => handleExpire());
  }, [provider?.slug, draft.holdToken, handleExpire]);

  const providerName = provider?.name ?? "Prestador";
  const totalPrice = service ? Number(service.price) : 0;
  const depositAmount = service?.depositAmount
    ? Number(service.depositAmount)
    : service?.depositPercentage
      ? Math.round((totalPrice * Number(service.depositPercentage)) / 100)
      : Math.round(totalPrice * 0.3);
  const depositPct = service?.depositPercentage
    ? Math.round(Number(service.depositPercentage))
    : service?.depositAmount
      ? Math.round((Number(service.depositAmount) / totalPrice) * 100)
      : 30;
  const payingDeposit = service?.depositRequired === true && draft.payOption !== "full";
  const amountToPay = payingDeposit ? depositAmount : totalPrice;

  const dateLabel = draft.dateLabel ?? draft.date ?? "—";
  const timeStart = draft.time ?? "—";
  const timeEnd = (() => {
    if (!draft.time || !service?.durationMinutes) return null;
    const [h, m] = draft.time.split(":").map(Number);
    const total = h * 60 + m + service.durationMinutes;
    const endH = String(Math.floor(total / 60)).padStart(2, "0");
    const endM = String(total % 60).padStart(2, "0");
    return `${endH}:${endM}`;
  })();
  const timeLabel = timeEnd ? `${timeStart} – ${timeEnd}` : timeStart;
  const employeeLabel = draft.employeeName ? `${draft.employeeName} · ${providerName}` : providerName;

  const loadWallet = useCallback(async () => {
    setIsLoadingWallet(true);
    try {
      const wallet = await paymentApi.getWallet(draft.clientEmail ?? undefined);
      setWalletBalance(wallet.balance);
      setWalletEmail(wallet.email);
    } catch (error) {
      const msg = error instanceof Error ? error.message : "Intentá nuevamente en unos segundos.";
      setErrorModal({ title: "No pudimos cargar tu billetera", message: msg });
    } finally {
      setIsLoadingWallet(false);
    }
  }, [draft.clientEmail]);

  useEffect(() => {
    void loadWallet();
  }, [loadWallet]);

  const saveAndFinishBooking = async () => {
    if (!provider?.slug || !draft.serviceId || !draft.date || !draft.time || !draft.clientName) {
      setErrorModal({ title: "Datos incompletos", message: "Faltan datos obligatorios para confirmar la reserva." });
      return;
    }
    if (!draft.clientEmail && !draft.clientPhone) {
      setErrorModal({ title: "Datos de contacto requeridos", message: "Ingresá tu email o teléfono en el paso anterior para confirmar tu reserva." });
      return;
    }

    setIsSubmitting(true);
    try {
      const payment = await paymentApi.charge({
        amount: amountToPay,
        payerEmail: draft.clientEmail ?? walletEmail ?? undefined,
        cardCode: "WALLET",
      });

      if (payment.status !== "APPROVED") {
        setErrorModal({ title: "Pago rechazado", message: payment.message });
        return;
      }

      const resolvedPaymentStatus: "DEPOSIT_PAID" | "FULL_PAID" = payingDeposit ? "DEPOSIT_PAID" : "FULL_PAID";
      await publicBookingApi.createAppointment(provider.slug, {
        catalogServiceId: draft.serviceId,
        employeeId: draft.employeeId ?? null,
        date: draft.date,
        startTime: draft.time,
        clientName: draft.clientName,
        clientLastName: draft.clientLastName,
        clientEmail: draft.clientEmail,
        clientPhone: draft.clientPhone,
        telegramChatId: draft.telegramChatId,
        holdToken: draft.holdToken,
        paymentStatus: resolvedPaymentStatus,
        amountPaid: amountToPay,
        paymentMethod: "MERCADO_PAGO",
      });

      savePublicBookingDraft({
        paymentReceiptId: payment.externalId,
        paymentReceiptStatus: payment.status,
        paymentReceiptAmount: payment.amount,
        paymentReceiptMethod: "MERCADO_PAGO",
        paymentReceiptMessage: payment.message,
        paymentReceiptCreatedAt: new Date().toISOString(),
      });

      clearPublicBookingHold();
      navigate("/reserva/confirmada");
    } catch {
      setErrorModal({ title: "Error", message: "Hubo un error al procesar el pago. Intentá de nuevo." });
    } finally {
      setIsSubmitting(false);
      await loadWallet();
    }
  };

  const topUpWallet = async (amount: number) => {
    setTopUpLoading(amount);
    try {
      const wallet = await paymentApi.topUp(amount, draft.clientEmail ?? undefined);
      setWalletBalance(wallet.balance);
      setWalletEmail(wallet.email);
    } catch (error) {
      const msg = error instanceof Error ? error.message : "Intentá nuevamente.";
      setErrorModal({ title: "No pudimos recargar saldo", message: msg });
    } finally {
      setTopUpLoading(null);
    }
  };

  return {
    draft,
    providerName,
    service,
    walletBalance,
    walletEmail,
    isLoadingWallet,
    isSubmitting,
    errorModal,
    setErrorModal,
    topUpLoading,
    remaining,
    countdownLabel: formatCountdown(remaining),
    totalPrice,
    depositAmount,
    depositPct,
    payingDeposit,
    amountToPay,
    dateLabel,
    timeLabel,
    employeeLabel,
    canPayWithWallet: walletBalance >= amountToPay,
    saveAndFinishBooking,
    topUpWallet,
  };
}

export type UseMockMercadoPagoPageReturn = ReturnType<typeof useMockMercadoPagoPage>;
