import { readPublicBookingProvider } from "@/screens/PublicHome/publicBookingStorage";

export default function ConfirmationDetailsCard() {
  const provider = readPublicBookingProvider();
  const service = provider?.services[0];
  const total = service ? Number(service.price) : 3500;
  const deposit = service?.depositAmount ? Number(service.depositAmount) : Math.round(total * 0.3);
  const item = (label: string, value: string) => (
    <div>
      <div style={{ fontSize: 11, fontWeight: 600, color: "var(--pt-gray-500)", textTransform: "uppercase", letterSpacing: ".5px", marginBottom: 4 }}>{label}</div>
      <div style={{ fontSize: 15, fontWeight: 600, color: "var(--pt-navy)" }}>{value}</div>
    </div>
  );

  return (
    <div className="pt-card">
      <div className="pt-grid-2" style={{ rowGap: 18 }}>
        {item("Servicio", service?.name ?? "Servicio")}
        {item("Profesional", "Cualquier disponible")}
        {item("Fecha y hora", "Mié 22 May · 14:30")}
        {item("Lugar", provider?.name ?? "Prestador")}
        {item("Total", `$${total.toLocaleString("es-AR", { minimumFractionDigits: 2 })}`)}
        {item("Seña", `$${deposit.toLocaleString("es-AR", { minimumFractionDigits: 2 })}`)}
      </div>
    </div>
  );
}
