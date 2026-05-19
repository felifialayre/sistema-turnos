import { useState } from "react";
import { Link } from "react-router-dom";

import PublicShell from "@/components/PublicLayout/PublicShell";

type PaymentMethod = "mp" | "transfer";

export default function PaymentPage() {
  const [method, setMethod] = useState<PaymentMethod>("mp");

  return (
    <PublicShell authenticated>
      <div className="pt-container">

        {/* Header con timer a la derecha — igual al HTML */}
        <div style={{ marginBottom: 28, display: "flex", alignItems: "center", justifyContent: "space-between", flexWrap: "wrap", gap: 12 }}>
          <div style={{ display: "flex", alignItems: "center", gap: 12 }}>
            <Link to="/reservar/datos" className="pt-btn pt-btn-ghost pt-btn-sm">← Atrás</Link>
            <div>
              <div style={{ fontSize: 13, color: "var(--pt-gray-400)" }}>Iramos Estética › Pago</div>
              <h1 style={{ fontSize: 24, fontWeight: 700, color: "var(--pt-navy)", margin: 0 }}>Completá el pago</h1>
            </div>
          </div>
          <span className="pt-badge pt-badge-warning" style={{ fontSize: 14, padding: "8px 16px" }}>
            ⏱ Tu turno está reservado por <strong style={{ marginLeft: 4 }}>09:42</strong>
          </span>
        </div>

        {/* Layout dos columnas */}
        <div className="pt-grid-wizard">

          {/* Columna izquierda */}
          <div>
            {/* Card de métodos de pago */}
            <div className="pt-card" style={{ marginBottom: 20 }}>
              <div style={{ fontSize: 15, fontWeight: 600, marginBottom: 16 }}>Elegí cómo pagar</div>

              {/* Mercado Pago */}
              <div
                onClick={() => setMethod("mp")}
                style={{
                  display: "flex", alignItems: "flex-start", gap: 14, padding: 16,
                  border: `1.5px solid ${method === "mp" ? "var(--pt-mp-blue)" : "var(--pt-gray-200)"}`,
                  background: method === "mp" ? "#f0f9ff" : "white",
                  borderRadius: "var(--pt-radius-sm)", cursor: "pointer", marginBottom: 10,
                }}
              >
                <input type="radio" name="metodo" checked={method === "mp"} readOnly style={{ accentColor: "var(--pt-mp-blue)", marginTop: 2 }} />
                <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
                  <div style={{ background: "var(--pt-mp-blue)", color: "white", fontSize: 12, fontWeight: 700, padding: "4px 10px", borderRadius: 6, whiteSpace: "nowrap" }}>
                    Mercado Pago
                  </div>
                  <div>
                    <div style={{ fontWeight: 600, fontSize: 14 }}>Mercado Pago</div>
                    <div className="pt-text-muted" style={{ fontSize: 13 }}>Tarjeta de crédito/débito, dinero en cuenta, cuotas</div>
                  </div>
                </div>
              </div>

              {/* Transferencia */}
              <div
                onClick={() => setMethod("transfer")}
                style={{
                  display: "flex", alignItems: "flex-start", gap: 14, padding: 16,
                  border: `1.5px solid ${method === "transfer" ? "var(--pt-teal)" : "var(--pt-gray-200)"}`,
                  background: method === "transfer" ? "var(--pt-teal-light)" : "white",
                  borderRadius: "var(--pt-radius-sm)", cursor: "pointer", marginBottom: 10,
                }}
              >
                <input type="radio" name="metodo" checked={method === "transfer"} readOnly style={{ accentColor: "var(--pt-teal)", marginTop: 2 }} />
                <div>
                  <div style={{ fontWeight: 600, fontSize: 14 }}>Transferencia bancaria</div>
                  <div className="pt-text-muted" style={{ fontSize: 13 }}>
                    Alias: <code>iramos.estetica</code> · Una vez acreditada, confirmamos tu turno
                  </div>
                </div>
              </div>

              {/* Botón pagar */}
              <div style={{ borderTop: "1px solid var(--pt-gray-200)", paddingTop: 20, marginTop: 10 }}>
                <button className="pt-btn-mp">Pagar $1.050 con Mercado Pago →</button>
                <div style={{ display: "flex", alignItems: "center", justifyContent: "center", marginTop: 12 }}>
                  <div style={{ fontSize: 12, color: "var(--pt-gray-400)" }}>🔒 Pago seguro. TurnosApp no almacena datos de tu tarjeta.</div>
                </div>
              </div>
            </div>

            {/* Aviso amarillo */}
            <div style={{ background: "var(--pt-warning-light)", borderRadius: "var(--pt-radius)", padding: 16, borderLeft: "3px solid var(--pt-warning)" }}>
              <div style={{ fontSize: 13, fontWeight: 600, color: "#856404", marginBottom: 4 }}>¿Qué pasa si no pagás a tiempo?</div>
              <div style={{ fontSize: 13, color: "var(--pt-gray-600)" }}>
                Si el contador llega a cero, tu reserva temporal se libera y el slot queda disponible para otros clientes. Podés volver a intentar desde el inicio.
              </div>
            </div>
          </div>

          {/* Sidebar derecha — Detalle del pago */}
          <div className="pt-sidebar">
            <div style={{ fontSize: 15, fontWeight: 600, marginBottom: 16, color: "var(--pt-navy)" }}>Detalle del pago</div>
            <div style={{ background: "var(--pt-teal-light)", borderRadius: "var(--pt-radius-sm)", padding: 14, marginBottom: 16, borderLeft: "3px solid var(--pt-teal)" }}>
              <div style={{ fontWeight: 700, color: "var(--pt-teal-dark)", marginBottom: 4 }}>Corte de pelo</div>
              <div style={{ fontSize: 13, color: "var(--pt-gray-600)" }}>Martes 13 mayo · 09:00 – 09:30</div>
              <div style={{ fontSize: 13, color: "var(--pt-gray-600)" }}>Carla López · Iramos Estética</div>
            </div>
            <div style={{ display: "flex", flexDirection: "column", gap: 8, marginBottom: 16 }}>
              <div style={{ display: "flex", justifyContent: "space-between", fontSize: 14 }}>
                <span style={{ color: "var(--pt-gray-500)" }}>Total del servicio</span><span>$3.500</span>
              </div>
              <div style={{ display: "flex", justifyContent: "space-between", fontSize: 14 }}>
                <span style={{ color: "var(--pt-gray-500)" }}>Seña (30%)</span><span>$1.050</span>
              </div>
            </div>
            <div style={{ borderTop: "1px solid var(--pt-gray-200)", paddingTop: 12 }}>
              <div style={{ display: "flex", justifyContent: "space-between", fontSize: 18, fontWeight: 700, color: "var(--pt-teal-dark)" }}>
                <span>Total a pagar ahora</span><span>$1.050</span>
              </div>
              <div style={{ fontSize: 12, color: "var(--pt-gray-400)", marginTop: 4 }}>Restante al llegar: $2.450</div>
            </div>
          </div>

        </div>
      </div>
    </PublicShell>
  );
}
