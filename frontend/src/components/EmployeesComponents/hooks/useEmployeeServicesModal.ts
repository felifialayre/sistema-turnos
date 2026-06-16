import { useEffect, useState } from "react";

import type { Employee, Service } from "@/services/types";

const PAGE_SIZE = 8;

export function useEmployeeServicesModal(employee: Employee | null, services: Service[]) {
  const [page, setPage] = useState(0);

  const totalPages = Math.ceil(services.length / PAGE_SIZE);
  const visibleServices = services.slice(page * PAGE_SIZE, (page + 1) * PAGE_SIZE);

  useEffect(() => {
    setPage(0);
  }, [employee?.id, services.length]);

  useEffect(() => {
    if (totalPages > 0 && page >= totalPages) {
      setPage(totalPages - 1);
    }
  }, [page, totalPages]);

  return { page, setPage, totalPages, visibleServices, PAGE_SIZE };
}

export type UseEmployeeServicesModalReturn = ReturnType<typeof useEmployeeServicesModal>;
