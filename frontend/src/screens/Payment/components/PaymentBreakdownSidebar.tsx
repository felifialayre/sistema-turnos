interface PaymentBreakdownSidebarProps {
  method?: string;
}

export default function PaymentBreakdownSidebar({ method: _method }: PaymentBreakdownSidebarProps = {}) {
  return (
    <div className="pt-sidebar">
      <div style={{ fontSize: 15, fontWeight: 600, marginBottom: 16, color: "var(--pt-navy)" }}>Detalle del pago</div>
      <div
        style={{
          background: "var(--pt-teal-light)",
          borderRadius: "var(--pt-radius-sm)",
          padding: 14,
          marginBottom: 16,
          borderLeft: "3px solid var(--pt-teal)",
        }}
      >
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
  );
}
