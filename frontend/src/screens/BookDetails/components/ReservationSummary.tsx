import { readPublicBookingDraft, readPublicBookingProvider } from "@/screens/PublicHome/publicBookingStorage";

export default function ReservationSummary() {
  const provider = readPublicBookingProvider();
  const draft = readPublicBookingDraft();

  const service = provider?.services.find((s) => s.id === draft.serviceId)
    ?? provider?.services[0];

  const totalPrice = service ? Number(service.price) : 0;
  const depositAmount = service?.depositAmount
    ? Number(service.depositAmount)
    : service?.depositPercentage
      ? Math.round(totalPrice * Number(service.depositPercentage) / 100)
      : Math.round(totalPrice * 0.3);

  const summary = [
    ["Servicio", draft.serviceName ?? service?.name ?? "—"],
    ["Fecha", draft.dateLabel ?? draft.date ?? "—"],
    ["Horario", draft.time ?? "—"],
    ["Profesional", draft.employeeName ?? "Cualquier disponible"],
    ["Local", provider?.name ?? "—"],
  ] as const;

  return (
    <div className="pt-sidebar">
      <div style={{ fontSize: 15, fontWeight: 600, marginBottom: 16, color: "var(--pt-navy)" }}>Resumen de tu reserva</div>
      <div style={{ display: "flex", flexDirection: "column", gap: 10, marginBottom: 20 }}>
        {summary.map(([k, v]) => (
          <div key={k} style={{ display: "flex", justifyContent: "space-between", fontSize: 14 }}>
            <span style={{ color: "var(--pt-gray-500)" }}>{k}</span>
            <strong style={{ textAlign: "right", maxWidth: "60%" }}>{v}</strong>
          </div>
        ))}
      </div>
      <div style={{ borderTop: "1px solid var(--pt-gray-200)", paddingTop: 16 }}>
        <div style={{ display: "flex", justifyContent: "space-between", fontSize: 14, marginBottom: 6 }}>
          <span style={{ color: "var(--pt-gray-500)" }}>Total</span>
          <span>${totalPrice.toLocaleString("es-AR", { minimumFractionDigits: 2 })}</span>
        </div>
        {service?.depositRequired && (
          <>
            <div style={{ display: "flex", justifyContent: "space-between", fontSize: 16, fontWeight: 700, color: "var(--pt-teal-dark)" }}>
              <span>Seña ahora</span>
              <span>${depositAmount.toLocaleString("es-AR", { minimumFractionDigits: 2 })}</span>
            </div>
            <div style={{ display: "flex", justifyContent: "space-between", fontSize: 13, color: "var(--pt-gray-400)", marginTop: 4 }}>
              <span>Al llegar</span>
              <span>${(totalPrice - depositAmount).toLocaleString("es-AR", { minimumFractionDigits: 2 })}</span>
            </div>
          </>
        )}
      </div>
    </div>
  );
}
