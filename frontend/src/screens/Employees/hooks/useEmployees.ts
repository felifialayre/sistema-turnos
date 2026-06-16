import { type FormEvent, useEffect, useRef, useState } from "react";

import { LS_EMPLOYEES_SYNC, employeesApi } from "@/services/employeesApi";
import { type PageResponse } from "@/services/pagination";
import type { Employee, EmployeeAvailabilityImpact } from "@/services/types";

import {
  type FormState,
  emptyForm,
  getErrorMessage,
} from "../../../components/EmployeesComponents/utils/utils";

export function useEmployees(page: number, pageSize: number) {
  const [items, setItems] = useState<Employee[]>([]);
  const [totalItems, setTotalItems] = useState(0);
  const [showModal, setShowModal] = useState(false);
  const [editing, setEditing] = useState<Employee | null>(null);
  const [form, setForm] = useState<FormState>(emptyForm);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const [deleteTarget, setDeleteTarget] = useState<Employee | null>(null);
  const [futureAppointments, setFutureAppointments] = useState<number | null>(null);
  const [loadingPreview, setLoadingPreview] = useState(false);
  const isSubmittingRef = useRef(false);
  const [toggleTarget, setToggleTarget] = useState<Employee | null>(null);
  const [toggleImpact, setToggleImpact] = useState<EmployeeAvailabilityImpact | null>(null);
  const [checkingToggle, setCheckingToggle] = useState(false);

  const reload = (pageNum = page) => employeesApi.list(pageNum, pageSize).then((response: PageResponse<Employee>) => {
    setItems(response.content);
    setTotalItems(response.totalElements);
  });

  useEffect(() => {
    reload().catch((err) => setError(getErrorMessage(err, "Error al cargar empleados")));

    const handleSync = (event: StorageEvent) => {
      if (event.key === LS_EMPLOYEES_SYNC) {
        reload().catch((err) => setError(getErrorMessage(err, "Error al cargar empleados")));
      }
    };

    window.addEventListener("storage", handleSync);
    return () => window.removeEventListener("storage", handleSync);
  }, [page, pageSize]);

  const openCreate = () => {
    setEditing(null);
    setForm(emptyForm);
    setError(null);
    setLoading(false);
    isSubmittingRef.current = false;
    setShowModal(true);
  };

  const openEdit = (employee: Employee) => {
    setEditing(employee);
    setForm({ name: employee.name, lastName: employee.lastName ?? "", role: employee.role, phone: employee.phone ?? "", email: employee.email ?? "" });
    setError(null);
    setLoading(false);
    isSubmittingRef.current = false;
    setShowModal(true);
  };

  const closeModal = () => setShowModal(false);

  const submit = async (event: FormEvent) => {
    event.preventDefault();
    if (isSubmittingRef.current) return;
    isSubmittingRef.current = true;

    setError(null);

    const name = form.name.trim();
    const lastName = form.lastName.trim();
    const role = form.role.trim();
    const phone = form.phone.trim();
    const email = form.email.trim();

    if (!name) {
      isSubmittingRef.current = false;
      return setError("El nombre no puede estar vacío.");
    }
    if (!role) {
      isSubmittingRef.current = false;
      return setError("El rol no puede estar vacío.");
    }
    if (email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      isSubmittingRef.current = false;
      return setError("El email debe ser válido.");
    }

    setLoading(true);
    try {
      if (editing) await employeesApi.update(editing.id, { name, lastName, role, phone, email });
      else await employeesApi.create({ name, lastName, role, phone, email });
      await reload();
      setShowModal(false);
    } catch (err) {
      setError(getErrorMessage(err, "Error al guardar el empleado"));
    } finally {
      setLoading(false);
      isSubmittingRef.current = false;
    }
  };

  const requestToggle = async (employee: Employee) => {
    if (!employee.active) {
      // If it's inactive, we'll activate it directly.
      setError(null);
      setLoading(true);
      try {
        await employeesApi.activate(employee.id);
        await reload();
      } catch (err) {
        setError(getErrorMessage(err, "Error al actualizar la persona"));
      } finally {
        setLoading(false);
      }
      return;
    }

    // If it's active, we'll check the impact of deactivating it
    setToggleTarget(employee);
    setCheckingToggle(true);
    setError(null);
    try {
      const impact = await employeesApi.deactivationImpact(employee.id);
      setToggleImpact(impact);
    } catch (err) {
      setError(getErrorMessage(err, "Error al consultar impacto"));
      setToggleTarget(null);
    } finally {
      setCheckingToggle(false);
    }
  };

  const confirmToggle = async () => {
    if (!toggleTarget) return;
    setError(null);
    setLoading(true);
    try {
      await employeesApi.deactivate(toggleTarget.id);
      await reload();
      setToggleTarget(null);
      setToggleImpact(null);
    } catch (err) {
      setError(getErrorMessage(err, "Error al actualizar la persona"));
    } finally {
      setLoading(false);
    }
  };

  const cancelToggle = () => {
    setToggleTarget(null);
    setToggleImpact(null);
  };

  const requestDelete = async (employee: Employee) => {
    if (employee.providerProfile) return;
    setFutureAppointments(null);
    setLoadingPreview(true);
    setDeleteTarget(employee);
    try {
      const preview = await employeesApi.previewDeletion(employee.id);
      setFutureAppointments(preview.futureAppointments);
    } catch {
      setFutureAppointments(null);
    } finally {
      setLoadingPreview(false);
    }
  };

  const cancelDelete = () => { setDeleteTarget(null); setFutureAppointments(null); };

  const confirmDelete = async () => {
    if (!deleteTarget) return;
    setError(null);
    setLoading(true);
    try {
      await employeesApi.del(deleteTarget.id);
      setDeleteTarget(null);
      setFutureAppointments(null);
      await reload();
    } catch (err) {
      setError(getErrorMessage(err, "Error al borrar el empleado"));
    } finally {
      setLoading(false);
    }
  };

  const sortedItems = [...items].sort((firstEmployee, secondEmployee) => {
    if (firstEmployee.active !== secondEmployee.active) return firstEmployee.active ? -1 : 1;
    return firstEmployee.name.localeCompare(secondEmployee.name);
  });

  return {
    items,
    totalItems,
    sortedItems,
    showModal,
    editing,
    form,
    setForm,
    error,
    loading,
    deleteTarget,
    futureAppointments,
    loadingPreview,
    openCreate,
    openEdit,
    closeModal,
    submit,
    toggleTarget,
    toggleImpact,
    checkingToggle,
    requestToggle,
    confirmToggle,
    cancelToggle,
    requestDelete,
    cancelDelete,
    confirmDelete,
  };
}
