import { useState, useEffect } from "react";
import { useNavigate } from "react-router-dom"; 

import BookingSelectionSidebar from "@/components/PublicLayout/BookingSelectionSidebar";
import PublicShell from "@/components/PublicLayout/PublicShell";
import StepBar from "@/components/PublicLayout/StepBar";
import WizardHeader from "@/components/PublicLayout/WizardHeader";
import { readPublicBookingDraft, readPublicBookingProvider, savePublicBookingDraft } from "@/screens/PublicHome/publicBookingStorage";
import { api } from "@/services/apiClient";

import EmployeeCard from "./components/EmployeeCard";

interface PublicEmployee {
  id: number | "any";
  name: string;
  role?: string;
}

export default function BookEmployeePage() {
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

    api.get<{ content: PublicEmployee[] }>(`/public/providers/${provider.slug}/employees?serviceId=${draft.serviceId}`, { auth: false })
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

  return (
    <PublicShell>
      <div className="pt-container">
        <WizardHeader backTo="/reservar" breadcrumb={`${provider?.name ?? "Prestador"} › Reservar`} title="Elegí quién te atiende" />
        <StepBar total={4} current={2} />
        <div className="pt-grid-wizard">
          <div>
            <p className="pt-text-muted" style={{ marginBottom: 20 }}>
              Paso 2 de 4 · Para: <strong>{serviceName}</strong>
            </p>
            
            {loading ? (
              <p className="pt-text-muted text-center py-4">Cargando profesionales...</p>
            ) : employees.length <= 1 ? (
              <p className="pt-text-muted text-center py-4">
                No hay empleados asignados a este servicio en este momento.
              </p>
            ) : (
              employees.map((emp) => (
                <EmployeeCard
                  key={emp.id}
                  employee={emp}
                  selected={emp.id === selectedId}
                  onSelect={() => setSelectedId(emp.id)}
                />
              ))
            )}

            <button 
              onClick={onContinue} 
              className="pt-btn pt-btn-primary pt-btn-lg" 
              style={{ marginTop: 8, width: "100%" }}
              disabled={loading || employees.length <= 1}
            >
              Continuar →
            </button>
          </div>
          <BookingSelectionSidebar
            selection={{
              serviceName,
              servicePrice,
              employeeName: employee?.name,
            }}
          />
        </div>
      </div>
    </PublicShell>
  );
}