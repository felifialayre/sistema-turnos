import { useEffect, useState } from "react";

import { api } from "@/services/apiClient";

interface Args {
  slug: string;
  serviceId: number | undefined;
  date: string;
  employeeId: number | null | undefined;
  holdToken?: string;
}

export function usePublicAvailableSlots({ slug, serviceId, date, employeeId, holdToken }: Args) {
  const [slots, setSlots] = useState<string[]>([]);
  const [activeDays, setActiveDays] = useState<number[]>([]); // 0=dom, 1=lun ... 6=sab
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!slug || !serviceId) { setActiveDays([]); return; }
    api
      .get<number[]>(`/public/providers/${slug}/services/${serviceId}/active-days`, { auth: false })
      .then(setActiveDays)
      .catch(() => setActiveDays([]));
  }, [slug, serviceId]);

  useEffect(() => {
    if (!slug || !serviceId || !date) { setSlots([]); return; }

    const params = new URLSearchParams({ serviceId: String(serviceId), date });
    if (employeeId) params.set("employeeId", String(employeeId));
    if (holdToken) params.set("holdToken", holdToken);

    setLoading(true);
    setError(null);

    api
      .get<string[]>(`/public/providers/${slug}/available-slots?${params.toString()}`, { auth: false })
      .then((data) => setSlots(data))
      .catch((err) => {
        setSlots([]);
        const msg = err instanceof Error ? err.message : String(err);
        setError(`Error al cargar horarios: ${msg}`);
      })
      .finally(() => setLoading(false));
  }, [slug, serviceId, date, employeeId, holdToken]);

  return { slots, activeDays, loading, error };
}