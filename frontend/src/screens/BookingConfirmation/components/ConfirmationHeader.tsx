import { readPublicBookingDraft, readPublicBookingProvider } from "@/screens/PublicHome/publicBookingStorage";

export default function ConfirmationHeader() {
  const provider = readPublicBookingProvider();
  const draft = readPublicBookingDraft();

  return (
    <div style={{ textAlign: "center", marginBottom: 32 }}>
      <div style={{ position: "relative", width: 88, height: 88, margin: "0 auto 20px" }}>
        <svg style={{ position: "absolute", inset: 0, animation: "ta-spin 8s linear infinite" }}
          viewBox="0 0 88 88" fill="none" xmlns="http://www.w3.org/2000/svg">
          <circle cx="44" cy="44" r="40" stroke="#2a9d8f" strokeWidth="2" strokeDasharray="6 6" opacity=".3" />
        </svg>
        <div style={{
          position: "absolute", inset: 8,
          background: "#e1f5ee", borderRadius: "50%",
          display: "flex", alignItems: "center", justifyContent: "center",
          animation: "ta-popIn .4s cubic-bezier(.34,1.56,.64,1) .1s both",
        }}>
          <svg width="32" height="32" viewBox="0 0 24 24" fill="none"
            stroke="#2a9d8f" strokeWidth="2.8" strokeLinecap="round" strokeLinejoin="round">
            <polyline points="20 6 9 17 4 12" />
          </svg>
        </div>
      </div>

      <style>{`
        @keyframes ta-spin { to { transform: rotate(360deg); } }
        @keyframes ta-popIn { from { transform: scale(0); } to { transform: scale(1); } }
        @keyframes ta-fadeUp { from { opacity: 0; transform: translateY(20px); } to { opacity: 1; transform: translateY(0); } }
        .ta-confirmation-container { animation: ta-fadeUp .45s ease both; }
      `}</style>

      <div style={{ fontSize: 30, fontWeight: 700, letterSpacing: "-.5px", color: "var(--pt-navy)", marginBottom: 10 }}>
        ¡Turno confirmado!
      </div>
      <div style={{ fontSize: 14, color: "var(--pt-gray-600)", lineHeight: 1.6 }}>
        {draft.clientEmail
          ? <>Enviamos el resumen a <strong style={{ color: "var(--pt-navy)" }}>{draft.clientEmail}</strong>
              {provider?.name ? <> y por Telegram para <strong style={{ color: "var(--pt-navy)" }}>{provider.name}</strong></> : ""}</>
          : <>Tu turno fue registrado{provider?.name ? ` en ${provider.name}` : ""}. ¡Te esperamos!</>
        }
      </div>
    </div>
  );
}
