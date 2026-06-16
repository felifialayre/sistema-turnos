import BookingSelectionSidebar from "@/components/PublicLayout/BookingSelectionSidebar";
import PublicShell from "@/components/PublicLayout/PublicShell";
import StepBar from "@/components/PublicLayout/StepBar";
import WizardHeader from "@/components/PublicLayout/WizardHeader";

import EmployeeCard from "./components/EmployeeCard";
import type { UseBookEmployeePageReturn } from "./hooks/useBookEmployeePage";

export default function BookEmployeeView({
  provider,
  employees,
  loading,
  selectedId,
  setSelectedId,
  employee,
  serviceName,
  servicePrice,
  onContinue,
}: UseBookEmployeePageReturn) {
  return (
    <PublicShell>
      <div className="pt-container">
        <WizardHeader
          backTo="/reservar"
          breadcrumb={`${provider?.name ?? "Prestador"} › Reservar`}
          title="Elegí quién te atiende"
        />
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
            selection={{ serviceName, servicePrice, employeeName: employee?.name }}
          />
        </div>
      </div>
    </PublicShell>
  );
}
