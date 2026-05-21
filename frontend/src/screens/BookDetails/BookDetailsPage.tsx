import PublicShell from "@/components/PublicLayout/PublicShell";
import WizardHeader from "@/components/PublicLayout/WizardHeader";
import StepBar from "@/components/PublicLayout/StepBar";
import PersonalInfoCard from "./components/PersonalInfoCard";
import PaymentOptionsCard from "./components/PaymentOptionsCard";
import ReservationSummary from "./components/ReservationSummary";
import { readPublicBookingProvider } from "@/screens/PublicHome/publicBookingStorage";

export default function BookDetailsPage() {
  const provider = readPublicBookingProvider();

  return (
    <PublicShell authenticated>
      <div className="pt-container">
        <WizardHeader
          backTo="/reservar/horario"
          breadcrumb={`${provider?.name ?? "Prestador"} › Reservar`}
          title="Tus datos y pago"
        />
        <StepBar total={4} current={4} />
        <div className="pt-grid-wizard">
          <div style={{ display: "flex", flexDirection: "column", gap: 20 }}>
            <p className="pt-text-muted" style={{ marginBottom: 4 }}>
              Paso 4 de 4 · Completá tus datos para confirmar
            </p>
            <PersonalInfoCard />
            <PaymentOptionsCard />
          </div>
          <ReservationSummary />
        </div>
      </div>
    </PublicShell>
  );
}
