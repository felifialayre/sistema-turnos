import { readPublicBookingDraft, readPublicBookingProvider } from "@/screens/PublicHome/publicBookingStorage";
import { downloadReceiptPdf } from "@/utils/receiptPdf";

export function useConfirmationDetailsCard() {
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
    const fileNameDate = String(draft.date ?? "fecha").replace(/[^0-9-]/g, "-");
    downloadReceiptPdf({
      providerLabel: provider?.name ?? "TurnosApp",
      serviceLabel: draft.serviceName ?? service?.name ?? "Servicio",
      employeeLabel: draft.employeeName ?? "Cualquier disponible",
      dateTimeLabel: draft.dateLabel && draft.time ? `${draft.dateLabel} · ${draft.time}` : (draft.dateLabel ?? "No informado"),
      clientName: draft.clientName ?? "No informado",
      receiptId: draft.paymentReceiptId,
      receiptStatusLabel,
      receiptMethodLabel,
      receiptAccentLabel,
      receiptAccentColor,
      paidAt: receiptDateLabel ?? "No informado",
      amountPaid,
      totalAmount: total,
      payingDeposit,
      isCash,
      fileNameDate,
    });
  };

  return {
    provider, draft, service, total, deposit, payingDeposit, amountPaid,
    isCash, isPendingTransfer, pagoLabel,
    receiptMethodLabel, receiptAccentLabel, receiptAccentColor,
    receiptStatusLabel, receiptDateLabel,
    handleDownloadReceipt,
  };
}

export type UseConfirmationDetailsCardReturn = ReturnType<typeof useConfirmationDetailsCard>;
