import { useCallback, useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";

import PublicShell from "@/components/PublicLayout/PublicShell";
import WizardHeader from "@/components/PublicLayout/WizardHeader";
import StepBar from "@/components/PublicLayout/StepBar";
import PersonalInfoCard from "./components/PersonalInfoCard";
import PaymentOptionsCard from "./components/PaymentOptionsCard";
import ReservationSummary from "./components/ReservationSummary";
import {
  clearPublicBookingHold,
  readPublicBookingDraft,
  readPublicBookingProvider,
} from "@/screens/PublicHome/publicBookingStorage";
import { publicBookingApi } from "@/services/publicBookingApi";
import { formatCountdown, useSlotHoldCountdown } from "./hooks/useSlotHoldCountdown";

export default function BookDetailsPage() {
  const navigate = useNavigate();
  const provider = readPublicBookingProvider();
  const draft = readPublicBookingDraft();

  const [expired, setExpired] = useState(false);

  const handleExpire = useCallback(() => {
    clearPublicBookingHold();
    setExpired(true);
  }, []);

  const remaining = useSlotHoldCountdown(draft.holdExpiresAt, handleExpire);

  useEffect(() => {
    if (!expired && (!draft.holdToken || !draft.holdExpiresAt)) {
      navigate("/reservar/horario", { replace: true });
    }
  }, [expired, draft.holdToken, draft.holdExpiresAt, navigate]);

  useEffect(() => {
    if (!provider?.slug || !draft.holdToken) return;
    publicBookingApi.getHold(provider.slug, draft.holdToken).catch(() => handleExpire());
  }, [provider?.slug, draft.holdToken, handleExpire]);

  if (expired) {
    return (
      <PublicShell authenticated>
        <div className="pt-container">
          <div className="pt-card" style={{ maxWidth: 520, margin: "48px auto", textAlign: "center" }}>
            <div style={{ fontSize: 18, fontWeight: 700, marginBottom: 8 }}>Tu reserva temporal venció</div>
            <p className="pt-text-muted" style={{ marginBottom: 20 }}>
              El horario se liberó porque pasó el tiempo de reserva. Elegí otro horario para continuar.
            </p>
            <button
              type="button"
              className="pt-btn pt-btn-primary pt-btn-lg"
              onClick={() => navigate("/reservar/horario", { replace: true })}
            >
              Elegí otro horario
            </button>
          </div>
        </div>
      </PublicShell>
    );
  }

  return (
    <PublicShell authenticated>
      <div className="pt-container">
        <WizardHeader
          backTo="/reservar/horario"
          breadcrumb={`${provider?.name ?? "Prestador"} › Reservar`}
          title="Tus datos y pago"
        />
        <StepBar total={4} current={4} />

        {draft.holdExpiresAt && (
          <div className="alert alert-info py-2" role="status" style={{ fontSize: 13, marginBottom: 16 }}>
            ⏳ Tu horario queda reservado por <strong>{formatCountdown(remaining)}</strong> mientras completás tus datos.
          </div>
        )}

        <div className="pt-grid-wizard">
          <div style={{ display: "flex", flexDirection: "column", gap: 20 }}>
            <p className="pt-text-muted" style={{ marginBottom: 4 }}>
              Paso 4 de 4 · Completá tus datos para confirmar
            </p>
            <PersonalInfoCard />
            <PaymentOptionsCard />
            
            <div style={{ display: "flex", justifyContent: "flex-end", marginTop: 4 }}>
              <button 
                className="pt-btn pt-btn-primary pt-btn-lg" 
                style={{ width: "100%" }}
                onClick={() => navigate("/pago")}
              >
                Continuar al pago →
              </button>
            </div>
          </div>
          <ReservationSummary />
        </div>
      </div>
    </PublicShell>
  );
}
