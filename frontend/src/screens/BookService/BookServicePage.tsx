import { useState } from "react";
import { useNavigate } from "react-router-dom";

import BookingSelectionSidebar from "@/components/PublicLayout/BookingSelectionSidebar";
import PublicShell from "@/components/PublicLayout/PublicShell";
import StepBar from "@/components/PublicLayout/StepBar";
import WizardHeader from "@/components/PublicLayout/WizardHeader";
import { readPublicBookingDraft, readPublicBookingProvider, savePublicBookingDraft } from "@/screens/PublicHome/publicBookingStorage";

import ServiceSelectList from "./components/ServiceSelectList";

export default function BookServicePage() {
  const provider = readPublicBookingProvider();
  const navigate = useNavigate();

  const services = provider?.services.map((service) => ({
    id: String(service.id),
    name: service.name,
    durationMin: service.durationMinutes,
    price: `$${service.price}`,
    depositLabel:
      service.depositRequired && service.depositPercentage
        ? `Seña ${service.depositPercentage}%`
        : service.depositAmount
          ? `Seña $${service.depositAmount}`
          : undefined,
  })) ?? [];
  const draft = readPublicBookingDraft();
  const [selectedId, setSelectedId] = useState(draft.serviceId ? String(draft.serviceId) : services[0]?.id ?? "");
  const service = services.find((s) => s.id === selectedId) ?? services[0];
  const onContinue = () => {
    if (!service) return;
    
    savePublicBookingDraft({
      serviceId: Number(service.id),
      serviceName: service.name,
      servicePrice: service.price,
    });

    navigate("/reservar/empleado");
  };

  return (
    <PublicShell>
      <div className="pt-container">
        <WizardHeader backTo={provider?.slug ? `/p/${provider.slug}` : "/"} breadcrumb={`${provider?.name ?? "Prestador"} › Reservar`} title="Nueva reserva" />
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
