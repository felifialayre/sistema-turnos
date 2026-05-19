import PublicShell from "@/components/PublicLayout/PublicShell";
import ProfileSidebar from "./components/ProfileSidebar";
import PersonalInfoSection from "./components/PersonalInfoSection";
import ClientStatsSection from "./components/ClientStatsSection";

export default function ClientProfilePage() {
  return (
    <PublicShell authenticated>
      <div className="pt-container">
        <h1 style={{ fontSize: 24, fontWeight: 700, marginBottom: 24, color: "var(--pt-navy)" }}>Mi perfil</h1>
        <div className="pt-grid-profile">
          <ProfileSidebar />
          <div style={{ display: "flex", flexDirection: "column", gap: 20 }}>
            <PersonalInfoSection />
            <ClientStatsSection />
          </div>
        </div>
      </div>
    </PublicShell>
  );
}
