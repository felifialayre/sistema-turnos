import { Link } from "react-router-dom";

import PublicShell from "@/components/PublicLayout/PublicShell";

import ConfirmationDetailsCard from "./components/ConfirmationDetailsCard";
import ConfirmationHeader from "./components/ConfirmationHeader";

export default function BookingConfirmationPage() {
  return (
    <PublicShell authenticated userInitials="AG">
      <div className="pt-container">
        <div style={{ maxWidth: 680, margin: "0 auto", padding: "48px 0" }}>
          <ConfirmationHeader />
          <ConfirmationDetailsCard />
          <div style={{ display: "flex", gap: 12, justifyContent: "center" }}>
            <Link to="/mis-turnos" className="pt-btn pt-btn-primary pt-btn-lg">Ver mis turnos</Link>
            <Link to="/" className="pt-btn pt-btn-ghost pt-btn-lg">Volver al inicio</Link>
          </div>
        </div>
      </div>
    </PublicShell>
  );
}
