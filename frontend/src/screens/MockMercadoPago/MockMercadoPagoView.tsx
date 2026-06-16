import { Link } from "react-router-dom";

import ErrorModal from "@/components/Modal/ErrorModal";
import PublicShell from "@/components/PublicLayout/PublicShell";

import type { UseMockMercadoPagoPageReturn } from "./hooks/useMockMercadoPagoPage";

export default function MockMercadoPagoView({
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
  countdownLabel,
  totalPrice,
  depositAmount,
  depositPct,
  payingDeposit,
  amountToPay,
  dateLabel,
  timeLabel,
  employeeLabel,
  canPayWithWallet,
  saveAndFinishBooking,
  topUpWallet,
}: UseMockMercadoPagoPageReturn) {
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
                ⏱ Tu turno está reservado por <strong style={{ marginLeft: 4 }}>{countdownLabel}</strong>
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
                        color: canPayWithWallet ? "var(--pt-teal-dark)" : "#b02a37",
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
