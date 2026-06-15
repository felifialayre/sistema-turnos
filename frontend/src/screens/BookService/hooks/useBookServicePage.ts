import { useState } from "react";
import { useNavigate } from "react-router-dom";

import { readPublicBookingDraft, readPublicBookingProvider, savePublicBookingDraft } from "@/screens/PublicHome/publicBookingStorage";

export function useBookServicePage() {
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
  const [selectedId, setSelectedId] = useState(draft.serviceId ? String(draft.serviceId) : (services[0]?.id ?? ""));
  const service = services.find((s) => s.id === selectedId) ?? services[0];

  const backTo = provider?.slug ? `/p/${provider.slug}` : "/";

  const onContinue = () => {
    if (!service) return;
    savePublicBookingDraft({
      serviceId: Number(service.id),
      serviceName: service.name,
      servicePrice: service.price,
    });
    navigate("/reservar/empleado");
  };

  return {
    provider,
    services,
    selectedId,
    setSelectedId,
    service,
    backTo,
    onContinue,
  };
}

export type UseBookServicePageReturn = ReturnType<typeof useBookServicePage>;
