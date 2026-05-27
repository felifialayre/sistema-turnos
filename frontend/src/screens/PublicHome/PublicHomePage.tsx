import { useEffect, useMemo, useState } from "react";
import { savePublicBookingDraft } from "./publicBookingStorage";
import { useNavigate, useParams } from "react-router-dom";

import PublicShell from "@/components/PublicLayout/PublicShell";
import { api, ApiError } from "@/services/apiClient";

import BookingPromptCard from "./components/BookingPromptCard";
import ProviderHero from "./components/ProviderHero";
import ServiceCard from "./components/ServiceCard";
import { savePublicBookingProvider } from "./publicBookingStorage";
import { type PublicService } from "./publicMockData";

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
  services: ProviderServiceDTO[];
  horarioApertura?: string | null;
  horarioCierre?: string | null;
  diasAtencion?: number[] | null;
  horariosPorDia?: Record<number, { apertura: string; cierre: string }> | null;
};

export default function PublicHomePage() {
  const { slug } = useParams();
  const navigate = useNavigate();
  const [provider, setProvider] = useState<PublicProvider | null>(null);
  const [loading, setLoading] = useState(true);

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
      try {
        const data = await api.get<PublicProvider>(`/public/providers/${slug}`, { auth: false });
        if (!cancelled) {
          setProvider(data);
          savePublicBookingProvider({
            slug,
            name: data.name,
            rubro: data.rubro,
            publicBookingUrl: data.publicBookingUrl,
            activeServicesCount: data.activeServicesCount,
            services: data.services,
          });
        }
      } catch (error) {
        if (!cancelled && error instanceof ApiError && error.status === 404) {
          navigate("/prestador/no-encontrado", { replace: true });
        } else if (!cancelled) {
          setProvider(null);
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

  const services = useMemo<PublicService[]>(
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

  if (loading) {
    return (
      <PublicShell>
        <div className="pt-container" style={{ padding: "64px 0", textAlign: "center", color: "var(--pt-gray-500)" }}>
          Cargando prestador...
        </div>
      </PublicShell>
    );
  }

  if (!provider) return null;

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
        <div className="pt-grid-wizard-narrow">
          <div>
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 20, flexWrap: "wrap", gap: 8 }}>
              <h2 style={{ fontSize: 20, fontWeight: 600 }}>Servicios disponibles</h2>
              <span className="pt-badge pt-badge-teal">{services.length} servicios</span>
            </div>
            <div className="pt-grid-2">
              {services.map((service) => (
                <ServiceCard key={service.id} service={service} />
              ))}
            </div>
          </div>
          <BookingPromptCard slug={slug ?? ""} />
        </div>
      </div>
    </PublicShell>
  );
}
