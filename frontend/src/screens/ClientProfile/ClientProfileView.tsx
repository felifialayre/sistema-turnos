import { Link } from "react-router-dom";

import PublicShell from "@/components/PublicLayout/PublicShell";

import PersonalInfoSection from "./components/PersonalInfoSection";
import ProfileSidebar from "./components/ProfileSidebar";
import type { UseClientProfilePageReturn } from "./hooks/useClientProfilePage";

export default function ClientProfileView({ backTo }: UseClientProfilePageReturn) {
  return (
    <PublicShell authenticated>
      <div className="pt-container">
        <div style={{ marginBottom: 8 }}>
          <Link to={backTo} style={{ fontSize: 14, color: "var(--pt-gray-500)", textDecoration: "none" }}>← Atrás</Link>
        </div>
        <h1 style={{ fontSize: 24, fontWeight: 700, marginBottom: 24, color: "var(--pt-navy)" }}>Mi perfil</h1>
        <div className="pt-grid-profile">
          <ProfileSidebar />
          <div style={{ display: "flex", flexDirection: "column", gap: 20 }}>
            <PersonalInfoSection />
          </div>
        </div>
      </div>
    </PublicShell>
  );
}
