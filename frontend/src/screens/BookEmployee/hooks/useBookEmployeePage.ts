import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";

import { readPublicBookingDraft, readPublicBookingProvider, savePublicBookingDraft } from "@/screens/PublicHome/publicBookingStorage";
import { api } from "@/services/apiClient";

export interface PublicEmployee {
  id: number | "any";
  name: string;
  role?: string;
}

export function useBookEmployeePage() {
  const provider = readPublicBookingProvider();
  const draft = readPublicBookingDraft();
  const navigate = useNavigate();

  const [employees, setEmployees] = useState<PublicEmployee[]>([]);
  const [loading, setLoading] = useState(true);
  const [selectedId, setSelectedId] = useState<number | "any">("any");

  useEffect(() => {
    if (!provider?.slug || !draft.serviceId) {
      setLoading(false);
      return;
    }

    api
      .get<{ content: PublicEmployee[] }>(
        `/public/providers/${provider.slug}/employees?serviceId=${draft.serviceId}`,
        { auth: false },
      )
      .then((response) => {
        setEmployees([
          { id: "any", name: "Cualquier disponible", role: "Te asignaremos el primero disponible" },
          ...response.content,
        ]);
      })
      .catch((err) => console.error("Error cargando empleados:", err))
      .finally(() => setLoading(false));
  }, [provider?.slug, draft.serviceId]);

  const employee = employees.find((e) => e.id === selectedId);
  const serviceName = draft.serviceName ?? provider?.services[0]?.name ?? "Servicio";
  const servicePrice = draft.servicePrice ?? (provider?.services[0] ? `$${provider.services[0].price}` : undefined);

  const onContinue = (e: React.MouseEvent) => {
    e.preventDefault();
    savePublicBookingDraft({
      employeeId: selectedId === "any" ? null : (selectedId as number),
      employeeName: employee?.name,
    });
    navigate("/reservar/horario");
  };

  return {
    provider,
    employees,
    loading,
    selectedId,
    setSelectedId,
    employee,
    serviceName,
    servicePrice,
    onContinue,
  };
}

export type UseBookEmployeePageReturn = ReturnType<typeof useBookEmployeePage>;
