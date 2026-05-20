import { useState } from "react";
import { Link } from "react-router-dom";

import BookingSelectionSidebar from "@/components/PublicLayout/BookingSelectionSidebar";
import PublicShell from "@/components/PublicLayout/PublicShell";
import StepBar from "@/components/PublicLayout/StepBar";
import WizardHeader from "@/components/PublicLayout/WizardHeader";
import { readPublicBookingProvider } from "@/screens/PublicHome/publicBookingStorage";
import { MOCK_EMPLOYEES } from "@/screens/PublicHome/publicMockData";

import EmployeeCard from "./components/EmployeeCard";

export default function BookEmployeePage() {
  const provider = readPublicBookingProvider();
  const [selectedId, setSelectedId] = useState("any");
  const employee = MOCK_EMPLOYEES.find((e) => e.id === selectedId);

  return (
    <PublicShell>
      <div className="pt-container">
        <WizardHeader backTo="/reservar" breadcrumb={`${provider?.name ?? "Prestador"} › Reservar`} title="Elegí quién te atiende" />
        <StepBar total={4} current={2} />
        <div className="pt-grid-wizard">
          <div>
            <p className="pt-text-muted" style={{ marginBottom: 20 }}>
              Paso 2 de 4 · Para: <strong>{provider?.services[0]?.name ?? "Servicio"}</strong>
            </p>
            {MOCK_EMPLOYEES.map((emp) => (
              <EmployeeCard
                key={emp.id}
                employee={emp}
                selected={emp.id === selectedId}
                onSelect={() => setSelectedId(emp.id)}
              />
            ))}
            <Link to="/reservar/horario" className="pt-btn pt-btn-primary pt-btn-lg" style={{ marginTop: 8, width: "100%" }}>
              Continuar →
            </Link>
          </div>
          <BookingSelectionSidebar
            selection={{
              serviceName: provider?.services[0]?.name ?? "Servicio",
              servicePrice: provider?.services[0] ? `$${provider.services[0].price}` : undefined,
              employeeName: employee?.id === "any" ? "Cualquier disponible" : employee?.name,
            }}
          />
        </div>
      </div>
    </PublicShell>
  );
}
