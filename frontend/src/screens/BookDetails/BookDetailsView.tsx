import PublicShell from "@/components/PublicLayout/PublicShell";
import StepBar from "@/components/PublicLayout/StepBar";
import WizardHeader from "@/components/PublicLayout/WizardHeader";

import PaymentOptionsCard from "./components/PaymentOptionsCard";
import PersonalInfoCard from "./components/PersonalInfoCard";
import ReservationSummary from "./components/ReservationSummary";
import type { UseBookDetailsPageReturn } from "./hooks/useBookDetailsPage";

export default function BookDetailsView({
  provider,
  draft,
  expired,
  isSubmitting,
  isDepositRequired,
  countdownLabel,
  navigate,
  handleContinue,
}: UseBookDetailsPageReturn) {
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
          title={isDepositRequired ? "Tus datos y pago" : "Tus datos y confirmación"}
        />
        <StepBar total={4} current={4} />

        {draft.holdExpiresAt && (
          <div className="alert alert-info py-2" role="status" style={{ fontSize: 13, marginBottom: 16 }}>
            ⏳ Tu horario queda reservado por <strong>{countdownLabel}</strong> mientras completás tus datos.
          </div>
        )}

        <div className="pt-grid-wizard">
          <div style={{ display: "flex", flexDirection: "column", gap: 20 }}>
            <p className="pt-text-muted" style={{ marginBottom: 4 }}>
              Paso 4 de 4 ·{" "}
              {isDepositRequired ? "Completá tus datos para continuar" : "Completá tus datos para confirmar"}
            </p>

            <PersonalInfoCard />

            <PaymentOptionsCard />

            <div style={{ display: "flex", justifyContent: "flex-end", marginTop: 4 }}>
              <button
                className="pt-btn pt-btn-primary pt-btn-lg"
                style={{ width: "100%" }}
                onClick={() => void handleContinue()}
                disabled={isSubmitting}
              >
                {isSubmitting
                  ? "Procesando reserva..."
                  : isDepositRequired
                    ? "Continuar al pago →"
                    : "Confirmar reserva ✓"}
              </button>
            </div>
          </div>
          <ReservationSummary />
        </div>
      </div>
    </PublicShell>
  );
}
