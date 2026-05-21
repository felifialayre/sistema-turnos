import { readPublicBookingDraft, readPublicBookingProvider } from "@/screens/PublicHome/publicBookingStorage";

export default function ConfirmationHeader() {
  const provider = readPublicBookingProvider();
  const draft = readPublicBookingDraft();

  return (
    <div style={{ textAlign: "center", marginBottom: 40 }}>
      <div
        style={{
          width: 80,
          height: 80,
          background: "var(--pt-success-light)",
          borderRadius: "50%",
          display: "flex",
          alignItems: "center",
          justifyContent: "center",
          margin: "0 auto 20px",
        }}
      >
        <svg width="40" height="40" viewBox="0 0 24 24" fill="none" stroke="#28a745" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round">
          <polyline points="20 6 9 17 4 12" />
        </svg>
      </div>
      <div style={{ fontSize: 32, fontWeight: 700, color: "var(--pt-navy)", marginBottom: 8 }}>¡Turno confirmado!</div>
      <div className="pt-text-muted">
        {draft.clientEmail
          ? <>Enviamos el resumen a <strong>{draft.clientEmail}</strong>{provider?.name ? ` y por Telegram para ${provider.name}` : ""}</>
          : <>Tu turno fue registrado{provider?.name ? ` en ${provider.name}` : ""}. ¡Te esperamos!</>
        }
      </div>
    </div>
  );
}
