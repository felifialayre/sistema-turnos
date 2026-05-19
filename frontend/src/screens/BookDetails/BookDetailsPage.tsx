import { useState } from "react";

import PublicShell from "@/components/PublicLayout/PublicShell";
import StepBar from "@/components/PublicLayout/StepBar";
import WizardHeader from "@/components/PublicLayout/WizardHeader";

import PaymentOptionsCard, { type PaymentMode } from "./components/PaymentOptionsCard";
import PersonalInfoCard from "./components/PersonalInfoCard";
import ReservationSummary from "./components/ReservationSummary";

export default function BookDetailsPage() {
  const [mode, setMode] = useState<PaymentMode>("deposit");

  return (
    <PublicShell>
      <div className="pt-container">
        <WizardHeader backTo="/reservar/horario" breadcrumb="Iramos Estética › Reservar" title="Tus datos y pago" />
        <StepBar total={4} current={4} />
        <div style={{ display: "grid", gridTemplateColumns: "1fr 380px", gap: 32 }}>
          <div>
            <p className="pt-text-muted" style={{ marginBottom: 24 }}>Paso 4 de 4 · Completá tus datos para confirmar</p>
            <PersonalInfoCard />
            <PaymentOptionsCard selected={mode} onSelect={setMode} />
          </div>
          <ReservationSummary />
        </div>
      </div>
    </PublicShell>
  );
}
