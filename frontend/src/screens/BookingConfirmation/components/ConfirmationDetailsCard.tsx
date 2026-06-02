import { readPublicBookingDraft, readPublicBookingProvider } from "@/screens/PublicHome/publicBookingStorage";
import { downloadReceiptPdf } from "@/utils/receiptPdf";

function DetailItem({ label, value, accent }: { label: string; value: string; accent?: boolean }) {
  return (
    <div style={{ padding: "14px 0", borderBottom: "1px solid #f0f2f4" }}>
      <div
        style={{
          fontSize: 10.5,
          fontWeight: 600,
          color: "#9ba3ac",
          textTransform: "uppercase",
          letterSpacing: ".6px",
          marginBottom: 5,
        }}
      >
        {label}
      </div>
      <div style={{ fontSize: 14.5, fontWeight: 600, color: accent ? "#0f6e56" : "var(--pt-navy)", lineHeight: 1.3 }}>
        {value}
      </div>
    </div>
  );
}

export default function ConfirmationDetailsCard() {
  const provider = readPublicBookingProvider();
  const draft = readPublicBookingDraft();

  const service = provider?.services.find((s) => s.id === draft.serviceId) ?? provider?.services[0];
  const total = service ? Number(service.price) : 0;

  const hasDepositConfig = service?.depositRequired === true;
  const deposit = service?.depositAmount
    ? Number(service.depositAmount)
    : service?.depositPercentage
      ? Math.round((total * Number(service.depositPercentage)) / 100)
      : Math.round(total * 0.3);

  const payingDeposit = hasDepositConfig && draft.payOption !== "full";
  const amountPaid = payingDeposit ? deposit : total;

  const rawMethod = String(draft.paymentReceiptMethod || "").toUpperCase();
  const isCash = rawMethod.includes("CASH");
  const isPendingTransfer = rawMethod.includes("TRANSFER");

  const pagoLabel = isCash
    ? `Al llegar — $${total.toLocaleString("es-AR", { minimumFractionDigits: 2 })}`
    : hasDepositConfig
      ? `Seña $${deposit.toLocaleString("es-AR", { minimumFractionDigits: 2 })}`
      : "Al llegar";

  let receiptMethodLabel = "No informado";
  let receiptAccentLabel = "No informado";
  let receiptAccentColor = "#6c757d";

  if (rawMethod.includes("CASH")) {
    receiptMethodLabel = "Pago en el local";
    receiptAccentLabel = "En local";
    receiptAccentColor = "#856404";
  } else if (rawMethod.includes("TRANSFER")) {
    receiptMethodLabel = "Transferencia bancaria";
    receiptAccentLabel = "Transferencia";
    receiptAccentColor = "#0d6efd";
  } else if (rawMethod.includes("MP") || rawMethod.includes("MERCADO")) {
    receiptMethodLabel = "Mercado Pago";
    receiptAccentLabel = "Mercado Pago";
    receiptAccentColor = "#0f6e56";
  } else if (rawMethod.includes("CARD") || rawMethod.includes("TARJETA")) {
    receiptMethodLabel = draft.paymentCardLast4
      ? `Tarjeta terminada en ${draft.paymentCardLast4}`
      : "Tarjeta de crédito/débito";
    receiptAccentLabel = "Tarjeta";
    receiptAccentColor = "#1f4a5f";
  }

  const receiptStatusLabel = isPendingTransfer
    ? "Pendiente de confirmación"
    : draft.paymentReceiptStatus === "APPROVED"
      ? "Aprobado"
      : "Sin comprobante";

  const receiptDateLabel = draft.paymentReceiptCreatedAt
    ? new Intl.DateTimeFormat("es-AR", { dateStyle: "medium", timeStyle: "short" }).format(
        new Date(draft.paymentReceiptCreatedAt),
      )
    : null;

  const handleDownloadReceipt = () => {
    if (!draft.paymentReceiptId) return;

    const providerLabel = provider?.name ?? "TurnosApp";
    const serviceLabel = draft.serviceName ?? service?.name ?? "Servicio";
    const employeeLabel = draft.employeeName ?? "Cualquier disponible";
    const dateTimeLabel =
      draft.dateLabel && draft.time ? `${draft.dateLabel} · ${draft.time}` : (draft.dateLabel ?? "No informado");
    const paidAt = receiptDateLabel ?? "No informado";
    const fileNameDate = String(draft.date ?? "fecha").replace(/[^0-9-]/g, "-");

    downloadReceiptPdf({
      providerLabel,
      serviceLabel,
      employeeLabel,
      dateTimeLabel,
      clientName: draft.clientName ?? "No informado",
      receiptId: draft.paymentReceiptId,
      receiptStatusLabel,
      receiptMethodLabel,
      receiptAccentLabel,
      receiptAccentColor,
      paidAt,
      amountPaid,
      totalAmount: total,
      payingDeposit,
      isCash,
      fileNameDate,
    });
  };

  return (
    <div
      style={{
        background: "white",
        borderRadius: 16,
        boxShadow: "0 8px 32px rgba(0,0,0,.1), 0 2px 8px rgba(0,0,0,.06)",
        overflow: "hidden",
        marginBottom: 20,
      }}
    >
      {/* Top bar dark */}
      <div
        style={{
          background: "linear-gradient(135deg, #1a3a4a 0%, #1f4a5f 100%)",
          padding: "20px 24px",
          display: "flex",
          alignItems: "center",
          justifyContent: "space-between",
        }}
      >
        <div>
          <div
            style={{
              fontSize: 12,
              color: "rgba(255,255,255,.5)",
              textTransform: "uppercase",
              letterSpacing: ".8px",
              marginBottom: 4,
            }}
          >
            Servicio
          </div>
          <div style={{ fontSize: 22, fontWeight: 700, color: "white" }}>
            {draft.serviceName ?? service?.name ?? "—"}
          </div>
        </div>
        <div
          style={{
            display: "flex",
            alignItems: "center",
            gap: 6,
            background: "rgba(255,255,255,.12)",
            border: "1px solid rgba(255,255,255,.2)",
            borderRadius: 20,
            padding: "6px 14px",
            fontSize: 13,
            color: "rgba(255,255,255,.85)",
            fontWeight: 500,
          }}
        >
          <svg
            width="13"
            height="13"
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            strokeWidth="2"
            strokeLinecap="round"
            strokeLinejoin="round"
          >
            <rect x="3" y="4" width="18" height="18" rx="2" />
            <line x1="16" y1="2" x2="16" y2="6" />
            <line x1="8" y1="2" x2="8" y2="6" />
            <line x1="3" y1="10" x2="21" y2="10" />
          </svg>
          {draft.dateLabel && draft.time ? `${draft.dateLabel} · ${draft.time}` : (draft.dateLabel ?? "—")}
        </div>
      </div>

      {/* Details grid */}
      <div style={{ padding: "4px 24px 0" }}>
        <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr" }}>
          <div style={{ paddingRight: 20, borderRight: "1px solid #f0f2f4" }}>
            <DetailItem label="Profesional" value={draft.employeeName ?? "Cualquier disponible"} />
            <DetailItem label="Duración" value={service ? `${service.durationMinutes} min` : "—"} />
          </div>
          <div style={{ paddingLeft: 20 }}>
            <DetailItem label="Lugar" value={provider?.name ?? "—"} />
            <DetailItem label="Pago solicitado" value={pagoLabel} accent />
          </div>
        </div>
      </div>

      <div
        style={{
          margin: "8px 24px 24px",
          background: "#e1f5ee",
          borderRadius: 10,
          padding: "14px 20px",
          display: "flex",
          alignItems: "center",
          justifyContent: "space-between",
        }}
      >
        <span style={{ fontSize: 13, color: "#0f6e56", fontWeight: 500 }}>Total del servicio</span>
        <span style={{ fontSize: 20, fontWeight: 600, color: "#0f6e56" }}>
          ${total.toLocaleString("es-AR", { minimumFractionDigits: 2 })}
        </span>
      </div>

      {draft.paymentReceiptId && (
        <div style={{ margin: "0 24px 24px", border: "1px solid #d9ece5", borderRadius: 12, overflow: "hidden" }}>
          <div style={{ background: "#f7fbf9", padding: "12px 16px", borderBottom: "1px solid #d9ece5" }}>
            <div
              style={{
                fontSize: 12,
                textTransform: "uppercase",
                letterSpacing: ".7px",
                color: "#7a8a84",
                fontWeight: 700,
              }}
            >
              Comprobante de pago
            </div>
          </div>
          <div style={{ padding: 16, display: "grid", gap: 12 }}>
            {isCash ? (
              <div
                style={{
                  background: "#fff8e1",
                  border: "1px solid #ffe082",
                  borderRadius: 8,
                  padding: "14px 16px",
                  color: "#856404",
                  fontWeight: 600,
                  fontSize: 14,
                }}
              >
                💵 Se abona el total de ${total.toLocaleString("es-AR", { minimumFractionDigits: 2 })} en el local al
                momento del turno.
              </div>
            ) : (
              <>
                <DetailItem label="Estado" value={receiptStatusLabel} accent />
                <DetailItem label="Medio" value={receiptMethodLabel} />
                <DetailItem
                  label="Detalle"
                  value={draft.paymentReceiptMessage || "Operación aprobada por la pasarela."}
                />
                <DetailItem
                  label="Importe"
                  value={`$${amountPaid.toLocaleString("es-AR", { minimumFractionDigits: 2 })}`}
                />
                {!isPendingTransfer && (
                  <DetailItem
                    label="Condición al llegar"
                    value={
                      payingDeposit
                        ? `Se cobra el resto: $${(total - amountPaid).toLocaleString("es-AR", { minimumFractionDigits: 2 })}`
                        : "No se paga nada"
                    }
                    accent={!payingDeposit}
                  />
                )}
                <DetailItem label="Referencia" value={draft.paymentReceiptId} />
                {receiptDateLabel && <DetailItem label="Fecha" value={receiptDateLabel} />}
              </>
            )}
          </div>

          {/* Download button area */}
          <div style={{ padding: "0 16px 16px" }}>
            {isPendingTransfer ? (
              /* ── Transferencia pendiente: banner informativo, sin botón de descarga ── */
              <div
                style={{
                  background: "linear-gradient(135deg, #fffbeb 0%, #fef3c7 100%)",
                  border: "1.5px solid #f59e0b",
                  borderRadius: 10,
                  padding: "14px 16px",
                  display: "flex",
                  gap: 12,
                  alignItems: "flex-start",
                }}
              >
                <div style={{ fontSize: 22, lineHeight: 1, flexShrink: 0 }}>⏳</div>
                <div>
                  <div style={{ fontWeight: 700, color: "#92400e", fontSize: 14, marginBottom: 4 }}>
                    Turno en espera de confirmación
                  </div>
                  <div style={{ fontSize: 13, color: "#78350f", lineHeight: 1.5 }}>
                    El comprobante estará disponible en <strong>Mis turnos</strong> una vez que el prestador confirme la
                    recepción de la transferencia.
                  </div>
                </div>
              </div>
            ) : (
              /* ── Pago confirmado: botón normal de descarga ── */
              <button
                type="button"
                className="pt-btn pt-btn-primary"
                onClick={handleDownloadReceipt}
                style={{ width: "100%" }}
              >
                Descargar comprobante
              </button>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
