import {
  readPublicBookingDraft,
  readPublicBookingProvider,
} from "@/screens/PublicHome/publicBookingStorage";

export default function PaymentBreakdownSidebar() {
  const provider = readPublicBookingProvider();
  const draft = readPublicBookingDraft();

  const service =
    provider?.services.find((s) => s.id === draft.serviceId) ??
    provider?.services[0];

  const providerName = provider?.name ?? "—";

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

  const amountToPay = service?.depositRequired ? depositAmount : totalPrice;

  // Build time range label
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

  const dateLabel = draft.dateLabel ?? draft.date ?? "—";
  const employeeLabel = draft.employeeName
    ? `${draft.employeeName} · ${providerName}`
    : providerName;

  return (
    <div className="pt-sidebar">
      <div style={{ fontSize: 15, fontWeight: 600, marginBottom: 16, color: "var(--pt-navy)" }}
      > Detalle del pago
      </div>

      <div
        style={{ background: "var(--pt-teal-light)", borderRadius: "var(--pt-radius-sm)", padding: 14, marginBottom: 16, 
          borderLeft: "3px solid var(--pt-teal)" }} >
        <div
          style={{ fontWeight: 700, color: "var(--pt-teal-dark)", marginBottom: 4 }}
        >
          {draft.serviceName ?? service?.name ?? "Servicio"}
        </div>
        <div style={{ fontSize: 13, color: "var(--pt-gray-600)" }}>
          {dateLabel} · {timeLabel}
        </div>
        <div style={{ fontSize: 13, color: "var(--pt-gray-600)" }}>
          {employeeLabel}
        </div>
      </div>

      <div style={{ display: "flex", flexDirection: "column", gap: 8, marginBottom: 16 }} >
        <div style={{ display: "flex", justifyContent: "space-between", fontSize: 14}} >
          <span style={{ color: "var(--pt-gray-500)" }}>Total del servicio</span>
          <span>${totalPrice.toLocaleString("es-AR")}</span>
        </div>
        {service?.depositRequired && (
          <div
            style={{
              display: "flex",
              justifyContent: "space-between",
              fontSize: 14,
            }}
          >
            <span style={{ color: "var(--pt-gray-500)" }}>
              Seña ({depositPct}%)
            </span>
            <span>${depositAmount.toLocaleString("es-AR")}</span>
          </div>
        )}
      </div>

      {/* Total */}
      <div
        style={{ borderTop: "1px solid var(--pt-gray-200)", paddingTop: 12 }}
      >
        <div
          style={{ display: "flex", justifyContent: "space-between", fontSize: 18, fontWeight: 700, color: "var(--pt-teal-dark)" }}
        >
          <span>Total a pagar ahora</span>
          <span>${amountToPay.toLocaleString("es-AR")}</span>
        </div>
        {service?.depositRequired && (
          <div
            style={{ fontSize: 12, color: "var(--pt-gray-400)", marginTop: 4 }}
          >
            Restante al llegar: $
            {(totalPrice - depositAmount).toLocaleString("es-AR")}
          </div>
        )}
      </div>
    </div>
  );
}
