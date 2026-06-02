import { jsPDF } from "jspdf";

import { readPublicBookingDraft, readPublicBookingProvider } from "@/screens/PublicHome/publicBookingStorage";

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

  const receiptStatusLabel = draft.paymentReceiptStatus === "APPROVED" ? "Aprobado" : "Sin comprobante";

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

    const receiptAmountStr = amountPaid.toLocaleString("es-AR", { minimumFractionDigits: 2 });
    const paidAt = receiptDateLabel ?? "No informado";

    const doc = new jsPDF({ unit: "mm", format: "a4" });

    doc.setFillColor(26, 58, 74);
    doc.rect(0, 0, 210, 38, "F");
    doc.setTextColor(255, 255, 255);
    doc.setFont("helvetica", "bold");
    doc.setFontSize(20);
    doc.text("Comprobante de pago", 16, 16);
    doc.setFont("helvetica", "normal");
    doc.setFontSize(11);
    doc.text(`${providerLabel} · Reserva confirmada`, 16, 24);

    doc.setDrawColor(217, 236, 229);
    doc.setFillColor(255, 255, 255);
    doc.roundedRect(12, 44, 186, 220, 3, 3, "S");

    const drawField = (x: number, y: number, w: number, title: string, value: string) => {
      doc.setDrawColor(217, 236, 229);
      doc.roundedRect(x, y, w, 24, 2, 2, "S");
      doc.setTextColor(102, 117, 127);
      doc.setFont("helvetica", "bold");
      doc.setFontSize(8);
      doc.text(title.toUpperCase(), x + 4, y + 6);

      doc.setTextColor(36, 50, 58);
      doc.setFont("helvetica", "normal");
      doc.setFontSize(10);
      const wrapped = doc.splitTextToSize(value, w - 8).slice(0, 2);
      doc.text(wrapped, x + 4, y + 12);
    };

    const colXLeft = 18;
    const colXRight = 106;
    const colW = 84;

    drawField(colXLeft, 50, colW, "Comprobante", draft.paymentReceiptId);
    drawField(colXRight, 50, colW, "Estado", receiptStatusLabel);

    if (isCash) {
      drawField(colXLeft, 78, colW, "Servicio", serviceLabel);
      drawField(colXRight, 78, colW, "Profesional", employeeLabel);
      drawField(colXLeft, 106, colW, "Turno", dateTimeLabel);
      drawField(colXRight, 106, colW, "Cliente", draft.clientName ?? "No informado");

      doc.setFillColor(255, 243, 205);
      doc.setDrawColor(255, 193, 7);
      doc.roundedRect(18, 138, 172, 28, 2, 2, "FD");
      doc.setTextColor(133, 100, 4);
      doc.setFont("helvetica", "bold");
      doc.setFontSize(10);
      doc.text("PAGO AL LLEGAR", 24, 148);
      doc.setFont("helvetica", "normal");
      doc.setFontSize(12);
      doc.text(
        `Se abona el total de $${total.toLocaleString("es-AR", { minimumFractionDigits: 2 })} en el local al momento del turno.`,
        24,
        158,
        { maxWidth: 160 },
      );
    } else {
      drawField(colXLeft, 78, colW, "Medio de pago", receiptMethodLabel);
      drawField(colXRight, 78, colW, "Fecha de pago", paidAt);
      drawField(colXLeft, 106, colW, "Servicio", serviceLabel);
      drawField(colXRight, 106, colW, "Profesional", employeeLabel);
      drawField(colXLeft, 134, colW, "Turno", dateTimeLabel);
      drawField(colXRight, 134, colW, "Cliente", draft.clientName ?? "No informado");

      doc.setFillColor(225, 245, 238);
      doc.setDrawColor(185, 226, 214);
      doc.roundedRect(18, 166, 172, 20, 2, 2, "FD");
      doc.setTextColor(15, 110, 86);
      doc.setFont("helvetica", "normal");
      doc.setFontSize(11);
      const importeLabelText = payingDeposit ? "Importe de Seña Abonado" : "Importe Total Abonado";
      doc.text(importeLabelText, 24, 178);
      doc.setFont("helvetica", "bold");
      doc.setFontSize(15);
      doc.text(`$${receiptAmountStr}`, 184, 178, { align: "right" });

      doc.setFillColor(248, 249, 250);
      doc.setDrawColor(222, 226, 230);
      doc.roundedRect(18, 192, 172, 18, 2, 2, "FD");
      doc.setFont("helvetica", "bold");
      doc.setFontSize(10);
      if (payingDeposit) {
        const pendingAmount = total - amountPaid;
        doc.setTextColor(133, 100, 4);
        doc.text(
          `AL LLEGAR SE COBRA EL RESTO: $${pendingAmount.toLocaleString("es-AR", { minimumFractionDigits: 2 })}`,
          24,
          203,
        );
      } else {
        doc.setTextColor(15, 110, 86);
        doc.text("AL LLEGAR NO SE PAGA NADA", 24, 203);
      }

      // Payment method block
      doc.setFillColor(248, 249, 250);
      doc.setDrawColor(233, 236, 239);
      doc.roundedRect(18, 216, 172, 24, 2, 2, "FD");
      doc.setTextColor(108, 117, 125);
      doc.setFont("helvetica", "bold");
      doc.setFontSize(8);
      doc.text("MEDIO DE PAGO UTILIZADO", 24, 224);
      doc.setTextColor(36, 50, 58);
      doc.setFont("helvetica", "bold");
      doc.setFontSize(13);
      doc.text(receiptMethodLabel, 24, 233);
      doc.setFillColor(255, 255, 255);
      doc.setDrawColor(receiptAccentColor);
      doc.roundedRect(146, 222, 36, 12, 2, 2, "S");
      doc.setTextColor(receiptAccentColor);
      doc.setFontSize(10);
      doc.text(receiptAccentLabel.toUpperCase(), 164, 230, { align: "center" });
    }

    doc.setTextColor(102, 117, 127);
    doc.setFont("helvetica", "normal");
    doc.setFontSize(8.5);
    doc.text("Documento emitido automáticamente por TurnosApp. Comprobante no fiscal.", 18, 256);

    const cleanClientName = String(draft.clientName ?? "cliente")
      .toLowerCase()
      .normalize("NFD")
      .replace(/[\u0300-\u036f]/g, "")
      .replace(/[^a-z0-9]/g, "-")
      .replace(/-+/g, "-")
      .replace(/^-|-$/g, "");

    const cleanDate = String(draft.date ?? "fecha").replace(/[^0-9-]/g, "-");

    doc.save(`comprobante-reserva-${cleanDate}-${cleanClientName}.pdf`);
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
              <div style={{
                background: "#fff8e1",
                border: "1px solid #ffe082",
                borderRadius: 8,
                padding: "14px 16px",
                color: "#856404",
                fontWeight: 600,
                fontSize: 14,
              }}>
                💵 Se abona el total de ${total.toLocaleString("es-AR", { minimumFractionDigits: 2 })} en el local al momento del turno.
              </div>
            ) : (
              <>
                <DetailItem label="Estado" value={receiptStatusLabel} accent />
                <DetailItem label="Medio" value={receiptMethodLabel} />
                <DetailItem label="Detalle" value={draft.paymentReceiptMessage || "Operación aprobada por la pasarela."} />
                <DetailItem
                  label="Importe"
                  value={`$${amountPaid.toLocaleString("es-AR", { minimumFractionDigits: 2 })}`}
                />
                <DetailItem
                  label="Condición al llegar"
                  value={
                    payingDeposit
                      ? `Se cobra el resto: $${(total - amountPaid).toLocaleString("es-AR", { minimumFractionDigits: 2 })}`
                      : "No se paga nada"
                  }
                  accent={!payingDeposit}
                />
                <DetailItem label="Referencia" value={draft.paymentReceiptId} />
                {receiptDateLabel && <DetailItem label="Fecha" value={receiptDateLabel} />}
              </>
            )}
          </div>

          <div style={{ padding: "0 16px 16px" }}>
            <button
              type="button"
              className="pt-btn pt-btn-primary"
              onClick={handleDownloadReceipt}
              style={{ width: "100%" }}
            >
              Descargar comprobante
            </button>
          </div>
        </div>
      )}
    </div>
  );
}