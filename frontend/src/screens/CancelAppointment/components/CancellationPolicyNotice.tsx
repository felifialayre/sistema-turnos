import { type Appointment } from "@/services/appointmentsApi";

function formatARS(value: string | null | undefined): string {
  if (value == null || value === "") return "$0";
  const num = Number(value);
  if (Number.isNaN(num)) return `$${value}`;
  return `$${num.toLocaleString("es-AR", { minimumFractionDigits: 2 })}`;
}

export default function CancellationPolicyNotice({ appointment }: { appointment: Appointment }) {
  const pagoNada = !appointment.paymentStatus || appointment.paymentStatus === "NONE";
  if (pagoNada) {
    // Si no pagó nada, no hay reembolso ni mensaje de política.
    return null;
  }

  const preview = appointment.previewRefundAmount;
  const refundNum = preview != null ? Number(preview) : 0;
  const paidNum = Number(appointment.amountPaid ?? "0");
  const losesAll = refundNum === 0;
  const losesPart = refundNum > 0 && refundNum < paidNum;
  const refundsAll = refundNum >= paidNum && paidNum > 0;

  // Colores según severidad
  const isPositive = refundsAll;
  const isWarning = losesPart;
  const isDanger = losesAll;

  const bg = isPositive 
    ? "var(--pt-success-light, #d1fae5)" 
    : isWarning 
      ? "var(--pt-warning-light, #fef3c7)" 
      : "var(--pt-danger-light, #fee2e2)";

  const borderColor = isPositive 
    ? "var(--pt-success, #10b981)" 
    : isWarning 
      ? "var(--pt-warning, #f59e0b)" 
      : isDanger 
        ? "var(--pt-danger, #ef4444)" 
        : "var(--pt-gray-300)";

  const titleColor = isPositive 
    ? "#065f46" 
    : isWarning 
      ? "#92400e" 
      : isDanger 
        ? "#991b1b" 
        : "#374151";

  const title = isPositive
    ? "Reembolso completo"
    : isWarning
      ? "Reembolso parcial"
      : "Sin reembolso";

  let message: React.ReactNode;
  if (isPositive) {
    message = (
      <>Pagaste <strong>{formatARS(appointment.amountPaid)}</strong>. Cancelás dentro del plazo, te reembolsamos <strong>todo</strong>.</>
    );
  } else if (isWarning) {
    const lost = (paidNum - refundNum).toFixed(2);
    message = (
      <>Pagaste <strong>{formatARS(appointment.amountPaid)}</strong>. Te reembolsamos <strong>{formatARS(preview)}</strong>. El prestador se queda con <strong>{formatARS(lost)}</strong> (seña) por cancelar fuera del plazo de reembolso completo.</>
    );
  } else {
    // losesAll / isDanger
    if (appointment.paymentStatus === "DEPOSIT_PAID" && appointment.depositRefundable === false) {
      message = (
        <>La seña de <strong>{formatARS(appointment.amountPaid)}</strong> no es reembolsable según la política del servicio.</>
      );
    } else {
      message = (
        <>Pagaste <strong>{formatARS(appointment.amountPaid)}</strong>. Ya pasó el plazo de cancelación con reembolso — no hay devolución.</>
      );
    }
  }

  return (
    <div style={{
      background: bg, borderRadius: "var(--pt-radius)", padding: 16,
      textAlign: "left", marginBottom: 24, borderLeft: `3px solid ${borderColor}`,
    }}>
      <div style={{ fontSize: 13, fontWeight: 600, color: titleColor, marginBottom: 4 }}>
        {title}
      </div>
      <div style={{ fontSize: 13, color: "var(--pt-gray-700, #374151)" }}>
        {message}
      </div>
    </div>
  );
}