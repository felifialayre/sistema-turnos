import { readPublicBookingDraft, readPublicBookingProvider } from "@/screens/PublicHome/publicBookingStorage";

function DetailItem({ label, value, accent }: { label: string; value: string; accent?: boolean }) {
  return (
    <div style={{ padding: "14px 0", borderBottom: "1px solid #f0f2f4" }}>
      <div style={{ fontSize: 10.5, fontWeight: 600, color: "#9ba3ac", textTransform: "uppercase", letterSpacing: ".6px", marginBottom: 5 }}>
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
  const deposit = service?.depositAmount
    ? Number(service.depositAmount)
    : service?.depositPercentage
      ? Math.round(total * Number(service.depositPercentage) / 100)
      : Math.round(total * 0.3);

  const pagoLabel = service?.depositRequired
    ? `Seña $${deposit.toLocaleString("es-AR", { minimumFractionDigits: 2 })}`
    : "Al llegar";

  return (
    <div style={{
      background: "white", borderRadius: 16,
      boxShadow: "0 8px 32px rgba(0,0,0,.1), 0 2px 8px rgba(0,0,0,.06)",
      overflow: "hidden", marginBottom: 20,
    }}>
      {/* Top bar dark */}
      <div style={{
        background: "linear-gradient(135deg, #1a3a4a 0%, #1f4a5f 100%)",
        padding: "20px 24px",
        display: "flex", alignItems: "center", justifyContent: "space-between",
      }}>
        <div>
          <div style={{ fontSize: 12, color: "rgba(255,255,255,.5)", textTransform: "uppercase", letterSpacing: ".8px", marginBottom: 4 }}>
            Servicio
          </div>
          <div style={{ fontSize: 22, fontWeight: 700, color: "white" }}>
            {draft.serviceName ?? service?.name ?? "—"}
          </div>
        </div>
        <div style={{
          display: "flex", alignItems: "center", gap: 6,
          background: "rgba(255,255,255,.12)", border: "1px solid rgba(255,255,255,.2)",
          borderRadius: 20, padding: "6px 14px",
          fontSize: 13, color: "rgba(255,255,255,.85)", fontWeight: 500,
        }}>
          <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
            <rect x="3" y="4" width="18" height="18" rx="2"/><line x1="16" y1="2" x2="16" y2="6"/><line x1="8" y1="2" x2="8" y2="6"/><line x1="3" y1="10" x2="21" y2="10"/>
          </svg>
          {draft.dateLabel && draft.time ? `${draft.dateLabel} · ${draft.time}` : draft.dateLabel ?? "—"}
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
            <DetailItem label="Pago" value={pagoLabel} accent />
          </div>
        </div>
      </div>

      {/* Total banner */}
      <div style={{
        margin: "8px 24px 24px",
        background: "#e1f5ee", borderRadius: 10,
        padding: "14px 20px",
        display: "flex", alignItems: "center", justifyContent: "space-between",
      }}>
        <span style={{ fontSize: 13, color: "#0f6e56", fontWeight: 500 }}>Total a pagar</span>
        <span style={{ fontSize: 20, fontWeight: 600, color: "#0f6e56" }}>
          ${total.toLocaleString("es-AR", { minimumFractionDigits: 2 })}
        </span>
      </div>
    </div>
  );
}