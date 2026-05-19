import PublicShell from "@/components/PublicLayout/PublicShell";

import BookingPromptCard from "./components/BookingPromptCard";
import ProviderHero from "./components/ProviderHero";
import ServiceCard from "./components/ServiceCard";
import { MOCK_SERVICES } from "./publicMockData";

export default function PublicHomePage() {
  return (
    <PublicShell>
      <ProviderHero />
      <div className="pt-container">
        <div style={{ display: "grid", gridTemplateColumns: "1fr 340px", gap: 32 }}>
          <div>
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 20 }}>
              <h2 style={{ fontSize: 20, fontWeight: 600 }}>Servicios disponibles</h2>
              <span className="pt-badge pt-badge-teal">{MOCK_SERVICES.length} servicios</span>
            </div>
            <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 12 }}>
              {MOCK_SERVICES.map((service) => (
                <ServiceCard key={service.id} service={service} />
              ))}
            </div>
          </div>
          <BookingPromptCard />
        </div>
      </div>
    </PublicShell>
  );
}
