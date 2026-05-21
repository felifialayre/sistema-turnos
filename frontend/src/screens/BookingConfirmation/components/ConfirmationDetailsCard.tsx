import { readPublicBookingDraft, readPublicBookingProvider } from "@/screens/PublicHome/publicBookingStorage";

export default function ConfirmationDetailsCard() {
  const provider = readPublicBookingProvider();
  const draft = readPublicBookingDraft();

  const service = provider?.services.find((s) => s.id === draft.serviceId) ?? provider?.services[0];
  const total = service ? Number(service.price) : 0;
  const deposit = service?.depositAmount
    ? Number(service.depositAmount)
    : service?.depositPercentage
      ? Math.round(total * Number(service.depositPercentage) / 100)
      : Math.round(total * 0.3);

  const item = (label: string, value: string) => (
    <div>
      <div style={{ fontSize: 11, fontWeight: 600, color: "var(--pt-gray-500)", textTransform: "uppercase", letterSpacing: ".5px", marginBottom: 4 }}>{label}</div>
      <div style={{ fontSize: 15, fontWeight: 600, color: "var(--pt-navy)" }}>{value}</div>
    </div>
  );

  return (
    <div className="pt-card">
      <div className="pt-grid-2" style={{ rowGap: 18 }}>
        {item("Servicio", draft.serviceName ?? service?.name ?? "—")}
        {item("Profesional", draft.employeeName ?? "Cualquier disponible")}
        {item("Fecha y hora", draft.dateLabel && draft.time ? `${draft.dateLabel} · ${draft.time}` : draft.dateLabel ?? "—")}
        {item("Lugar", provider?.name ?? "—")}
        {item("Total", `$${total.toLocaleString("es-AR", { minimumFractionDigits: 2 })}`)}
        {service?.depositRequired
          ? item("Seña", `$${deposit.toLocaleString("es-AR", { minimumFractionDigits: 2 })}`)
          : item("Pago", "Al llegar")
        }
      </div>
    </div>
  );
}
