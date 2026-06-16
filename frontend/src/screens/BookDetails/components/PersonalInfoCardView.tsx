import { savePublicBookingDraft } from "@/screens/PublicHome/publicBookingStorage";

import { formatPhone, type UsePersonalInfoCardReturn } from "./hooks/usePersonalInfoCard";

export default function PersonalInfoCardView({
  clientName, setClientName,
  clientLastName, setClientLastName,
  clientEmail, setClientEmail,
  clientPhone, setClientPhone,
  isClientLoggedIn,
}: UsePersonalInfoCardReturn) {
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
            onChange={(e) => { setClientName(e.target.value); savePublicBookingDraft({ clientName: e.target.value }); }}
          />
        </div>
        <div className="pt-form-group">
          <label className="pt-form-label">Apellido *</label>
          <input
            type="text"
            className="pt-form-input"
            placeholder="Pérez"
            value={clientLastName}
            onChange={(e) => { setClientLastName(e.target.value); savePublicBookingDraft({ clientLastName: e.target.value }); }}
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
          disabled={isClientLoggedIn}
          readOnly={isClientLoggedIn}
          style={isClientLoggedIn ? { background: "var(--pt-gray-100)", color: "var(--pt-gray-500)", borderColor: "var(--pt-gray-200)", cursor: "not-allowed" } : undefined}
          onChange={(e) => {
            if (isClientLoggedIn) return;
            setClientEmail(e.target.value);
            savePublicBookingDraft({ clientEmail: e.target.value });
          }}
        />
        {isClientLoggedIn && (
          <div className="pt-text-muted" style={{ fontSize: 12, marginTop: 4 }}>
            Usamos el email de tu cuenta para que el turno aparezca en Mis turnos.
          </div>
        )}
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
          onChange={(e) => {
            const formatted = formatPhone(e.target.value);
            setClientPhone(formatted);
            savePublicBookingDraft({ clientPhone: formatted });
          }}
        />
      </div>
    </div>
  );
}
