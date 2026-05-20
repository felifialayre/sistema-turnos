import { readPublicBookingProvider } from "@/screens/PublicHome/publicBookingStorage";

const fallback = {
  service: "Servicio",
  date: "Mar 13 mayo",
  time: "09:00 – 09:30",
  employee: "Cualquier disponible",
  provider: "Prestador",
  price: "$0",
  deposit: "$0",
};

export default function ReservationSummary() {
  const provider = readPublicBookingProvider();
  const service = provider?.services[0];
  const summary = [
    ["Servicio", service?.name ?? fallback.service],
    ["Fecha", fallback.date],
    ["Horario", fallback.time],
    ["Profesional", fallback.employee],
    ["Local", provider?.name ?? fallback.provider],
  ] as const;
  const price = service ? `$${service.price}` : fallback.price;
  const deposit = service?.depositAmount ? `$${service.depositAmount}` : fallback.deposit;
  return (
    <div className="pt-sidebar">
      <div style={{ fontSize: 15, fontWeight: 600, marginBottom: 16, color: "var(--pt-navy)" }}>Resumen de tu reserva</div>
      <div style={{ display: "flex", flexDirection: "column", gap: 10, marginBottom: 20 }}>
        {summary.map(([k, v]) => (
          <div key={k} style={{ display: "flex", justifyContent: "space-between", fontSize: 14 }}>
            <span style={{ color: "var(--pt-gray-500)" }}>{k}</span>
            <strong>{v}</strong>
          </div>
        ))}
      </div>
      <div style={{ borderTop: "1px solid var(--pt-gray-200)", paddingTop: 16 }}>
        <div style={{ display: "flex", justifyContent: "space-between", fontSize: 14, marginBottom: 6 }}>
          <span style={{ color: "var(--pt-gray-500)" }}>Total</span>
          <span>{price}</span>
        </div>
        <div style={{ display: "flex", justifyContent: "space-between", fontSize: 16, fontWeight: 700, color: "var(--pt-teal-dark)" }}>
          <span>Seña ahora</span>
          <span>{deposit}</span>
        </div>
        <div style={{ display: "flex", justifyContent: "space-between", fontSize: 13, color: "var(--pt-gray-400)", marginTop: 4 }}>
          <span>Al llegar</span>
          <span>
            {service ? `$${Number(service.price) - Number(service.depositAmount ?? 0)}` : "$0"}
          </span>
        </div>
      </div>
    </div>
  );
}
