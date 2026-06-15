import { type FormEvent, useEffect, useState } from "react";

import { LS_SERVICES_SYNC, servicesApi, type ServiceInput } from "@/services/servicesApi";
import type { Service } from "@/services/types";
import { type PageResponse } from "@/services/pagination";

export interface FormState {
  name: string;
  durationMin: string;
  price: string;
  depositRequired: boolean;
  depositPercentage: string;
  depositRefundable: boolean;
  cancellationWindowHours: string;
}

const empty: FormState = {
  name: "",
  durationMin: "30",
  price: "",
  depositRequired: false,
  depositPercentage: "",
  depositRefundable: false,
  cancellationWindowHours: "24",
};

export const PAGE_SIZE = 10;

export function useServicesPage() {
  const [items, setItems] = useState<Service[]>([]);
  const [totalItems, setTotalItems] = useState(0);
  const [showModal, setShow] = useState(false);
  const [editing, setEditing] = useState<Service | null>(null);
  const [form, setForm] = useState<FormState>(empty);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const [deleteTarget, setDeleteTarget] = useState<Service | null>(null);
  const [deleteError, setDeleteError] = useState<string | null>(null);
  const [page, setPage] = useState(0);

  const reload = (pageNum: number) => {
    servicesApi.list(pageNum, PAGE_SIZE).then((response: PageResponse<Service>) => {
      setItems(response.content);
      setTotalItems(response.totalElements);
    });
  };

  useEffect(() => {
    reload(page);

    const handleSync = (event: StorageEvent) => {
      if (event.key === LS_SERVICES_SYNC) {
        reload(0);
        setPage(0);
      }
    };

    window.addEventListener("storage", handleSync);
    return () => window.removeEventListener("storage", handleSync);
  }, [page]);

  const openCreate = () => {
    setEditing(null);
    setForm(empty);
    setError(null);
    setShow(true);
  };

  const openEdit = (service: Service) => {
    setEditing(service);
    setForm({
      name: service.name,
      durationMin: String(service.durationMinutes),
      price: String(service.price),
      depositRequired: service.depositRequired,
      depositPercentage: service.depositPercentage ?? "",
      depositRefundable: service.depositRefundable ?? false,
      cancellationWindowHours: service.cancellationWindowHours != null ? String(service.cancellationWindowHours) : "24",
    });
    setError(null);
    setShow(true);
  };

  const submit = async (event: FormEvent) => {
    event.preventDefault();
    setError(null);
    const name = form.name.trim();
    const duration = Number(form.durationMin);
    const price = Number(form.price);

    if (!name) return setError("El nombre no puede estar vacío.");
    if (name.length > 100) return setError("El nombre no puede superar los 100 caracteres.");
    if (!Number.isFinite(duration) || duration <= 0) return setError("La duración debe ser un número positivo.");
    if (!Number.isFinite(price) || price <= 0) return setError("El precio debe ser un número positivo.");

    if (form.depositRequired) {
      const percentage = Number(form.depositPercentage);
      if (!form.depositPercentage || !Number.isFinite(percentage) || percentage < 1 || percentage > 100)
        return setError("El porcentaje de seña debe ser un número entre 1 y 100.");
    }

    const windowHours = Number(form.cancellationWindowHours);
    if (!Number.isFinite(windowHours) || windowHours < 0 || windowHours > 720)
      return setError("El plazo de cancelación debe ser entre 0 y 720 horas (30 días).");

    const payload: ServiceInput = {
      name,
      durationMinutes: duration,
      price,
      depositRequired: form.depositRequired,
      depositPercentage: form.depositRequired ? Number(form.depositPercentage) : null,
      depositRefundable: form.depositRequired ? form.depositRefundable : null,
      cancellationWindowHours: windowHours,
    };

    setLoading(true);
    try {
      if (editing) await servicesApi.update(editing.id, payload);
      else await servicesApi.create(payload);
      await reload(0);
      setPage(0);
      setShow(false);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Error al guardar el servicio");
    } finally {
      setLoading(false);
    }
  };

  const toggle = async (service: Service) => {
    await servicesApi.toggleActive(service.id);
    reload(page);
  };

  const handleDelete = (service: Service) => {
    setDeleteTarget(service);
    setDeleteError(null);
  };

  const confirmDelete = async () => {
    if (!deleteTarget) return;
    setDeleteError(null);
    setLoading(true);
    try {
      await servicesApi.del(deleteTarget.id);
      setDeleteTarget(null);
      await reload(0);
      setPage(0);
    } catch (err) {
      setDeleteError(err instanceof Error ? err.message : "Error al eliminar el servicio");
    } finally {
      setLoading(false);
    }
  };

  const sortedItems = [...items].sort((a, b) => {
    if (a.active !== b.active) return a.active ? -1 : 1;
    return a.name.localeCompare(b.name);
  });

  const totalPages = Math.ceil(totalItems / PAGE_SIZE);

  const depositLabel = (service: Service) => {
    if (!service.depositRequired || !service.depositPercentage) return "—";
    const refund = service.depositRefundable ? "reembolsable" : "no reembolsable";
    return `${service.depositPercentage}% · ${refund}`;
  };

  return {
    sortedItems,
    totalItems,
    activeCount: items.filter((s) => s.active).length,
    showModal,
    setShow,
    editing,
    form,
    setForm,
    error,
    loading,
    deleteTarget,
    setDeleteTarget,
    deleteError,
    setDeleteError,
    page,
    setPage,
    totalPages,
    depositLabel,
    openCreate,
    openEdit,
    submit,
    toggle,
    handleDelete,
    confirmDelete,
  };
}

export type UseServicesPageReturn = ReturnType<typeof useServicesPage>;
