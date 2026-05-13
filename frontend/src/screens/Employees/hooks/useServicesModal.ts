import { useEffect, useState } from "react";

import { employeesApi } from "@/services/employeesApi";
import { servicesApi } from "@/services/servicesApi";
import type { Employee, Service } from "@/services/types";

import { getErrorMessage } from "../../../components/EmployeesComponents/utils/utils";

export function useServicesModal() {
  const [employee, setEmployee] = useState<Employee | null>(null);
  const [catalogServices, setCatalogServices] = useState<Service[]>([]);
  const [assignedServiceIds, setAssignedServiceIds] = useState<Set<string>>(new Set());
  const [originalAssignedServiceIds, setOriginalAssignedServiceIds] = useState<Set<string>>(new Set());
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [checkingImpact, setCheckingImpact] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!employee) return;

    setLoading(true);
    setError(null);

    Promise.all([servicesApi.list(), employeesApi.assignedServices(employee.id)])
      .then(([services, assignedServices]) => {
        setCatalogServices(
          services
            .filter((service) => service.active)
            .sort((firstService, secondService) => firstService.name.localeCompare(secondService.name)),
        );
        const ids = new Set(assignedServices.map((service) => service.id));
        setAssignedServiceIds(ids);
        setOriginalAssignedServiceIds(ids);
      })
      .catch((err) => setError(getErrorMessage(err, "Error al cargar servicios")))
      .finally(() => setLoading(false));
  }, [employee]);

  const open = (employee: Employee) => setEmployee(employee);
  const close = () => setEmployee(null);

  const toggleService = async (serviceId: string) => {
    if (!employee || saving || checkingImpact) return;

    const isRemoving = assignedServiceIds.has(serviceId);
    if (isRemoving && originalAssignedServiceIds.has(serviceId)) {
      setCheckingImpact(true);
      setError(null);
      try {
        const impact = await employeesApi.removalImpact(employee.id, serviceId);
        if (
          impact.affectedFutureAppointments > 0 &&
          !window.confirm(
            `Quitar este servicio afectaría ${impact.affectedFutureAppointments} turno(s) futuro(s). Los turnos no se eliminan. ¿Querés continuar?`,
          )
        ) {
          return;
        }
      } catch (err) {
        setError(getErrorMessage(err, "Error al consultar turnos afectados"));
        return;
      } finally {
        setCheckingImpact(false);
      }
    }

    setAssignedServiceIds((current) => {
      const next = new Set(current);
      if (next.has(serviceId)) next.delete(serviceId);
      else next.add(serviceId);
      return next;
    });
  };

  const save = async () => {
    if (!employee) return;
    setSaving(true);
    setError(null);
    try {
      await employeesApi.replaceAssignedServices(employee.id, [...assignedServiceIds]);
      setEmployee(null);
    } catch (err) {
      setError(getErrorMessage(err, "Error al guardar servicios"));
    } finally {
      setSaving(false);
    }
  };

  return {
    employee,
    catalogServices,
    assignedServiceIds,
    loading,
    saving,
    checkingImpact,
    error,
    open,
    close,
    toggleService,
    save,
  };
}
