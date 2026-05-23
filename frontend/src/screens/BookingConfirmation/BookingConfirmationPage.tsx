import { useState } from "react";
import { Link } from "react-router-dom";

import PublicShell from "@/components/PublicLayout/PublicShell";
import { readPublicBookingProvider } from "@/screens/PublicHome/publicBookingStorage";

import ConfirmationDetailsCard from "./components/ConfirmationDetailsCard";
import ConfirmationHeader from "./components/ConfirmationHeader";

export default function BookingConfirmationPage() {
  const [hoverBack, setHoverBack] = useState(false);
  const provider = readPublicBookingProvider();
  const backTo = provider?.slug ? `/p/${provider.slug}` : "/";
  return (
    <PublicShell authenticated userInitials="AG">
      <div className="pt-container">
        <div className="ta-confirmation-container" style={{ maxWidth: 520, margin: "0 auto", padding: "48px 0" }}>
          <ConfirmationHeader />
          <ConfirmationDetailsCard />
          <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 12 }}>
            <Link to="/mis-turnos" className="pt-btn pt-btn-primary pt-btn-lg" style={{ textAlign: "center", display: "block" }}>
              Ver mis turnos
            </Link>
            <Link to={backTo} className="pt-btn pt-btn-ghost pt-btn-lg"
              style={{ textAlign: "center", display: "block", color: "var(--pt-gray-600)", borderColor: "var(--pt-gray-200)", background: hoverBack ? "var(--pt-gray-100)" : "white" }}
              onMouseEnter={() => setHoverBack(true)}
              onMouseLeave={() => setHoverBack(false)}
            >
              Volver al inicio
            </Link>
          </div>
          <div style={{ textAlign: "center", fontSize: 12, color: "var(--pt-gray-400)", marginTop: 20, lineHeight: 1.6 }}>
            Podés cancelar tu turno hasta 24hs antes sin cargo.<br />
            Revisá tu email para más detalles.
          </div>
        </div>
      </div>
    </PublicShell>
  );
}
