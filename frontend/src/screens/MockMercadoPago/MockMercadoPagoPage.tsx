import { useCallback, useEffect, useState } from "react";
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
import { paymentApi } from "@/services/paymentApi";
import { publicBookingApi } from "@/services/publicBookingApi";

export default function MockMercadoPagoPage() {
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
      console.error("Error al cargar la billetera", error);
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
    } catch (error) {
      console.error("Error en el checkout mock de Mercado Pago", error);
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
      console.error("Error al recargar saldo", error);
      const msg = error instanceof Error ? error.message : "Intentá nuevamente.";
      setErrorModal({ title: "No pudimos recargar saldo", message: msg });
    } finally {
      setTopUpLoading(null);
    }
  };

  const canPayWithWallet = walletBalance >= amountToPay;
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
              <Link to="/pago" className="pt-btn pt-btn-ghost pt-btn-sm">
                ← Volver
              </Link>
              <div>
                <div style={{ fontSize: 13, color: "var(--pt-gray-400)" }}>{providerName} › Mercado Pago</div>
                <h1 style={{ fontSize: 24, fontWeight: 700, color: "var(--pt-navy)", margin: 0 }}>
                  Checkout de Mercado Pago
                </h1>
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
                <div
                  style={{
                    display: "flex",
                    justifyContent: "space-between",
                    alignItems: "center",
                    gap: 12,
                    marginBottom: 16,
                  }}
                >
                  <div>
                    <div style={{ fontSize: 15, fontWeight: 700, color: "var(--pt-navy)" }}>Tu billetera</div>
                    <div style={{ fontSize: 13, color: "var(--pt-gray-400)" }}>
                      {walletEmail ?? draft.clientEmail ?? "Cuenta mock"}
                    </div>
                  </div>
                  <div style={{ textAlign: "right" }}>
                    <div style={{ fontSize: 12, color: "var(--pt-gray-400)" }}>Saldo disponible</div>
                    <div
                      style={{
                        fontSize: 28,
                        fontWeight: 800,
                        color: walletBalance >= amountToPay ? "var(--pt-teal-dark)" : "#b02a37",
                      }}
                    >
                      ${walletBalance.toLocaleString("es-AR")}
                    </div>
                  </div>
                </div>

                <div style={{ display: "grid", gridTemplateColumns: "repeat(3, 1fr)", gap: 10, marginBottom: 12 }}>
                  {[5000, 10000, 20000].map((amount) => (
                    <button
                      key={amount}
                      type="button"
                      className="pt-btn pt-btn-ghost pt-btn-sm"
                      onClick={() => void topUpWallet(amount)}
                      disabled={topUpLoading != null}
                    >
                      {topUpLoading === amount ? "Cargando..." : `+ $${amount.toLocaleString("es-AR")}`}
                    </button>
                  ))}
                </div>

                {!canPayWithWallet && (
                  <div className="alert alert-warning py-2" role="status" style={{ fontSize: 13, marginBottom: 0 }}>
                    No te alcanza el saldo para pagar esta seña. Podés recargar o cambiar a tarjeta de prueba.
                  </div>
                )}
              </div>

              <div className="pt-card">
                <div style={{ fontSize: 15, fontWeight: 600, marginBottom: 16 }}>Resumen del checkout</div>

                <div style={{ display: "grid", gap: 12 }}>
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
                  <div
                    style={{
                      display: "flex",
                      justifyContent: "space-between",
                      fontSize: 18,
                      fontWeight: 700,
                      color: "var(--pt-teal-dark)",
                      paddingTop: 8,
                      borderTop: "1px solid var(--pt-gray-200)",
                    }}
                  >
                    <span>Total a pagar ahora</span>
                    <span>${amountToPay.toLocaleString("es-AR")}</span>
                  </div>
                </div>

                <div style={{ marginTop: 18 }}>
                  <button
                    type="button"
                    className="pt-btn-mp"
                    onClick={() => void saveAndFinishBooking()}
                    disabled={isSubmitting || !canPayWithWallet || isLoadingWallet}
                  >
                    {isSubmitting ? "Procesando pago..." : "Pagar con saldo de Mercado Pago"}
                  </button>
                  <div style={{ fontSize: 12, color: "var(--pt-gray-400)", marginTop: 12, textAlign: "center" }}>
                    Simulación de Mercado Pago. El saldo de la billetera se actualiza en el mock.
                  </div>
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
                  borderRadius: "var(--pt-radius-sm)",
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
                  <span style={{ color: "var(--pt-gray-500)" }}>Saldo disponible</span>
                  <span>${walletBalance.toLocaleString("es-AR")}</span>
                </div>
                <div style={{ display: "flex", justifyContent: "space-between", fontSize: 14 }}>
                  <span style={{ color: "var(--pt-gray-500)" }}>A pagar ahora</span>
                  <span>${amountToPay.toLocaleString("es-AR")}</span>
                </div>
              </div>

              <div style={{ borderTop: "1px solid var(--pt-gray-200)", paddingTop: 12 }}>
                <div
                  style={{
                    display: "flex",
                    justifyContent: "space-between",
                    marginTop: 12,
                    fontSize: 12,
                    color: "var(--pt-gray-500)",
                  }}
                >
                  <span>Modo activo</span>
                  <span style={{ fontWeight: 700, color: "var(--pt-navy)" }}>Saldo de billetera</span>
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
    </>
  );
}
