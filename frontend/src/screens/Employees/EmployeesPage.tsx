import { useEffect, useState } from "react";
import { Alert } from "react-bootstrap";

import Pagination from "@/components/Pagination/Pagination";
import { api } from "@/services/apiClient";

import { EmployeeAvailabilityModal } from "../../components/EmployeesComponents/EmployeeAvailabilityModal";
import { EmployeeDeleteModal } from "../../components/EmployeesComponents/EmployeeDeleteModal";
import { EmployeeFormModal } from "../../components/EmployeesComponents/EmployeeFormModal";
import { EmployeeServicesModal } from "../../components/EmployeesComponents/EmployeeServicesModal";
import { EmployeesTable } from "../../components/EmployeesComponents/EmployeesTable";
import { useAvailabilityModal } from "./hooks/useAvailabilityModal";
import { useEmployees } from "./hooks/useEmployees";
import { useServicesModal } from "./hooks/useServicesModal";
import { EmployeeToggleModal } from "../../components/EmployeesComponents/EmployeeToggleModal";

const PAGE_SIZE = 10;

export default function EmployeesPage() {
  const [localProfile, setLocalProfile] = useState<{
    horarioApertura: string | null;
    horarioCierre: string | null;
  } | null>(null);
  const [page, setPage] = useState(0);

  useEffect(() => {
    api
      .get<{ horarioApertura: string | null; horarioCierre: string | null }>("/profile")
      .then(setLocalProfile)
      .catch(() => {});
  }, []);

  const employees = useEmployees(page, PAGE_SIZE);
  const services = useServicesModal();
  const availability = useAvailabilityModal();

  const sorted = employees.sortedItems;
  const totalPages = Math.ceil(employees.totalItems / PAGE_SIZE);
  const activeOnPage = employees.items.filter((employee) => employee.active).length;

  useEffect(() => {
    if (totalPages > 0 && page >= totalPages) setPage(totalPages - 1);
  }, [page, totalPages]);

  return (
    <div className="container-fluid p-0">
      <div className="d-flex flex-wrap justify-content-between align-items-end mb-4 gap-2">
        <div>
          <h1 className="mb-1" style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }}>
            Personas que atienden
          </h1>
          <p className="mb-0" style={{ color: "var(--gray-400)", fontSize: 14 }}>
            Gestioná los integrantes de tu equipo, asignales servicios y configurá su disponibilidad horaria.
          </p>
          <p className="mb-0 text-secondary" style={{ fontSize: 14 }}>
            {employees.totalItems} {employees.totalItems === 1 ? "persona" : "personas"} ·{" "}
            {activeOnPage} {activeOnPage === 1 ? "activo" : "activos"} en esta página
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

      {employees.totalItems === 0 ? (
        <div className="card-soft p-4 text-center">
          <p className="mb-3 text-muted">Todavía no cargaste personas que atiendan.</p>
          <button className="btn-teal" onClick={employees.openCreate}>
            Cargar la primera
          </button>
        </div>
      ) : (
        <>
          <EmployeesTable
            items={sorted}
            loading={employees.loading}
            onOpenServices={services.open}
            onOpenAvailability={availability.open}
            onEdit={employees.openEdit}
            onDelete={employees.requestDelete}
            onToggle={employees.requestToggle}
          />
          <Pagination
            page={page}
            totalPages={totalPages}
            totalElements={employees.totalItems}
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
        futureAppointments={employees.futureAppointments ?? null}
        loadingPreview={employees.loadingPreview ?? false}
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
      
      <EmployeeToggleModal
        employee={employees.toggleTarget}
        impact={employees.toggleImpact}
        checking={employees.checkingToggle}
        loading={employees.loading}
        onConfirm={employees.confirmToggle}
        onClose={employees.cancelToggle}
      />

      <EmployeeAvailabilityModal
        employee={availability.employee}
        configs={availability.configs}
        loading={availability.loading}
        saving={availability.saving}
        checkingImpact={availability.checkingImpact}
        impact={availability.impact}
        error={availability.error}
        apertura={localProfile?.horarioApertura}
        cierre={localProfile?.horarioCierre}
        onUpdate={availability.updateConfig}
        onSave={availability.save}
        onClose={availability.close}
      />
    </div>
  );
}