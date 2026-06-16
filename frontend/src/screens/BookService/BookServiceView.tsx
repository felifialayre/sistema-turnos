import BookingSelectionSidebar from "@/components/PublicLayout/BookingSelectionSidebar";
import PublicShell from "@/components/PublicLayout/PublicShell";
import StepBar from "@/components/PublicLayout/StepBar";
import WizardHeader from "@/components/PublicLayout/WizardHeader";

import ServiceSelectList from "./components/ServiceSelectList";
import type { UseBookServicePageReturn } from "./hooks/useBookServicePage";

export default function BookServiceView({
  provider,
  services,
  selectedId,
  setSelectedId,
  service,
  backTo,
  onContinue,
}: UseBookServicePageReturn) {
  return (
    <PublicShell>
      <div className="pt-container">
        <WizardHeader
          backTo={backTo}
          breadcrumb={`${provider?.name ?? "Prestador"} › Reservar`}
          title="Nueva reserva"
        />
        <StepBar total={4} current={1} />
        <div className="pt-grid-wizard">
          <div>
            <h2 style={{ fontSize: 17, fontWeight: 600, marginBottom: 6 }}>Elegí un servicio</h2>
            <p className="pt-text-muted" style={{ marginBottom: 20 }}>Paso 1 de 4</p>
            <ServiceSelectList services={services} selectedId={selectedId} onSelect={setSelectedId} />
            <button
              onClick={onContinue}
              className="pt-btn pt-btn-primary pt-btn-lg"
              style={{ width: "100%", marginTop: 16 }}
              disabled={!service}
            >
              Continuar →
            </button>
          </div>
          <BookingSelectionSidebar
            selection={{ serviceName: service?.name, servicePrice: service?.price }}
            footerHint="Empleado, fecha y horario se eligen en los pasos siguientes."
          />
        </div>
      </div>
    </PublicShell>
  );
}
