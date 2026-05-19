import { useState } from "react";
import { useNavigate } from "react-router-dom";

import PublicShell from "@/components/PublicLayout/PublicShell";
import WizardHeader from "@/components/PublicLayout/WizardHeader";

import PaymentBreakdownSidebar from "./components/PaymentBreakdownSidebar";
import PaymentMethodList, { type PaymentMethod } from "./components/PaymentMethodList";
import ReservationTimerBadge from "./components/ReservationTimerBadge";

export default function PaymentPage() {
  const [method, setMethod] = useState<PaymentMethod>("mp");
  const navigate = useNavigate();

  return (
    <PublicShell>
      <div className="pt-container">
        <div style={{ marginBottom: 28, display: "flex", alignItems: "center", justifyContent: "space-between" }}>
          <WizardHeader backTo="/reservar/datos" breadcrumb="Iramos Estética › Pago" title="Completá el pago" />
          <ReservationTimerBadge remaining="09:42" />
        </div>
        <div style={{ display: "grid", gridTemplateColumns: "1fr 380px", gap: 32 }}>
          <div>
            <div className="pt-card" style={{ marginBottom: 20 }}>
              <div style={{ fontSize: 15, fontWeight: 600, marginBottom: 16 }}>Elegí cómo pagar</div>
              <PaymentMethodList selected={method} onSelect={setMethod} />
              <div style={{ borderTop: "1px solid var(--pt-gray-200)", paddingTop: 20, marginTop: 10 }}>
                <button className="pt-btn-mp" onClick={() => navigate("/reserva-confirmada")}>
                  Pagar $1.050 con Mercado Pago →
                </button>
                <div style={{ display: "flex", alignItems: "center", justifyContent: "center", gap: 8, marginTop: 12 }}>
                  <div style={{ fontSize: 12, color: "var(--pt-gray-400)" }}>
                    🔒 Pago seguro. TurnosApp no almacena datos de tu tarjeta.
                  </div>
                </div>
              </div>
            </div>
            <div
              style={{
                background: "var(--pt-warning-light)",
                borderRadius: "var(--pt-radius)",
                padding: 16,
                borderLeft: "3px solid var(--pt-warning)",
              }}
            >
              <div style={{ fontSize: 13, fontWeight: 600, color: "#856404", marginBottom: 4 }}>
                ¿Qué pasa si no pagás a tiempo?
              </div>
              <div style={{ fontSize: 13, color: "var(--pt-gray-600)" }}>
                Si el contador llega a cero, tu reserva temporal se libera y el slot queda disponible para otros clientes.
                Podés volver a intentar desde el inicio.
              </div>
            </div>
          </div>
          <PaymentBreakdownSidebar />
        </div>
      </div>
    </PublicShell>
  );
}
