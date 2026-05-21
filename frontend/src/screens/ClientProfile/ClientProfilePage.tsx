import { Link } from "react-router-dom";
import PublicShell from "@/components/PublicLayout/PublicShell";
import ProfileSidebar from "./components/ProfileSidebar";
import PersonalInfoSection from "./components/PersonalInfoSection";
import ClientStatsSection from "./components/ClientStatsSection";

export default function ClientProfilePage() {
  const slug = (() => { try { const raw = localStorage.getItem("turnosapp_public_booking_provider"); return raw ? (JSON.parse(raw) as { slug?: string }).slug ?? "" : ""; } catch { return ""; } })();
  const backTo = slug ? `/p/${slug}` : "/";
  return (
    <PublicShell authenticated>
      <div className="pt-container">
        <div style={{ marginBottom: 8 }}><Link to={backTo} style={{ fontSize: 14, color: "var(--pt-gray-500)", textDecoration: "none" }}>← Atrás</Link></div>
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
