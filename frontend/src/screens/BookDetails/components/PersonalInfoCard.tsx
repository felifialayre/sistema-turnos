import { useEffect, useState } from "react";

import { savePublicBookingDraft } from "@/screens/PublicHome/publicBookingStorage";
import { useClientAuth } from "@/models/auth/AuthContext";

function formatPhone(value: string): string {
  const digits = value.replace(/\D/g, "");
  if (digits.length <= 2) return digits;
  if (digits.length <= 6) return `${digits.slice(0, 2)} ${digits.slice(2)}`;
  return `${digits.slice(0, 2)} ${digits.slice(2, 6)}-${digits.slice(6, 10)}`;
}

export default function PersonalInfoCard() {
  const { user: clientUser } = useClientAuth();

  const nombre = clientUser?.nombre?.split(" ")[0] ?? "";
  const apellido = clientUser?.nombre?.split(" ").slice(1).join(" ") ?? "";
  const email = clientUser?.username ?? "";
  const isClientLoggedIn = Boolean(clientUser);

  const [clientName, setClientName] = useState(nombre);
  const [clientLastName, setClientLastName] = useState(apellido);
  const [clientEmail, setClientEmail] = useState(email);
  const [clientPhone, setClientPhone] = useState("");

  useEffect(() => {
    savePublicBookingDraft({ clientName: nombre, clientLastName: apellido, clientEmail: email, clientPhone: "" });
  }, [nombre, apellido, email]);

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
          disabled={isClientLoggedIn}
          readOnly={isClientLoggedIn}
          style={
            isClientLoggedIn
              ? {
                  background: "var(--pt-gray-100)",
                  color: "var(--pt-gray-500)",
                  borderColor: "var(--pt-gray-200)",
                  cursor: "not-allowed",
                }
              : undefined
          }
          onChange={(event) => {
            if (isClientLoggedIn) return;
            setClientEmail(event.target.value);
            savePublicBookingDraft({ clientEmail: event.target.value });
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
