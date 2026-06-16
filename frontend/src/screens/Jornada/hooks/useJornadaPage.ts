import { useEffect, useState, useCallback } from "react";

import { ScheduleConfig, scheduleApi } from "@/services/scheduleApi";
import { api } from "@/services/apiClient";
import { servicesApi, LS_SERVICES_SYNC } from "@/services/servicesApi";
import { type PageResponse } from "@/services/pagination";
import type { Service } from "@/services/types";

export const PAGE_SIZE = 10;

export function useJornadaPage() {
  const [services, setServices] = useState<Service[]>([]);
  const [totalServices, setTotalServices] = useState(0);
  const [loadingServices, setLoadingServices] = useState(true);
  const [errorServices, setErrorServices] = useState<string | null>(null);
  const [page, setPage] = useState(0);

  const [selectedServiceId, setSelectedServiceId] = useState<string | null>(null);

  const [configs, setConfigs] = useState<ScheduleConfig[]>([]);
  const [loadingSchedule, setLoadingSchedule] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState(false);
  const [apertura, setApertura] = useState<string | null>(null);
  const [cierre, setCierre] = useState<string | null>(null);
  const [diasHabilitados, setDiasHabilitados] = useState<number[] | null>(null);
  const [horariosPorDia, setHorariosPorDia] = useState<Record<number, { apertura: string; cierre: string }> | null>(null);

  const loadServices = useCallback(() => {
    servicesApi
      .list(page, PAGE_SIZE)
      .then((response: PageResponse<Service>) => {
        setServices(response.content);
        setTotalServices(response.totalElements);
        setLoadingServices(false);
      })
      .catch(() => {
        setErrorServices("Error al cargar los servicios.");
        setLoadingServices(false);
      });
  }, [page]);

  useEffect(() => {
    loadServices();
    api
      .get<{
        horarioApertura: string | null;
        horarioCierre: string | null;
        diasAtencion: number[] | null;
        horariosPorDia: Record<number, { apertura: string; cierre: string }> | null;
      }>("/profile")
      .then((p) => {
        setApertura(p.horarioApertura);
        setCierre(p.horarioCierre);
        setDiasHabilitados(p.diasAtencion);
        setHorariosPorDia(p.horariosPorDia ?? null);
      })
      .catch(() => {});

    const handleSync = (event: StorageEvent) => {
      if (event.key === LS_SERVICES_SYNC) loadServices();
    };

    window.addEventListener("storage", handleSync);
    return () => window.removeEventListener("storage", handleSync);
  }, [loadServices]);

  const handleSelectService = (id: string) => {
    if (selectedServiceId === id) {
      setSelectedServiceId(null);
      return;
    }

    setSelectedServiceId(id);
    setLoadingSchedule(true);
    setConfigs([]);
    setError(null);
    setSuccess(false);

    scheduleApi
      .getByService(id)
      .then((response) => setConfigs(response))
      .catch(() => setError("Error al cargar los horarios."))
      .finally(() => setLoadingSchedule(false));
  };

  const handleChange = (dayOfWeek: number, field: string, value: string | number | boolean) => {
    setConfigs((prev) =>
      prev.map((config) => (config.dayOfWeek === dayOfWeek ? { ...config, [field]: value } : config)),
    );
  };

  const handleSave = async () => {
    if (!selectedServiceId) return;
    setSaving(true);
    setError(null);
    setSuccess(false);
    try {
      const updated = await scheduleApi.updateAll(selectedServiceId, configs);
      setConfigs(updated);
      setSuccess(true);
      setTimeout(() => setSuccess(false), 3000);
    } catch {
      setError("Error al guardar los horarios.");
    } finally {
      setSaving(false);
    }
  };

  const sortedServices = [...services].sort((a, b) => {
    if (a.active !== b.active) return a.active ? -1 : 1;
    return a.name.localeCompare(b.name);
  });

  const totalPages = Math.ceil(totalServices / PAGE_SIZE);
  const selectedService = selectedServiceId ? services.find((s) => s.id === selectedServiceId) ?? null : null;
  const selectedOnCurrentPage = sortedServices.some((s) => s.id === selectedServiceId);

  return {
    loadingServices,
    errorServices,
    pagedServices: sortedServices,
    totalServices,
    totalPages,
    page,
    setPage,
    selectedServiceId,
    selectedService,
    selectedOnCurrentPage,
    configs,
    loadingSchedule,
    saving,
    error,
    success,
    apertura,
    cierre,
    diasHabilitados,
    horariosPorDia,
    handleSelectService,
    handleChange,
    handleSave,
  };
}

export type UseJornadaPageReturn = ReturnType<typeof useJornadaPage>;
