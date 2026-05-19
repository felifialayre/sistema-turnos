import { useState } from "react";
import { Link } from "react-router-dom";

import BookingSelectionSidebar from "@/components/PublicLayout/BookingSelectionSidebar";
import PublicShell from "@/components/PublicLayout/PublicShell";
import StepBar from "@/components/PublicLayout/StepBar";
import WizardHeader from "@/components/PublicLayout/WizardHeader";
import { MOCK_SERVICES } from "@/screens/PublicHome/publicMockData";

import ServiceSelectList from "./components/ServiceSelectList";

export default function BookServicePage() {
  const [selectedId, setSelectedId] = useState("corte");
  const service = MOCK_SERVICES.find((s) => s.id === selectedId);

  return (
    <PublicShell>
      <div className="pt-container">
        <WizardHeader breadcrumb="Iramos Estética › Reservar" title="Nueva reserva" />
        <StepBar total={4} current={1} />
        <div className="pt-grid-wizard">
          <div>
            <h2 style={{ fontSize: 17, fontWeight: 600, marginBottom: 6 }}>Elegí un servicio</h2>
            <p className="pt-text-muted" style={{ marginBottom: 20 }}>Paso 1 de 4</p>
            <ServiceSelectList services={MOCK_SERVICES} selectedId={selectedId} onSelect={setSelectedId} />
            <Link to="/reservar/empleado" className="pt-btn pt-btn-primary pt-btn-lg" style={{ width: "100%" }}>
              Continuar →
            </Link>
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
