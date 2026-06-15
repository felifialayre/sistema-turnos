import { useEffect, useState } from "react";

import { api } from "@/services/apiClient";

import { useAvailabilityModal } from "./useAvailabilityModal";
import { useEmployees } from "./useEmployees";
import { useServicesModal } from "./useServicesModal";

export const PAGE_SIZE = 10;

export function useEmployeesPage() {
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
  const activeOnPage = employees.items.filter((e) => e.active).length;

  useEffect(() => {
    if (totalPages > 0 && page >= totalPages) setPage(totalPages - 1);
  }, [page, totalPages]);

  const handlePageChange = (p: number) => {
    setPage(p);
    window.scrollTo({ top: 0, behavior: "smooth" });
  };

  return {
    localProfile,
    page,
    sorted,
    totalPages,
    activeOnPage,
    employees,
    services,
    availability,
    handlePageChange,
  };
}

export type UseEmployeesPageReturn = ReturnType<typeof useEmployeesPage>;
