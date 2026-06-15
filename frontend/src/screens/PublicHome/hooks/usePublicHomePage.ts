import { useEffect, useMemo, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";

import { ApiError, api } from "@/services/apiClient";

import { savePublicBookingDraft, savePublicBookingProvider } from "../publicBookingStorage";
import { type PublicService } from "../publicMockData";

export const PAGE_SIZE = 6;

export type ProviderServiceDTO = {
  id: number;
  name: string;
  durationMinutes: number;
  price: string;
  depositRequired?: boolean;
  depositPercentage?: string | null;
  depositAmount?: string | null;
};

export type PublicProvider = {
  name: string;
  rubro: string;
  publicBookingUrl?: string;
  activeServicesCount: number;
  transferAlias?: string | null;
  services: ProviderServiceDTO[];
  horarioApertura?: string | null;
  horarioCierre?: string | null;
  diasAtencion?: number[] | null;
  horariosPorDia?: Record<number, { apertura: string; cierre: string }> | null;
  bookingReady?: boolean;
};

export function usePublicHomePage() {
  const { slug } = useParams();
  const navigate = useNavigate();
  const [provider, setProvider] = useState<PublicProvider | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(false);
  const [page, setPage] = useState(0);
  const [query, setQuery] = useState("");

  useEffect(() => {
    let cancelled = false;

    const params = new URLSearchParams(window.location.search);
    const chatId = params.get("telegramChatId");

    if (chatId) {
      localStorage.setItem("temp_telegram_chat_id", chatId);
      savePublicBookingDraft({ telegramChatId: Number(chatId) });
    }

    async function loadProvider() {
      if (!slug) {
        navigate("/prestador/no-encontrado", { replace: true });
        return;
      }
      setLoading(true);
      setError(false);
      try {
        const data = await api.get<PublicProvider>(`/public/providers/${slug}`, { auth: false });
        if (!cancelled) {
          savePublicBookingProvider({
            slug,
            name: data.name,
            rubro: data.rubro,
            activeServicesCount: data.activeServicesCount,
            transferAlias: data.transferAlias,
            services: data.services,
          });
          setProvider({
            name: data.name,
            rubro: data.rubro,
            publicBookingUrl: data.publicBookingUrl,
            activeServicesCount: data.activeServicesCount,
            transferAlias: data.transferAlias,
            services: data.services,
            horarioApertura: data.horarioApertura,
            horarioCierre: data.horarioCierre,
            diasAtencion: data.diasAtencion,
            horariosPorDia: data.horariosPorDia,
            bookingReady: data.bookingReady,
          });
        }
      } catch (err) {
        if (!cancelled && err instanceof ApiError && err.status === 404) {
          navigate("/prestador/no-encontrado", { replace: true });
        } else if (!cancelled) {
          setProvider(null);
          setError(true);
        }
      } finally {
        if (!cancelled) setLoading(false);
      }
    }

    loadProvider();
    return () => { cancelled = true; };
  }, [navigate, slug]);

  const allServices = useMemo<PublicService[]>(
    () =>
      (provider?.services ?? []).map((service) => ({
        id: String(service.id),
        name: service.name,
        durationMin: service.durationMinutes,
        price: `$${service.price}`,
        depositLabel:
          service.depositRequired && service.depositPercentage
            ? `Seña ${service.depositPercentage}%`
            : service.depositAmount
              ? `Seña $${service.depositAmount}`
              : undefined,
      })),
    [provider],
  );

  const filteredServices = useMemo(
    () => (query.trim() ? allServices.filter((s) => s.name.toLowerCase().includes(query.toLowerCase())) : allServices),
    [allServices, query],
  );

  const totalPages = Math.ceil(filteredServices.length / PAGE_SIZE);
  const pagedServices = filteredServices.slice(page * PAGE_SIZE, page * PAGE_SIZE + PAGE_SIZE);

  const handleSearch = (value: string) => {
    setQuery(value);
    setPage(0);
  };

  const handlePageChange = (p: number) => {
    setPage(p);
    window.scrollTo({ top: 0, behavior: "smooth" });
  };

  return {
    slug,
    provider,
    loading,
    error,
    page,
    query,
    allServices,
    filteredServices,
    pagedServices,
    totalPages,
    handleSearch,
    handlePageChange,
  };
}

export type UsePublicHomePageReturn = ReturnType<typeof usePublicHomePage>;
