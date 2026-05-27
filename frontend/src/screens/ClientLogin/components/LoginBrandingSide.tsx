import { readPublicBookingProvider } from "@/screens/PublicHome/publicBookingStorage";

const items = [
  { icon: "📅", text: "Reservás en segundos, sin llamar" },
  { icon: "🔔", text: "Confirmación por Telegram y email" },
  { icon: "✏️", text: "Cancelá hasta 24hs antes sin cargo" },
];

export default function LoginBrandingSide() {
  const provider = readPublicBookingProvider();

  return (
    <>
      <div style={{ fontSize: 13, color: "rgba(255,255,255,0.5)", textTransform: "uppercase", letterSpacing: 1, marginBottom: 12 }}>
        Reservando en
      </div>
      <div style={{ fontSize: 28, fontWeight: 700, marginBottom: 8 }}>
        {provider?.name ?? "TurnosApp"}
      </div>
      <div style={{ fontSize: 15, color: "rgba(255,255,255,0.65)", marginBottom: 40 }}>
        {provider?.rubro ?? ""}
      </div>
      <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>
        {items.map((it) => (
          <div key={it.text} style={{ display: "flex", alignItems: "center", gap: 12 }}>
            <div style={{
              width: 36, height: 36,
              background: "rgba(255,255,255,0.1)",
              borderRadius: "50%",
              display: "flex", alignItems: "center", justifyContent: "center",
              fontSize: 16,
            }}>
              {it.icon}
            </div>
            <div style={{ fontSize: 14, color: "rgba(255,255,255,0.8)" }}>{it.text}</div>
          </div>
        ))}
      </div>
    </>
  );
}
