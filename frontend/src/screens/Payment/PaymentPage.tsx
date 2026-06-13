import { useCallback, useEffect, useRef, useState } from "react";
import { Link, useNavigate } from "react-router-dom";

import ErrorModal from "@/components/Modal/ErrorModal";
import PublicShell from "@/components/PublicLayout/PublicShell";
import { formatCountdown, useSlotHoldCountdown } from "@/screens/BookDetails/hooks/useSlotHoldCountdown";
import {
  clearPublicBookingHold,
  readPublicBookingDraft,
  readPublicBookingProvider,
  savePublicBookingDraft,
} from "@/screens/PublicHome/publicBookingStorage";
import { appointmentsApi } from "@/services/appointmentsApi";
import { type MockCardCode, paymentApi } from "@/services/paymentApi";
import { publicBookingApi } from "@/services/publicBookingApi";
import { type SavedCard, cvvMatchesCard, deleteCard, getSavedCards, saveCard } from "@/services/savedCardsStorage";

type PaymentMethod = "mp" | "transfer" | "card";
type CardMode = "mock" | "saved" | "new";

function validateCardNumber(v: string) {
  if (!v) return "Requerido";
  if (v.length !== 16) return "16 dígitos";
  return null;
}
function validateCardName(v: string) {
  if (!v.trim()) return "Requerido";
  if (v.trim().length < 3) return "Nombre muy corto";
  return null;
}
function validateExpiry(v: string) {
  if (!v) return "Requerido";
  if (!/^\d{2}\/\d{2}$/.test(v)) return "Formato MM/AA";
  const [mm, yy] = v.split("/").map(Number);
  if (mm < 1 || mm > 12) return "Mes inválido";
  const now = new Date();
  const expYear = 2000 + yy;
  if (expYear < now.getFullYear() || (expYear === now.getFullYear() && mm < now.getMonth() + 1))
    return "Tarjeta vencida";
  return null;
}
function validateCvv(v: string) {
  if (!v) return "Requerido";
  if (v.length !== 3) return "3 dígitos";
  return null;
}

const fieldBox = (err: boolean): React.CSSProperties => ({
  width: "100%",
  padding: "10px 12px",
  border: `1.5px solid ${err ? "#ef4444" : "var(--pt-gray-200)"}`,
  borderRadius: 8,
  fontSize: 14,
  outline: "none",
  boxSizing: "border-box",
  background: "white",
  color: "var(--pt-navy)",
  fontFamily: "inherit",
  transition: "border-color 0.15s",
});

const labelStyle: React.CSSProperties = {
  fontSize: 12,
  fontWeight: 600,
  color: "var(--pt-gray-500)",
  marginBottom: 5,
  letterSpacing: "0.3px",
  display: "block",
};

const errMsg: React.CSSProperties = {
  fontSize: 11,
  color: "#ef4444",
  marginTop: 3,
};

function CardVisual({ number, name, expiry }: { number: string; name: string; expiry: string }) {
  return (
    <div
      style={{
        background: "linear-gradient(135deg, #0f766e 0%, #14b8a6 100%)",
        borderRadius: 10,
        padding: "18px 20px",
        marginBottom: 16,
        color: "white",
        minHeight: 148,
        display: "flex",
        flexDirection: "column",
        justifyContent: "space-between",
      }}
    >
      <div style={{ fontSize: 10, opacity: 0.75, textTransform: "uppercase", letterSpacing: 1.5 }}>
        Tarjeta de crédito/débito
      </div>
      <div
        style={{
          fontSize: 22,
          fontWeight: 600,
          letterSpacing: 3,
          fontFamily: "monospace",
          opacity: number.includes("•") && number === "•••• •••• •••• ••••" ? 0.45 : 1,
        }}
      >
        {number}
      </div>
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "flex-end" }}>
        <div>
          <div style={{ fontSize: 9, opacity: 0.7, textTransform: "uppercase", letterSpacing: 0.8 }}>Titular</div>
          <div style={{ fontSize: 13, fontWeight: 700 }}>{name}</div>
        </div>
        <div style={{ textAlign: "right" }}>
          <div style={{ fontSize: 9, opacity: 0.7, textTransform: "uppercase", letterSpacing: 0.8 }}>Vence</div>
          <div style={{ fontSize: 13, fontWeight: 700 }}>{expiry}</div>
        </div>
      </div>
    </div>
  );
}

function SaveCardModal({ onSave, onSkip }: { onSave: () => void; onSkip: () => void }) {
  return (
    <div
      style={{
        position: "fixed",
        inset: 0,
        background: "rgba(0,0,0,0.5)",
        display: "flex",
        alignItems: "center",
        justifyContent: "center",
        zIndex: 9999,
      }}
      onClick={onSkip}
    >
      <div
        style={{
          background: "white",
          borderRadius: "var(--pt-radius)",
          padding: 28,
          maxWidth: 380,
          width: "90%",
          boxShadow: "0 20px 25px -5px rgba(0,0,0,0.1)",
        }}
        onClick={(e) => e.stopPropagation()}
      >
        <div style={{ fontSize: 20, marginBottom: 8 }}>💳</div>
        <h2 style={{ margin: "0 0 8px", fontSize: 17, fontWeight: 700, color: "var(--pt-navy)" }}>¿Guardar tarjeta?</h2>
        <p style={{ margin: "0 0 20px", fontSize: 13, color: "var(--pt-gray-600)", lineHeight: 1.6 }}>
          Solo guardamos los últimos 4 dígitos, el nombre y el vencimiento para agilizar tus próximas reservas. El CVV
          nunca se almacena.
        </p>
        <div style={{ display: "flex", gap: 10 }}>
          <button
            onClick={onSkip}
            style={{
              flex: 1,
              padding: "10px",
              border: "1.5px solid var(--pt-gray-200)",
              borderRadius: 8,
              background: "white",
              color: "var(--pt-gray-500)",
              fontWeight: 600,
              cursor: "pointer",
              fontSize: 14,
            }}
          >
            Ahora no
          </button>
          <button
            onClick={onSave}
            style={{
              flex: 1,
              padding: "10px",
              border: "none",
              borderRadius: 8,
              background: "var(--pt-teal)",
              color: "white",
              fontWeight: 600,
              cursor: "pointer",
              fontSize: 14,
            }}
          >
            Guardar
          </button>
        </div>
      </div>
    </div>
  );
}

export default function PaymentPage() {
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

  // ── Comprobante de transferencia ──────────────────────────────────────────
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

  // ── Eliminar tarjeta guardada ───────────────────────────────────────────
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

  const [cardNumber, setCardNumber] = useState("");
  const [cardName, setCardName] = useState("");
  const [expiry, setExpiry] = useState("");
  const [cvv, setCvv] = useState("");
  const [touched, setTouched] = useState({ cardNumber: false, cardName: false, expiry: false, cvv: false });

  // ── Countdown ─────────────────────────────────────────────────────────────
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

  // ── Derived values ────────────────────────────────────────────────────────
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

  // ── Expiry auto-slash ─────────────────────────────────────────────────────
  const handleExpiryChange = (raw: string) => {
    const digits = raw.replace(/\D/g, "").slice(0, 4);
    setExpiry(digits.length <= 2 ? digits : `${digits.slice(0, 2)}/${digits.slice(2)}`);
  };

  // ── Card preview values ───────────────────────────────────────────────────
  const displayNumber = cardNumber ? cardNumber.replace(/(.{4})/g, "$1 ").trim() : "•••• •••• •••• ••••";
  const displayName = cardName || "TU NOMBRE";
  const displayExpiry = expiry || "MM/AA";

  // ── New card validation ───────────────────────────────────────────────────
  const errors = {
    cardNumber: validateCardNumber(cardNumber),
    cardName: validateCardName(cardName),
    expiry: validateExpiry(expiry),
    cvv: validateCvv(cvv),
  };
  const hasNewCardErrors = Object.values(errors).some(Boolean);

  // ── Helper para guardar metadatos locales y redirigir ─────────────────────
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

  // ── Confirm appointment helper ────────────────────────────────────────────
  const confirmAppointment = async (cardCodeOverride?: MockCardCode) => {
    if (!provider?.slug || !draft.serviceId || !draft.date || !draft.time || !draft.clientName) {
      setErrorModal({ title: "Datos incompletos", message: "Faltan datos obligatorios para confirmar la reserva." });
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

  // ── Pay handler ───────────────────────────────────────────────────────────
  const handlePay = async () => {
    if (method === "mp") {
      navigate("/pago/mercado-pago");
      return;
    }

    if (method === "transfer") {
      if (!provider?.slug || !draft.serviceId || !draft.date || !draft.time || !draft.clientName) {
        setErrorModal({ title: "Datos incompletos", message: "Faltan datos obligatorios para confirmar la reserva." });
        return;
      }
      setIsSubmitting(true);
      try {
        const appointment = await publicBookingApi.createAppointment(provider.slug, {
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
          paymentStatus: "PENDING",
          amountPaid: amountToPay,
          paymentMethod: "TRANSFER",
        });

        if (transferReceipt && appointment?.id) {
          try {
            await appointmentsApi.uploadTransferReceipt(appointment.id, transferReceipt);
          } catch (e) {
            console.error("Error al subir comprobante", e);
          }
        }

        const txId = `TRF-${Math.random().toString(36).substring(2, 11).toUpperCase()}`;
        saveAndNavigate({
          id: txId,
          status: "APPROVED",
          message: "Reserva registrada. Queda PENDIENTE hasta que el prestador confirme la transferencia.",
          method: "TRANSFER",
        });
      } catch {
        setErrorModal({ title: "Error", message: "Hubo un error al registrar tu transferencia." });
      } finally {
        setIsSubmitting(false);
      }
      return;
    }

    // ── card methods ──
    if (cardMode === "mock") {
      setIsSubmitting(true);
      try {
        const paymentRes = await confirmAppointment(cardCode);
        if (paymentRes) {
          const generatedId =
            paymentRes.externalId || `MOCK-${Math.random().toString(36).substring(2, 11).toUpperCase()}`;
          saveAndNavigate({
            id: generatedId,
            status: "APPROVED",
            message: paymentRes.message || "Pago aprobado vía Simulador de Tarjetas",
            method: "CARD",
            last4: "4242",
          });
        }
      } catch {
        setErrorModal({ title: "Error", message: "Hubo un error al procesar el pago. Intentá de nuevo." });
      } finally {
        setIsSubmitting(false);
      }
      return;
    }

    if (cardMode === "saved") {
      if (!selectedSavedCard) return;
      setSavedCvvTouched(true);
      if (validateCvv(savedCvv)) return;

      setIsSubmitting(true);
      try {
        const match = await cvvMatchesCard(selectedSavedCard, savedCvv);
        if (!match) {
          setErrorModal({
            title: "CVV incorrecto",
            message: `El CVV no coincide con la tarjeta terminada en ${selectedSavedCard.last4}.`,
          });
          setIsSubmitting(false);
          return;
        }
        const paymentRes = await confirmAppointment();
        if (paymentRes) {
          const generatedId =
            paymentRes.externalId || `CRD-${Math.random().toString(36).substring(2, 11).toUpperCase()}`;
          saveAndNavigate({
            id: generatedId,
            status: "APPROVED",
            message: "Pago con tarjeta de crédito guardada procesado exitosamente.",
            method: "CARD",
            last4: selectedSavedCard.last4,
          });
        }
      } catch {
        setErrorModal({ title: "Error", message: "Hubo un error al procesar el pago. Intentá de nuevo." });
      } finally {
        setIsSubmitting(false);
      }
      return;
    }

    if (cardMode === "new") {
      setTouched({ cardNumber: true, cardName: true, expiry: true, cvv: true });
      if (hasNewCardErrors) return;

      setIsSubmitting(true);
      try {
        const paymentRes = await confirmAppointment();
        if (!paymentRes) {
          setIsSubmitting(false);
          return;
        }
        setPendingNewCard({ number: cardNumber, name: cardName, expiry, cvv });
        setShowSaveModal(true);
        setIsSubmitting(false);
      } catch {
        setErrorModal({ title: "Error", message: "Hubo un error al procesar el pago. Intentá de nuevo." });
        setIsSubmitting(false);
      }
      return;
    }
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

  const payBtnLabel = isSubmitting
    ? "Procesando reserva..."
    : method === "mp"
      ? `Pagar $${amountToPay.toLocaleString("es-AR")} con Mercado Pago →`
      : method === "transfer"
        ? `Confirmar pago por transferencia →`
        : cardMode === "mock"
          ? `Pagar con tarjeta de prueba →`
          : `Pagar $${amountToPay.toLocaleString("es-AR")} con tarjeta →`;

  const optionBox = (active: boolean): React.CSSProperties => ({
    border: `1.5px solid ${active ? "var(--pt-teal)" : "var(--pt-gray-200)"}`,
    borderRadius: 8,
    marginBottom: 8,
    background: active ? "var(--pt-teal-light)" : "#fafafa",
    overflow: "hidden",
  });

  return (
    <>
      <PublicShell authenticated>
        <div className="pt-container">
          <div
            style={{
              marginBottom: 28,
              display: "flex",
              alignItems: "center",
              justifyContent: "space-between",
              flexWrap: "wrap",
              gap: 12,
            }}
          >
            <div style={{ display: "flex", alignItems: "center", gap: 12 }}>
              <Link to="/reservar/datos" className="pt-btn pt-btn-ghost pt-btn-sm">
                ← Atrás
              </Link>
              <div>
                <div style={{ fontSize: 13, color: "var(--pt-gray-400)" }}>{providerName} › Pago</div>
                <h1 style={{ fontSize: 24, fontWeight: 700, color: "var(--pt-navy)", margin: 0 }}>Completá el pago</h1>
              </div>
            </div>
            {draft.holdExpiresAt && (
              <span className="pt-badge pt-badge-warning" style={{ fontSize: 14, padding: "8px 16px" }}>
                ⏱ Tu turno está reservado por <strong style={{ marginLeft: 4 }}>{formatCountdown(remaining)}</strong>
              </span>
            )}
          </div>

          <div className="pt-grid-wizard">
            <div>
              <div className="pt-card" style={{ marginBottom: 20 }}>
                <div style={{ fontSize: 15, fontWeight: 600, marginBottom: 16 }}>Elegí cómo pagar</div>

                <div
                  onClick={() => setMethod("mp")}
                  style={{
                    display: "flex",
                    alignItems: "center",
                    gap: 14,
                    padding: 16,
                    border: `1.5px solid ${method === "mp" ? "var(--pt-mp-blue)" : "var(--pt-gray-200)"}`,
                    background: method === "mp" ? "#f0f9ff" : "white",
                    borderRadius: 10,
                    cursor: "pointer",
                    marginBottom: 8,
                  }}
                >
                  <input
                    type="radio"
                    name="metodo"
                    checked={method === "mp"}
                    readOnly
                    style={{ accentColor: "var(--pt-mp-blue)", flexShrink: 0 }}
                  />
                  <div
                    style={{
                      background: "var(--pt-mp-blue)",
                      color: "white",
                      fontSize: 11,
                      fontWeight: 700,
                      padding: "4px 10px",
                      borderRadius: 6,
                      whiteSpace: "nowrap",
                      flexShrink: 0,
                    }}
                  >
                    Mercado Pago
                  </div>
                  <div>
                    <div style={{ fontWeight: 600, fontSize: 14 }}>Mercado Pago</div>
                    <div className="pt-text-muted" style={{ fontSize: 13 }}>
                      Tarjeta de crédito/débito, dinero en cuenta, cuotas
                    </div>
                  </div>
                </div>

                <div
                  style={{
                    border: `1.5px solid ${method === "card" ? "var(--pt-teal)" : "var(--pt-gray-200)"}`,
                    borderRadius: 10,
                    marginBottom: 8,
                    overflow: "hidden",
                    background: "white",
                  }}
                >
                  <div
                    onClick={() => setMethod("card")}
                    style={{ display: "flex", alignItems: "center", gap: 14, padding: 16, cursor: "pointer" }}
                  >
                    <input
                      type="radio"
                      name="metodo"
                      checked={method === "card"}
                      readOnly
                      style={{ accentColor: "var(--pt-teal)", flexShrink: 0 }}
                    />
                    <div
                      style={{
                        background: "var(--pt-teal)",
                        color: "white",
                        fontSize: 11,
                        fontWeight: 700,
                        padding: "4px 10px",
                        borderRadius: 6,
                        whiteSpace: "nowrap",
                        flexShrink: 0,
                      }}
                    >
                      Tarjeta
                    </div>
                    <div>
                      <div style={{ fontWeight: 600, fontSize: 14 }}>Tarjeta de crédito/débito</div>
                      <div className="pt-text-muted" style={{ fontSize: 13 }}>
                        Usá tu tarjeta de prueba o agregá una nueva
                      </div>
                    </div>
                  </div>

                  {method === "card" && (
                    <div style={{ padding: "0 14px 14px" }}>
                      {/* Prueba */}
                      <div style={optionBox(cardMode === "mock")}>
                        <label
                          style={{
                            display: "flex",
                            alignItems: "center",
                            gap: 10,
                            padding: "12px 14px",
                            cursor: "pointer",
                          }}
                        >
                          <input
                            type="radio"
                            name="cardMode"
                            checked={cardMode === "mock"}
                            onChange={() => setCardMode("mock")}
                            style={{ accentColor: "var(--pt-teal)" }}
                          />
                          <span style={{ fontWeight: 600, fontSize: 14, color: "var(--pt-navy)" }}>
                            Tarjeta de prueba
                          </span>
                        </label>
                        {cardMode === "mock" && (
                          <div style={{ padding: "0 14px 14px" }}>
                            <div
                              style={{
                                background: "linear-gradient(135deg, #0f766e 0%, #14b8a6 100%)",
                                borderRadius: 10,
                                padding: "18px 20px",
                                marginBottom: 14,
                                color: "white",
                                minHeight: 148,
                                display: "flex",
                                flexDirection: "column",
                                justifyContent: "space-between",
                              }}
                            >
                              <div
                                style={{ fontSize: 10, opacity: 0.75, textTransform: "uppercase", letterSpacing: 1.5 }}
                              >
                                Tarjeta simulada
                              </div>
                              <div style={{ fontSize: 24, fontWeight: 600, letterSpacing: 3, fontFamily: "monospace" }}>
                                4242 4242 4242 4242
                              </div>
                              <div style={{ display: "flex", justifyContent: "space-between", alignItems: "flex-end" }}>
                                <div>
                                  <div
                                    style={{
                                      fontSize: 9,
                                      opacity: 0.7,
                                      textTransform: "uppercase",
                                      letterSpacing: 0.8,
                                    }}
                                  >
                                    Titular
                                  </div>
                                  <div style={{ fontSize: 13, fontWeight: 700 }}>TURNOS APP</div>
                                </div>
                                <div style={{ textAlign: "right" }}>
                                  <div
                                    style={{
                                      fontSize: 9,
                                      opacity: 0.7,
                                      textTransform: "uppercase",
                                      letterSpacing: 0.8,
                                    }}
                                  >
                                    Vence
                                  </div>
                                  <div style={{ fontSize: 13, fontWeight: 700 }}>12/29</div>
                                </div>
                              </div>
                            </div>
                            <div style={{ display: "flex", gap: 8 }}>
                              {(
                                [
                                  { code: "APRO" as const, label: "APRO", desc: "Aprobado" },
                                  { code: "OTHE" as const, label: "OTHE", desc: "Rechazado" },
                                  { code: "FUND" as const, label: "FUND", desc: "Sin fondos" },
                                ] as const
                              ).map((opt) => (
                                <button
                                  key={opt.code}
                                  type="button"
                                  onClick={() => setCardCode(opt.code)}
                                  style={{
                                    flex: 1,
                                    padding: "10px 6px",
                                    border: `2px solid ${cardCode === opt.code ? "var(--pt-teal)" : "var(--pt-gray-200)"}`,
                                    background: "white",
                                    borderRadius: 8,
                                    cursor: "pointer",
                                    fontWeight: 700,
                                    color: cardCode === opt.code ? "var(--pt-teal-dark)" : "var(--pt-gray-400)",
                                    transition: "all 0.15s",
                                  }}
                                >
                                  <div style={{ fontSize: 13 }}>{opt.label}</div>
                                  <div style={{ fontSize: 11, fontWeight: 400, marginTop: 1 }}>{opt.desc}</div>
                                </button>
                              ))}
                            </div>
                          </div>
                        )}
                      </div>

                      {savedCards.map((card) => (
                        <div
                          key={card.id}
                          style={{
                            ...optionBox(cardMode === "saved" && selectedSavedCard?.id === card.id),
                            position: "relative",
                          }}
                        >
                          <label
                            style={{
                              display: "flex",
                              alignItems: "center",
                              gap: 10,
                              padding: "12px 14px",
                              cursor: "pointer",
                            }}
                          >
                            <input
                              type="radio"
                              name="cardMode"
                              checked={cardMode === "saved" && selectedSavedCard?.id === card.id}
                              onChange={() => {
                                setCardMode("saved");
                                setSelectedSavedCard(card);
                                setSavedCvv("");
                                setSavedCvvTouched(false);
                              }}
                              style={{ accentColor: "var(--pt-teal)" }}
                            />
                            <div style={{ display: "flex", alignItems: "center", gap: 10, flex: 1 }}>
                              <div
                                style={{
                                  background: "linear-gradient(135deg, #0f766e 0%, #14b8a6 100%)",
                                  borderRadius: 6,
                                  padding: "6px 10px",
                                  color: "white",
                                  fontSize: 13,
                                  fontFamily: "monospace",
                                  fontWeight: 700,
                                  letterSpacing: 1,
                                }}
                              >
                                •••• {card.last4}
                              </div>
                              <div>
                                <div style={{ fontWeight: 600, fontSize: 14, color: "var(--pt-navy)" }}>
                                  {card.holderName}
                                </div>
                                <div style={{ fontSize: 12, color: "var(--pt-gray-500)" }}>Vence {card.expiry}</div>
                              </div>
                            </div>
                          </label>
                          <button
                            type="button"
                            aria-label={`Eliminar tarjeta terminada en ${card.last4}`}
                            title="Eliminar tarjeta"
                            onClick={(e) => {
                              e.stopPropagation();
                              handleDeleteCard(card.id);
                            }}
                            style={{
                              position: "absolute",
                              top: 10,
                              right: 10,
                              width: 24,
                              height: 24,
                              display: "flex",
                              alignItems: "center",
                              justifyContent: "center",
                              border: "none",
                              borderRadius: "50%",
                              background: "var(--pt-gray-200)",
                              color: "var(--pt-gray-600)",
                              fontSize: 14,
                              lineHeight: 1,
                              cursor: "pointer",
                              padding: 0,
                            }}
                          >
                            ✕
                          </button>
                          {cardMode === "saved" && selectedSavedCard?.id === card.id && (
                            <div style={{ padding: "0 14px 14px" }}>
                              <label style={labelStyle}>CVV</label>
                              <input
                                type="text"
                                inputMode="numeric"
                                placeholder="123"
                                value={savedCvv}
                                onChange={(e) => setSavedCvv(e.target.value.replace(/\D/g, "").slice(0, 3))}
                                onBlur={() => setSavedCvvTouched(true)}
                                maxLength={3}
                                style={{
                                  ...fieldBox(savedCvvTouched && !!validateCvv(savedCvv)),
                                  fontFamily: "monospace",
                                  maxWidth: 120,
                                }}
                              />
                              {savedCvvTouched && validateCvv(savedCvv) && (
                                <div style={errMsg}>{validateCvv(savedCvv)}</div>
                              )}
                            </div>
                          )}
                        </div>
                      ))}

                      <div style={optionBox(cardMode === "new")}>
                        <label
                          style={{
                            display: "flex",
                            alignItems: "center",
                            gap: 10,
                            padding: "12px 14px",
                            cursor: "pointer",
                          }}
                        >
                          <input
                            type="radio"
                            name="cardMode"
                            checked={cardMode === "new"}
                            onChange={() => setCardMode("new")}
                            style={{ accentColor: "var(--pt-teal)" }}
                          />
                          <span style={{ fontWeight: 600, fontSize: 14, color: "var(--pt-navy)" }}>
                            Agregar una tarjeta nueva
                          </span>
                        </label>
                        {cardMode === "new" && (
                          <div style={{ padding: "0 14px 14px" }}>
                            <CardVisual number={displayNumber} name={displayName} expiry={displayExpiry} />
                            <div style={{ display: "flex", gap: 10, marginBottom: 10 }}>
                              <div style={{ flex: 2 }}>
                                <label style={labelStyle}>Número de tarjeta</label>
                                <input
                                  type="text"
                                  inputMode="numeric"
                                  placeholder="1234 5678 9012 3456"
                                  value={cardNumber}
                                  onChange={(e) => setCardNumber(e.target.value.replace(/\D/g, "").slice(0, 16))}
                                  onBlur={() => setTouched((t) => ({ ...t, cardNumber: true }))}
                                  style={{
                                    ...fieldBox(!!touched.cardNumber && !!errors.cardNumber),
                                    fontFamily: "monospace",
                                  }}
                                />
                                {touched.cardNumber && errors.cardNumber && (
                                  <div style={errMsg}>{errors.cardNumber}</div>
                                )}
                              </div>
                              <div style={{ flex: 1 }}>
                                <label style={labelStyle}>Vencimiento</label>
                                <input
                                  type="text"
                                  inputMode="numeric"
                                  placeholder="MM/AA"
                                  value={expiry}
                                  onChange={(e) => handleExpiryChange(e.target.value)}
                                  onBlur={() => setTouched((t) => ({ ...t, expiry: true }))}
                                  maxLength={5}
                                  style={{ ...fieldBox(!!touched.expiry && !!errors.expiry), fontFamily: "monospace" }}
                                />
                                {touched.expiry && errors.expiry && <div style={errMsg}>{errors.expiry}</div>}
                              </div>
                            </div>
                            <div style={{ display: "flex", gap: 10 }}>
                              <div style={{ flex: 2 }}>
                                <label style={labelStyle}>Titular</label>
                                <input
                                  type="text"
                                  placeholder="Como figura en la tarjeta"
                                  value={cardName}
                                  onChange={(e) => setCardName(e.target.value.toUpperCase())}
                                  onBlur={() => setTouched((t) => ({ ...t, cardName: true }))}
                                  style={fieldBox(!!touched.cardName && !!errors.cardName)}
                                />
                                {touched.cardName && errors.cardName && <div style={errMsg}>{errors.cardName}</div>}
                              </div>
                              <div style={{ flex: 1 }}>
                                <label style={labelStyle}>CVV</label>
                                <input
                                  type="text"
                                  inputMode="numeric"
                                  placeholder="123"
                                  value={cvv}
                                  onChange={(e) => setCvv(e.target.value.replace(/\D/g, "").slice(0, 3))}
                                  onBlur={() => setTouched((t) => ({ ...t, cvv: true }))}
                                  maxLength={3}
                                  style={{ ...fieldBox(!!touched.cvv && !!errors.cvv), fontFamily: "monospace" }}
                                />
                                {touched.cvv && errors.cvv && <div style={errMsg}>{errors.cvv}</div>}
                              </div>
                            </div>
                          </div>
                        )}
                      </div>
                    </div>
                  )}
                </div>

                {transferAlias && (
                  <div
                    onClick={() => setMethod("transfer")}
                    style={{
                      display: "flex",
                      alignItems: "flex-start",
                      gap: 14,
                      padding: 16,
                      border: `1.5px solid ${method === "transfer" ? "var(--pt-teal)" : "var(--pt-gray-200)"}`,
                      background: method === "transfer" ? "var(--pt-teal-light)" : "white",
                      borderRadius: 10,
                      cursor: "pointer",
                      marginBottom: 8,
                    }}
                  >
                    <input
                      type="radio"
                      name="metodo"
                      checked={method === "transfer"}
                      readOnly
                      style={{ accentColor: "var(--pt-teal)", marginTop: 2 }}
                    />
                    <div style={{ flex: 1 }}>
                      <div style={{ fontWeight: 600, fontSize: 14 }}>Transferencia bancaria</div>
                      <div className="pt-text-muted" style={{ fontSize: 13, marginTop: 4 }}>
                        Transferí al alias:{" "}
                        <span
                          style={{
                            fontWeight: 700,
                            color: "var(--pt-teal-dark)",
                            background: "white",
                            border: "1px solid var(--pt-teal)",
                            padding: "1px 8px",
                            borderRadius: 4,
                            letterSpacing: "0.5px",
                          }}
                        >
                          {transferAlias}
                        </span>
                        <div style={{ marginTop: 4 }}>Una vez acreditada, confirmamos tu turno.</div>
                      </div>

                      {/* ── Comprobante de transferencia ── */}
                      {method === "transfer" && (
                        <div style={{ marginTop: 14 }} onClick={(e) => e.stopPropagation()}>
                          <label style={labelStyle}>Adjuntar comprobante (opcional)</label>
                          <input
                            ref={receiptInputRef}
                            type="file"
                            accept="image/jpeg,image/png,image/webp,application/pdf"
                            onChange={(e) => setTransferReceipt(e.target.files?.[0] ?? null)}
                            style={{ display: "none" }}
                          />
                          {transferReceipt ? (
                            <div
                              style={{
                                display: "flex",
                                alignItems: "center",
                                gap: 10,
                                padding: "10px 14px",
                                borderRadius: "var(--pt-radius-sm)",
                                border: "1.5px solid var(--pt-teal)",
                                background: "var(--pt-teal-light)",
                              }}
                            >
                              <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="var(--pt-teal-dark)" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" style={{ flexShrink: 0 }}>
                                <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/>
                              </svg>
                              <span style={{ fontSize: 13, color: "var(--pt-teal-dark)", fontWeight: 500, flex: 1, overflow: "hidden", textOverflow: "ellipsis", whiteSpace: "nowrap" }}>
                                {transferReceipt.name}
                              </span>
                              <button
                                type="button"
                                onClick={() => { setTransferReceipt(null); if (receiptInputRef.current) receiptInputRef.current.value = ""; }}
                                style={{ background: "none", border: "none", cursor: "pointer", padding: 2, color: "var(--pt-teal-dark)", lineHeight: 1, flexShrink: 0 }}
                                title="Quitar archivo"
                              >
                                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.5" strokeLinecap="round"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
                              </button>
                            </div>
                          ) : (
                            <button
                              type="button"
                              onClick={() => receiptInputRef.current?.click()}
                              style={{
                                width: "100%",
                                padding: "14px 0",
                                border: "1.5px dashed var(--pt-gray-200)",
                                borderRadius: "var(--pt-radius-sm)",
                                background: "#fafafa",
                                cursor: "pointer",
                                display: "flex",
                                flexDirection: "column",
                                alignItems: "center",
                                gap: 6,
                                transition: "border-color .15s, background .15s",
                              }}
                              onMouseEnter={(e) => { (e.currentTarget as HTMLButtonElement).style.borderColor = "var(--pt-teal)"; (e.currentTarget as HTMLButtonElement).style.background = "var(--pt-teal-light)"; }}
                              onMouseLeave={(e) => { (e.currentTarget as HTMLButtonElement).style.borderColor = "var(--pt-gray-200)"; (e.currentTarget as HTMLButtonElement).style.background = "#fafafa"; }}
                            >
                              <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="var(--pt-gray-400)" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round">
                                <path d="M21.44 11.05l-9.19 9.19a6 6 0 0 1-8.49-8.49l9.19-9.19a4 4 0 0 1 5.66 5.66L9.41 17.41a2 2 0 0 1-2.83-2.83l8.49-8.48"/>
                              </svg>
                              <span style={{ fontSize: 13, color: "var(--pt-gray-500)" }}>Seleccionar archivo</span>
                              <span style={{ fontSize: 11, color: "var(--pt-gray-400)" }}>JPG, PNG, WEBP o PDF · máx. 10 MB</span>
                            </button>
                          )}
                        </div>
                      )}
                    </div>
                  </div>
                )}

                <div style={{ borderTop: "1px solid var(--pt-gray-100)", paddingTop: 20, marginTop: 12 }}>
                  <button className="pt-btn-mp" onClick={handlePay} disabled={isSubmitting}>
                    {payBtnLabel}
                  </button>
                </div>
              </div>
            </div>

            <div className="pt-sidebar">
              <div style={{ fontSize: 15, fontWeight: 600, marginBottom: 16, color: "var(--pt-navy)" }}>
                Detalle del pago
              </div>
              <div
                style={{
                  background: "var(--pt-teal-light)",
                  borderRadius: 8,
                  padding: 14,
                  marginBottom: 16,
                  borderLeft: "3px solid var(--pt-teal)",
                }}
              >
                <div style={{ fontWeight: 700, color: "var(--pt-teal-dark)", marginBottom: 4 }}>
                  {draft.serviceName ?? service?.name ?? "Servicio"}
                </div>
                <div style={{ fontSize: 13, color: "var(--pt-gray-600)" }}>
                  {dateLabel} · {timeLabel}
                </div>
                <div style={{ fontSize: 13, color: "var(--pt-gray-600)" }}>{employeeLabel}</div>
              </div>
              <div style={{ display: "flex", flexDirection: "column", gap: 8, marginBottom: 16 }}>
                <div style={{ display: "flex", justifyContent: "space-between", fontSize: 14 }}>
                  <span style={{ color: "var(--pt-gray-500)" }}>Total del servicio</span>
                  <span>${totalPrice.toLocaleString("es-AR")}</span>
                </div>
                {payingDeposit && (
                  <div style={{ display: "flex", justifyContent: "space-between", fontSize: 14 }}>
                    <span style={{ color: "var(--pt-gray-500)" }}>Seña ({depositPct}%)</span>
                    <span>${depositAmount.toLocaleString("es-AR")}</span>
                  </div>
                )}
              </div>
              <div style={{ borderTop: "1px solid var(--pt-gray-200)", paddingTop: 12 }}>
                <div
                  style={{
                    display: "flex",
                    justifyContent: "space-between",
                    fontSize: 18,
                    fontWeight: 700,
                    color: "var(--pt-teal-dark)",
                  }}
                >
                  <span>Total a pagar ahora</span>
                  <span>${amountToPay.toLocaleString("es-AR")}</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </PublicShell>

      <ErrorModal
        isOpen={!!errorModal}
        title={errorModal?.title || ""}
        message={errorModal?.message || ""}
        onClose={() => setErrorModal(null)}
      />
      {showSaveModal && <SaveCardModal onSave={handleSaveCard} onSkip={handleSkipSave} />}
    </>
  );
}
