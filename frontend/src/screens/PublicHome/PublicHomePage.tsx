import { useEffect, useMemo, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";

import Pagination from "@/components/Pagination/Pagination";
import PublicShell from "@/components/PublicLayout/PublicShell";
import { ApiError, api } from "@/services/apiClient";

import BookingPromptCard from "./components/BookingPromptCard";
import ProviderHero from "./components/ProviderHero";
import ServiceCard from "./components/ServiceCard";
import { savePublicBookingDraft } from "./publicBookingStorage";
import { savePublicBookingProvider } from "./publicBookingStorage";
import { type PublicService } from "./publicMockData";

const PAGE_SIZE = 6;

type ProviderServiceDTO = {
  id: number;
  name: string;
  durationMinutes: number;
  price: string;
  depositRequired?: boolean;
  depositPercentage?: string | null;
  depositAmount?: string | null;
};

type PublicProvider = {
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

export default function PublicHomePage() {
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
      console.log("Chat ID detectado:", chatId);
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
      } catch (error) {
        if (!cancelled && error instanceof ApiError && error.status === 404) {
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
    return () => {
      cancelled = true;
    };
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

  if (loading) {
    return (
      <PublicShell>
        <div className="pt-container" style={{ padding: "64px 0", textAlign: "center", color: "var(--pt-gray-500)" }}>
          Cargando prestador...
        </div>
      </PublicShell>
    );
  }

  if (error || !provider) {
    return (
      <PublicShell>
        <div className="pt-container" style={{ padding: "64px 0", textAlign: "center", color: "var(--pt-gray-500)" }}>
          <p style={{ marginBottom: 16 }}>No pudimos cargar la información del prestador. Por favor, intentá de nuevo.</p>
          <button type="button" className="btn btn-primary" onClick={() => window.location.reload()}>
            Reintentar
          </button>
        </div>
      </PublicShell>
    );
  }

  return (
    <PublicShell>
      <ProviderHero
        name={provider.name}
        rubro={provider.rubro}
        servicesCount={provider.activeServicesCount}
        horarioApertura={provider.horarioApertura}
        horarioCierre={provider.horarioCierre}
        diasAtencion={provider.diasAtencion}
        horariosPorDia={provider.horariosPorDia}
      />
      <div className="pt-container">
        {provider.bookingReady === false && (
          <div
            role="status"
            style={{
              background: "var(--pt-yellow-50, #fef9c3)",
              border: "1px solid var(--pt-yellow-200, #fde68a)",
              color: "var(--pt-gray-700, #374151)",
              padding: "12px 16px",
              borderRadius: 8,
              marginBottom: 20,
              fontSize: 14,
            }}
          >
            El prestador todavía no configuró sus días y horarios de atención. No hay turnos disponibles por ahora.
          </div>
        )}
        <div className="pt-grid-wizard-narrow">
          <div>
            <div
              style={{
                display: "flex",
                justifyContent: "space-between",
                alignItems: "center",
                marginBottom: 16,
                flexWrap: "wrap",
                gap: 8,
              }}
            >
              <h2 style={{ fontSize: 20, fontWeight: 600 }}>Servicios disponibles</h2>
              <span className="pt-badge pt-badge-teal">{allServices.length} servicios</span>
            </div>

            {allServices.length > PAGE_SIZE && (
              <div style={{ marginBottom: 16 }}>
                <input
                  type="text"
                  className="form-control"
                  placeholder="🔍 Buscar servicio..."
                  value={query}
                  onChange={(e) => handleSearch(e.target.value)}
                />
              </div>
            )}

            <div className="pt-grid-2">
              {pagedServices.map((service) => (
                <ServiceCard key={service.id} service={service} />
              ))}
            </div>

            {filteredServices.length === 0 && (
              <div className="pt-card pt-text-center" style={{ color: "var(--pt-gray-500)" }}>
                No hay servicios que coincidan con tu búsqueda.
              </div>
            )}

            <Pagination
              page={page}
              totalPages={totalPages}
              totalElements={filteredServices.length}
              pageSize={PAGE_SIZE}
              onPageChange={(p) => {
                setPage(p);
                window.scrollTo({ top: 0, behavior: "smooth" });
              }}
            />
          </div>
          <BookingPromptCard slug={slug ?? ""} disabled={provider.bookingReady === false} />
        </div>
      </div>
    </PublicShell>
  );
}
