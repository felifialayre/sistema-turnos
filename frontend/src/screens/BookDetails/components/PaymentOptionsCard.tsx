import { useState } from "react";
import { Link } from "react-router-dom";

export type PaymentMode = "deposit" | "full" | "onsite";

interface PaymentOptionsCardProps {
  selected: PaymentMode;
  onSelect: (mode: PaymentMode) => void;
}

const OPTIONS: { id: PaymentMode; title: string; desc: string }[] = [
  { id: "deposit", title: "Pagar seña ahora — $1.050", desc: "30% del total. El resto ($2.450) lo pagás al llegar." },
  { id: "full", title: "Pagar total ahora — $3.500", desc: "Pago completo por adelantado, sin cargo al llegar." },
  { id: "onsite", title: "Pagar al llegar", desc: "Sin pago previo. Efectivo o digital al momento del turno." },
];

export default function PaymentOptionsCard({ selected: _selected, onSelect: _onSelect }: Partial<PaymentOptionsCardProps> = {}) {
  const [internalSelected, setInternalSelected] = useState<PaymentMode>(_selected ?? "deposit");
  const selected = _selected ?? internalSelected;
  const onSelect = _onSelect ?? setInternalSelected;
  return (
    <div className="pt-card">
      <div style={{ fontSize: 15, fontWeight: 600, marginBottom: 16 }}>Método de pago</div>
      {OPTIONS.map((opt) => {
        const isSel = opt.id === selected;
        return (
          <div
            key={opt.id}
            onClick={() => onSelect(opt.id)}
            style={{
              display: "flex",
              alignItems: "flex-start",
              gap: 14,
              padding: 16,
              border: `1.5px solid ${isSel ? "var(--pt-teal)" : "var(--pt-gray-200)"}`,
              background: isSel ? "var(--pt-teal-light)" : "white",
              borderRadius: "var(--pt-radius-sm)",
              cursor: "pointer",
              marginBottom: 10,
            }}
          >
            <input type="radio" name="payment" checked={isSel} readOnly style={{ accentColor: "var(--pt-teal)", marginTop: 2 }} />
            <div>
              <div style={{ fontWeight: 600, fontSize: 14 }}>{opt.title}</div>
              <div className="pt-text-muted" style={{ fontSize: 13, marginTop: 2 }}>{opt.desc}</div>
            </div>
          </div>
        );
      })}
      <Link to="/pago" className="pt-btn pt-btn-primary pt-btn-full pt-btn-lg" style={{ marginTop: 8 }}>
        {selected === "onsite" ? "Confirmar reserva →" : "Confirmar y pagar →"}
      </Link>
    </div>
  );
}
