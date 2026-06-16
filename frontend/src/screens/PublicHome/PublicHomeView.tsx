import Pagination from "@/components/Pagination/Pagination";
import PublicShell from "@/components/PublicLayout/PublicShell";

import BookingPromptCard from "./components/BookingPromptCard";
import ProviderHero from "./components/ProviderHero";
import ServiceCard from "./components/ServiceCard";
import { PAGE_SIZE, type UsePublicHomePageReturn } from "./hooks/usePublicHomePage";

export default function PublicHomeView({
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
}: UsePublicHomePageReturn) {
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
              onPageChange={handlePageChange}
            />
          </div>
          <BookingPromptCard slug={slug ?? ""} disabled={provider.bookingReady === false} />
        </div>
      </div>
    </PublicShell>
  );
}
