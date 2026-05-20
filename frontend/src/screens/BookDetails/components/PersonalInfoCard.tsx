import { useState } from "react";

import { readPublicBookingDraft, savePublicBookingDraft } from "@/screens/PublicHome/publicBookingStorage";

export default function PersonalInfoCard() {
  const draft = readPublicBookingDraft();
  const [clientName, setClientName] = useState(draft.clientName ?? "");
  const [clientEmail, setClientEmail] = useState(draft.clientEmail ?? "");
  const [clientPhone, setClientPhone] = useState(draft.clientPhone ?? "");
  return (
    <div className="pt-card" style={{ marginBottom: 24 }}>
      <div style={{ fontSize: 15, fontWeight: 600, marginBottom: 16 }}>Información personal</div>
      <div className="pt-form-group">
        <label className="pt-form-label">Nombre *</label>
        <input
          type="text"
          className="pt-form-input"
          value={clientName}
          onChange={(event) => {
            setClientName(event.target.value);
            savePublicBookingDraft({ clientName: event.target.value });
          }}
        />
      </div>
      <div className="pt-form-group">
        <label className="pt-form-label">Email *</label>
        <input
          type="email"
          className="pt-form-input"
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
          placeholder="+54 11 xxxx xxxx"
          value={clientPhone}
          onChange={(event) => {
            setClientPhone(event.target.value);
            savePublicBookingDraft({ clientPhone: event.target.value });
          }}
        />
      </div>
    </div>
  );
}
