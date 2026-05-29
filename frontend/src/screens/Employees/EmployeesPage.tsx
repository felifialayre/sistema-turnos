import { useState, useEffect } from "react";
import { Alert } from "react-bootstrap";

import { api } from "@/services/apiClient";
import { EmployeeAvailabilityModal } from "../../components/EmployeesComponents/EmployeeAvailabilityModal";
import { EmployeeDeleteModal } from "../../components/EmployeesComponents/EmployeeDeleteModal";
import { EmployeeFormModal } from "../../components/EmployeesComponents/EmployeeFormModal";
import { EmployeeServicesModal } from "../../components/EmployeesComponents/EmployeeServicesModal";
import { EmployeesTable } from "../../components/EmployeesComponents/EmployeesTable";
import { useAvailabilityModal } from "./hooks/useAvailabilityModal";
import { useEmployees } from "./hooks/useEmployees";
import { useServicesModal } from "./hooks/useServicesModal";
import Pagination from "@/components/Pagination/Pagination";

const PAGE_SIZE = 10;

export default function EmployeesPage() {
  const [localProfile, setLocalProfile] = useState<{ horarioApertura: string | null; horarioCierre: string | null } | null>(null);
  const [page, setPage] = useState(0);

  useEffect(() => {
    api.get<{ horarioApertura: string | null; horarioCierre: string | null }>("/profile")
      .then(setLocalProfile)
      .catch(() => {});
  }, []);

  const employees = useEmployees();
  const services = useServicesModal();
  const availability = useAvailabilityModal();

  const sorted = employees.sortedItems;
  const totalPages = Math.ceil(sorted.length / PAGE_SIZE);
  const paged = sorted.slice(page * PAGE_SIZE, page * PAGE_SIZE + PAGE_SIZE);

  return (
    <div className="container-fluid p-0">
      <div className="d-flex flex-wrap justify-content-between align-items-end mb-4 gap-2">
        <div>
          <h1 className="mb-1" style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }}>
            Personas que atienden
          </h1>
          <p className="mb-0 text-secondary" style={{ fontSize: 14 }}>
            {employees.items.length} {employees.items.length === 1 ? "persona" : "personas"} ·{" "}
            {employees.items.filter((employee) => employee.active).length} activos
          </p>
        </div>
        <button className="btn-teal" onClick={employees.openCreate}>
          + Nueva persona
        </button>
      </div>

      {employees.error && !employees.showModal && (
        <Alert variant="danger" className="py-2" style={{ fontSize: 13 }}>
          {employees.error}
        </Alert>
      )}

      {employees.items.length === 0 ? (
        <div className="card-soft p-4 text-center">
          <p className="mb-3 text-muted">Todavía no cargaste personas que atiendan.</p>
          <button className="btn-teal" onClick={employees.openCreate}>
            Cargar la primera
          </button>
        </div>
      ) : (
        <>
          <EmployeesTable
            items={paged}
            loading={employees.loading}
            onOpenServices={services.open}
            onOpenAvailability={availability.open}
            onEdit={employees.openEdit}
            onDelete={employees.requestDelete}
            onToggle={employees.toggle}
          />
          <Pagination
            page={page}
            totalPages={totalPages}
            totalElements={sorted.length}
            pageSize={PAGE_SIZE}
            onPageChange={(p) => {
              setPage(p);
              window.scrollTo({ top: 0, behavior: "smooth" });
            }}
          />
        </>
      )}

      <EmployeeDeleteModal
        employee={employees.deleteTarget}
        turnosFuturos={employees.turnosFuturos ?? null}
        cargandoPreview={employees.cargandoPreview ?? false}
        loading={employees.loading}
        onConfirm={employees.confirmDelete}
        onClose={employees.cancelDelete}
      />

      <EmployeeFormModal
        show={employees.showModal}
        editing={Boolean(employees.editing)}
        form={employees.form}
        error={employees.error}
        loading={employees.loading}
        onChange={employees.setForm}
        onClose={employees.closeModal}
        onSubmit={employees.submit}
      />

      <EmployeeServicesModal
        employee={services.employee}
        services={services.catalogServices}
        assignedIds={services.assignedServiceIds}
        loading={services.loading}
        saving={services.saving}
        checkingImpact={services.checkingImpact}
        error={services.error}
        removalImpact={services.removalImpact}
        onClose={services.close}
        onToggle={services.toggleService}
        onConfirmRemoval={services.confirmRemoval}
        onCancelRemoval={services.cancelRemoval}
        onSave={services.save}
      />

      <EmployeeAvailabilityModal
        employee={availability.employee}
        configs={availability.configs}
        loading={availability.loading}
        saving={availability.saving}
        checkingImpact={availability.checkingImpact}
        impact={availability.impact}
        error={availability.error}
        onClose={availability.close}
        onUpdate={availability.updateConfig}
        onSave={availability.save}
        apertura={localProfile?.horarioApertura}
        cierre={localProfile?.horarioCierre}
      />
    </div>
  );
}
