import { useCallback, useEffect, useRef, useState } from "react";
import { useNavigate } from "react-router-dom";

import { useSlotHoldCountdown } from "@/screens/BookDetails/hooks/useSlotHoldCountdown";
import {
  clearPublicBookingHold,
  readPublicBookingDraft,
  readPublicBookingProvider,
  savePublicBookingDraft,
} from "@/screens/PublicHome/publicBookingStorage";
import { appointmentsApi } from "@/services/appointmentsApi";
import { type MockCardCode, paymentApi } from "@/services/paymentApi";
import { publicBookingApi } from "@/services/publicBookingApi";
import { type SavedCard, deleteCard, getSavedCards, saveCard } from "@/services/savedCardsStorage";

import {
  paymentStrategies,
  validateCardNumber,
  validateCardName,
  validateExpiry,
  validateCvv,
} from "../strategies";
import type { StrategyActions, StrategyContext } from "../strategies";

export type PaymentMethod = "mp" | "transfer" | "card";
export type CardMode = "mock" | "saved" | "new";

export function usePaymentPage() {
  const navigate = useNavigate();
  const provider = readPublicBookingProvider();
  const draft = readPublicBookingDraft();
  const service = provider?.services.find((s) => s.id === draft.serviceId) ?? provider?.services[0];

  const [savedCards, setSavedCards] = useState<SavedCard[]>(() => getSavedCards());
  const hasSaved = savedCards.length > 0;

  const [method, setMethod] = useState<PaymentMethod>("card");
  const [cardMode, setCardMode] = useState<CardMode>(hasSaved ? "saved" : "mock");
  const [selectedSavedCard, setSelectedSavedCard] = useState<SavedCard | null>(savedCards[0] ?? null);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [errorModal, setErrorModal] = useState<{ title: string; message: string } | null>(null);
  const [showSaveModal, setShowSaveModal] = useState(false);

  const [transferReceipt, setTransferReceipt] = useState<File | null>(null);
  const receiptInputRef = useRef<HTMLInputElement>(null);

  const [pendingNewCard, setPendingNewCard] = useState<{
    number: string;
    name: string;
    expiry: string;
    cvv: string;
  } | null>(null);

  const [cardCode, setCardCode] = useState<"APRO" | "FUND" | "OTHE">("APRO");
  const [savedCvv, setSavedCvv] = useState("");
  const [savedCvvTouched, setSavedCvvTouched] = useState(false);

  const [cardNumber, setCardNumber] = useState("");
  const [cardName, setCardName] = useState("");
  const [expiry, setExpiry] = useState("");
  const [cvv, setCvv] = useState("");
  const [touched, setTouched] = useState({ cardNumber: false, cardName: false, expiry: false, cvv: false });

  const handleExpire = useCallback(() => {
    const { holdToken } = readPublicBookingDraft();
    if (provider?.slug && holdToken) publicBookingApi.releaseHold(provider.slug, holdToken).catch(console.error);
    clearPublicBookingHold();
    navigate("/reservar/horario", { replace: true });
  }, [navigate, provider?.slug]);

  const remaining = useSlotHoldCountdown(draft.holdExpiresAt, handleExpire);

  useEffect(() => {
    if (!provider?.slug || !draft.holdToken) return;
    publicBookingApi.getHold(provider.slug, draft.holdToken).catch(() => handleExpire());
  }, [provider?.slug, draft.holdToken, handleExpire]);

  const handleDeleteCard = (id: string) => {
    deleteCard(id);
    const remaining = getSavedCards();
    setSavedCards(remaining);
    if (selectedSavedCard?.id === id) {
      const next = remaining[0] ?? null;
      setSelectedSavedCard(next);
      setSavedCvv("");
      setSavedCvvTouched(false);
      if (!next) setCardMode("mock");
    }
  };

  const handleExpiryChange = (raw: string) => {
    const digits = raw.replace(/\D/g, "").slice(0, 4);
    setExpiry(digits.length <= 2 ? digits : `${digits.slice(0, 2)}/${digits.slice(2)}`);
  };

  // Derived values
  const providerName = provider?.name ?? "Prestador";
  const transferAlias = provider?.transferAlias ?? null;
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

  const displayNumber = cardNumber ? cardNumber.replace(/(.{4})/g, "$1 ").trim() : "•••• •••• •••• ••••";
  const displayName = cardName || "TU NOMBRE";
  const displayExpiry = expiry || "MM/AA";

  const errors = {
    cardNumber: validateCardNumber(cardNumber),
    cardName: validateCardName(cardName),
    expiry: validateExpiry(expiry),
    cvv: validateCvv(cvv),
  };
  const hasNewCardErrors = Object.values(errors).some(Boolean);
  const savedCvvError = savedCvvTouched ? validateCvv(savedCvv) : null;

  const dateLabel = draft.dateLabel ?? draft.date ?? "—";
  const timeStart = draft.time ?? "—";
  const timeEnd = (() => {
    if (!draft.time || !service?.durationMinutes) return null;
    const [h, m] = draft.time.split(":").map(Number);
    const total = h * 60 + m + service.durationMinutes;
    return `${String(Math.floor(total / 60)).padStart(2, "0")}:${String(total % 60).padStart(2, "0")}`;
  })();
  const timeLabel = timeEnd ? `${timeStart} – ${timeEnd}` : timeStart;
  const employeeLabel = draft.employeeName ? `${draft.employeeName} · ${providerName}` : providerName;

  const activeStrategyKey = method === "card" ? cardMode : method;
  const payBtnLabel = paymentStrategies[activeStrategyKey].getButtonLabel(amountToPay, isSubmitting);

  const saveAndNavigate = (receiptParams: {
    id: string;
    status: "APPROVED" | "REJECTED_INSUFFICIENT_FUNDS" | "REJECTED_OTHER" | "REJECTED_CARD";
    message: string;
    method: "CARD" | "TRANSFER" | "MERCADO_PAGO";
    last4?: string;
  }) => {
    savePublicBookingDraft({
      paymentReceiptId: receiptParams.id,
      paymentReceiptStatus: receiptParams.status,
      paymentReceiptMessage: receiptParams.message,
      paymentReceiptMethod: receiptParams.method,
      paymentCardLast4: receiptParams.last4 || "",
      paymentReceiptCreatedAt: new Date().toISOString(),
    });
    clearPublicBookingHold();
    navigate("/reserva/confirmada");
  };

  const confirmAppointment = async (cardCodeOverride?: MockCardCode) => {
    if (!provider?.slug || !draft.serviceId || !draft.date || !draft.time || !draft.clientName) {
      setErrorModal({ title: "Datos incompletos", message: "Faltan datos obligatorios para confirmar la reserva." });
      return null;
    }

    if (!draft.clientEmail && !draft.clientPhone) {
      setErrorModal({ title: "Datos de contacto requeridos", message: "Ingresá tu email o teléfono en el paso anterior para confirmar tu reserva." });
      return null;
    }

    const payment = await paymentApi.charge({
      amount: amountToPay,
      cardCode: cardCodeOverride,
      payerEmail: draft.clientEmail,
    });

    if (payment.status !== "APPROVED") {
      setErrorModal({ title: "Pago rechazado", message: payment.message });
      return null;
    }

    const resolvedPaymentStatus: "DEPOSIT_PAID" | "FULL_PAID" = payingDeposit ? "DEPOSIT_PAID" : "FULL_PAID";
    const resolvedPaymentMethod = method === "transfer" ? "TRANSFER" : "CARD";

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
      paymentMethod: resolvedPaymentMethod,
    });

    return payment;
  };

  const handlePay = async () => {
    const strategyKey = method === "card" ? cardMode : method;
    const strategy = paymentStrategies[strategyKey];

    const ctx: StrategyContext = {
      provider,
      draft,
      amountToPay,
      payingDeposit,
      transferReceipt,
      cardCode,
      selectedSavedCard,
      savedCvv,
      newCardData: { number: cardNumber, name: cardName, expiry, cvv },
      hasNewCardErrors,
    };

    const actions: StrategyActions = {
      setSubmitting: setIsSubmitting,
      showError: (title, message) => setErrorModal({ title, message }),
      saveAndNavigate,
      navigate,
      markSavedCvvTouched: () => setSavedCvvTouched(true),
      markAllCardFieldsTouched: () => setTouched({ cardNumber: true, cardName: true, expiry: true, cvv: true }),
      setPendingNewCard,
      showSaveModal: () => setShowSaveModal(true),
      confirmAppointment,
      createAppointment: (slug, payload) => publicBookingApi.createAppointment(slug, payload),
      uploadReceipt: (id, file) => appointmentsApi.uploadTransferReceipt(id, file),
    };

    await strategy.process(ctx, actions);
  };

  const handleSaveCard = async () => {
    let last4Digits = "••••";
    if (pendingNewCard) {
      last4Digits = pendingNewCard.number.slice(-4);
      await saveCard({
        cardNumber: pendingNewCard.number,
        holderName: pendingNewCard.name,
        expiry: pendingNewCard.expiry,
        cvv: pendingNewCard.cvv,
      });
    }
    setShowSaveModal(false);
    const txId = `CRD-${Math.random().toString(36).substring(2, 11).toUpperCase()}`;
    saveAndNavigate({
      id: txId,
      status: "APPROVED",
      message: "Pago con nueva tarjeta de crédito aprobado y guardado en mis dispositivos.",
      method: "CARD",
      last4: last4Digits,
    });
  };

  const handleSkipSave = () => {
    const last4Digits = pendingNewCard ? pendingNewCard.number.slice(-4) : "••••";
    setShowSaveModal(false);
    const txId = `CRD-${Math.random().toString(36).substring(2, 11).toUpperCase()}`;
    saveAndNavigate({
      id: txId,
      status: "APPROVED",
      message: "Pago con nueva tarjeta de crédito procesado exitosamente.",
      method: "CARD",
      last4: last4Digits,
    });
  };

  return {
    // booking context
    draft,
    service,
    // payment method
    method,
    setMethod,
    cardMode,
    setCardMode,
    savedCards,
    selectedSavedCard,
    setSelectedSavedCard,
    cardCode,
    setCardCode,
    // new card form
    cardNumber,
    setCardNumber,
    cardName,
    setCardName,
    expiry,
    cvv,
    setCvv,
    touched,
    setTouched,
    errors,
    hasNewCardErrors,
    displayNumber,
    displayName,
    displayExpiry,
    // saved card
    savedCvv,
    setSavedCvv,
    savedCvvTouched,
    setSavedCvvTouched,
    savedCvvError,
    // transfer
    transferReceipt,
    setTransferReceipt,
    receiptInputRef,
    // UI state
    isSubmitting,
    showSaveModal,
    errorModal,
    setErrorModal,
    // derived payment values
    providerName,
    transferAlias,
    totalPrice,
    depositAmount,
    depositPct,
    amountToPay,
    payingDeposit,
    payBtnLabel,
    // booking summary
    dateLabel,
    timeLabel,
    employeeLabel,
    remaining,
    // handlers
    handleDeleteCard,
    handleExpiryChange,
    handlePay,
    handleSaveCard,
    handleSkipSave,
  };
}

export type UsePaymentPageReturn = ReturnType<typeof usePaymentPage>;
