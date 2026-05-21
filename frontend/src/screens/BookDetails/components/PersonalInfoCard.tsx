import { useState } from "react";

import { readPublicBookingDraft, savePublicBookingDraft } from "@/screens/PublicHome/publicBookingStorage";

function formatPhone(value: string): string {
  // Solo dígitos
  const digits = value.replace(/\D/g, "");
  if (digits.length <= 2) return digits;
  if (digits.length <= 6) return `${digits.slice(0, 2)} ${digits.slice(2)}`;
  return `${digits.slice(0, 2)} ${digits.slice(2, 6)}-${digits.slice(6, 10)}`;
}

export default function PersonalInfoCard() {
  const draft = readPublicBookingDraft();
  const [clientName, setClientName] = useState(draft.clientName ?? "");
  const [clientLastName, setClientLastName] = useState(draft.clientLastName ?? "");
  const [clientEmail, setClientEmail] = useState(draft.clientEmail ?? "");
  const [clientPhone, setClientPhone] = useState(draft.clientPhone ?? "");

  return (
    <div className="pt-card" style={{ marginBottom: 24 }}>
      <div style={{ fontSize: 15, fontWeight: 600, marginBottom: 16 }}>Información personal</div>

      <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 12 }}>
        <div className="pt-form-group">
          <label className="pt-form-label">Nombre *</label>
          <input
            type="text"
            className="pt-form-input"
            placeholder="Juan"
            value={clientName}
            onChange={(event) => {
              setClientName(event.target.value);
              savePublicBookingDraft({ clientName: event.target.value });
            }}
          />
        </div>
        <div className="pt-form-group">
          <label className="pt-form-label">Apellido *</label>
          <input
            type="text"
            className="pt-form-input"
            placeholder="Pérez"
            value={clientLastName}
            onChange={(event) => {
              setClientLastName(event.target.value);
              savePublicBookingDraft({ clientLastName: event.target.value });
            }}
          />
        </div>
      </div>

      <div className="pt-form-group">
        <label className="pt-form-label">Email *</label>
        <input
          type="email"
          className="pt-form-input"
          placeholder="cliente@mail.com"
          value={clientEmail}
          onChange={(event) => {
            setClientEmail(event.target.value);
            savePublicBookingDraft({ clientEmail: event.target.value });
          }}
        />
      </div>

      <div className="pt-form-group" style={{ marginBottom: 0 }}>
        <label className="pt-form-label">
          Teléfono <span style={{ fontWeight: 400, textTransform: "none", color: "var(--pt-gray-400)" }}>(opcional)</span>
        </label>
        <input
          type="tel"
          className="pt-form-input"
          placeholder="11 1234-5678"
          value={clientPhone}
          onChange={(event) => {
            const formatted = formatPhone(event.target.value);
            setClientPhone(formatted);
            savePublicBookingDraft({ clientPhone: formatted });
          }}
        />
      </div>
    </div>
  );
}
