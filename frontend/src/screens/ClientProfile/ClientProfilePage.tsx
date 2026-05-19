import PublicShell from "@/components/PublicLayout/PublicShell";

import ClientStatsSection from "./components/ClientStatsSection";
import PersonalInfoSection from "./components/PersonalInfoSection";
import ProfileSidebar from "./components/ProfileSidebar";

export default function ClientProfilePage() {
  return (
    <PublicShell authenticated userInitials="AG">
      <div className="pt-container">
        <h1 style={{ fontSize: 28, fontWeight: 700, color: "var(--pt-navy)", marginBottom: 28 }}>Mi cuenta</h1>
        <div style={{ display: "grid", gridTemplateColumns: "280px 1fr", gap: 32 }}>
          <ProfileSidebar initials="AG" fullName="Ana García" email="ana@email.com" />
          <div>
            <PersonalInfoSection />
            <ClientStatsSection />
          </div>
        </div>
      </div>
    </PublicShell>
  );
}
