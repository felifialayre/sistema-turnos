// ... keep existing code (imports)
import PublicShell from "@/components/PublicLayout/PublicShell";
import WizardHeader from "@/components/PublicLayout/WizardHeader";
import StepBar from "@/components/PublicLayout/StepBar";
import PersonalInfoCard from "./components/PersonalInfoCard";
import PaymentOptionsCard from "./components/PaymentOptionsCard";
import ReservationSummary from "./components/ReservationSummary";

export default function BookDetailsPage() {
  return (
    <PublicShell authenticated>
      <div className="pt-container">
        <WizardHeader title="Confirmar reserva" subtitle="Revisá los datos y elegí cómo pagar" />
        <StepBar total={4} current={4} />
        <div className="pt-grid-wizard">
          <div style={{ display: "flex", flexDirection: "column", gap: 20 }}>
            <PersonalInfoCard />
            <PaymentOptionsCard />
          </div>
          <ReservationSummary />
        </div>
      </div>
    </PublicShell>
  );
}
