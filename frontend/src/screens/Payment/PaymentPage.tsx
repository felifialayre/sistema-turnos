import { useCallback, useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";

import PublicShell from "@/components/PublicLayout/PublicShell";
import { formatCountdown, useSlotHoldCountdown } from "@/screens/BookDetails/hooks/useSlotHoldCountdown";
import {
  clearPublicBookingHold,
  readPublicBookingDraft,
  readPublicBookingProvider,
} from "@/screens/PublicHome/publicBookingStorage";
import { publicBookingApi } from "@/services/publicBookingApi";

type PaymentMethod = "mp" | "transfer";

export default function PaymentPage() {
  const navigate = useNavigate();
  const provider = readPublicBookingProvider();
  const draft = readPublicBookingDraft();

  const service = provider?.services.find((s) => s.id === draft.serviceId) ?? provider?.services[0];

  const [method, setMethod] = useState<PaymentMethod>("mp");
  const [isSubmitting, setIsSubmitting] = useState(false);

  // ── Countdown ──────────────────────────────────────────────────────────────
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

  // ── Derived values ─────────────────────────────────────────────────────────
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

  // ── Reservation confirmation logic ─────────────────────────────────────────
  const handlePay = async () => {
    if (!provider?.slug || !draft.serviceId || !draft.date || !draft.time || !draft.clientName) {
      alert("Faltan datos obligatorios para confirmar la reserva.");
      return;
    }

    const resolvedPaymentStatus: "NONE" | "DEPOSIT_PAID" | "FULL_PAID" = payingDeposit ? "DEPOSIT_PAID" : "FULL_PAID";

    const resolvedAmountPaid = amountToPay;

    const resolvedPaymentMethod: "MERCADO_PAGO" | "TRANSFER" = method === "mp" ? "MERCADO_PAGO" : "TRANSFER";

    setIsSubmitting(true);
    try {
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
        amountPaid: resolvedAmountPaid,
        paymentMethod: resolvedPaymentMethod,
      });

      clearPublicBookingHold();
      navigate("/reserva/confirmada");
    } catch (error) {
      console.error("Error al crear la reserva", error);
      alert("Hubo un error al confirmar la reserva. Por favor, intentá nuevamente o el horario ya no está disponible.");
    } finally {
      setIsSubmitting(false);
    }
  };

  // ── Date/time label ────────────────────────────────────────────────────────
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

  // ── Pay button label ───────────────────────────────────────────────────────
  const payBtnLabel = isSubmitting
    ? "Procesando reserva..."
    : method === "mp"
      ? `Pagar $${amountToPay.toLocaleString("es-AR")} con Mercado Pago →`
      : `Confirmar pago por transferencia →`;

  return (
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

              {/* Mercado Pago option */}
              <div
                onClick={() => setMethod("mp")}
                style={{
                  display: "flex",
                  alignItems: "flex-start",
                  gap: 14,
                  padding: 16,
                  border: `1.5px solid ${method === "mp" ? "var(--pt-mp-blue)" : "var(--pt-gray-200)"}`,
                  background: method === "mp" ? "#f0f9ff" : "white",
                  borderRadius: "var(--pt-radius-sm)",
                  cursor: "pointer",
                  marginBottom: 10,
                }}
              >
                <input
                  type="radio"
                  name="metodo"
                  checked={method === "mp"}
                  readOnly
                  style={{ accentColor: "var(--pt-mp-blue)", marginTop: 2 }}
                />
                <div style={{ display: "flex", alignItems: "flex-start", gap: 10 }}>
                  <div
                    style={{
                      background: "var(--pt-mp-blue)",
                      color: "white",
                      fontSize: 12,
                      fontWeight: 700,
                      padding: "4px 10px",
                      borderRadius: 6,
                      whiteSpace: "nowrap",
                      marginTop: 2,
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
              </div>

              {/* Bank Transfer Option */}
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
                    borderRadius: "var(--pt-radius-sm)",
                    cursor: "pointer",
                    marginBottom: 10,
                  }}
                >
                  <input
                    type="radio"
                    name="metodo"
                    checked={method === "transfer"}
                    readOnly
                    style={{ accentColor: "var(--pt-teal)", marginTop: 2 }}
                  />
                  <div>
                    <div style={{ fontWeight: 600, fontSize: 14 }}>Transferencia bancaria</div>
                    <div className="pt-text-muted" style={{ fontSize: 13, marginTop: 6 }}>
                      Transferí al alias:{" "}
                      <span
                        style={{
                          fontWeight: 700,
                          color: "var(--pt-teal-dark)",
                          background: "var(--pt-teal-light)",
                          border: "1px solid var(--pt-teal)",
                          padding: "2px 8px",
                          borderRadius: 4,
                          letterSpacing: "0.5px",
                        }}
                      >
                        {transferAlias}
                      </span>
                      <div style={{ marginTop: 6 }}>Una vez acreditada, confirmamos tu turno</div>
                    </div>
                  </div>
                </div>
              )}

              <div style={{ borderTop: "1px solid var(--pt-gray-200)", paddingTop: 20, marginTop: 10 }}>
                <button className="pt-btn-mp" onClick={handlePay} disabled={isSubmitting}>
                  {payBtnLabel}
                </button>
                <div style={{ display: "flex", alignItems: "center", justifyContent: "center", marginTop: 12 }}>
                  <div style={{ fontSize: 12, color: "var(--pt-gray-400)" }}>
                    🔒 Pago seguro. TurnosApp no almacena datos de tu tarjeta.
                  </div>
                </div>
              </div>
            </div>

            <div
              style={{
                background: "var(--pt-warning-light)",
                borderRadius: "var(--pt-radius)",
                padding: 16,
                borderLeft: "3px solid var(--pt-warning)",
              }}
            >
              <div style={{ fontSize: 13, fontWeight: 600, color: "#856404", marginBottom: 4 }}>
                ¿Qué pasa si no pagás a tiempo?
              </div>
              <div style={{ fontSize: 13, color: "var(--pt-gray-600)" }}>
                Si el contador llega a cero, tu reserva temporal se libera y el slot queda disponible para otros
                clientes. Podés volver a intentar desde el inicio.
              </div>
            </div>
          </div>

          {/* Sidebar */}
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
              {payingDeposit && (
                <div style={{ fontSize: 12, color: "var(--pt-gray-400)", marginTop: 4 }}>
                  Restante al llegar: ${(totalPrice - depositAmount).toLocaleString("es-AR")}
                </div>
              )}
            </div>
          </div>
        </div>
      </div>
    </PublicShell>
  );
}
