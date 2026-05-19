import { useState } from "react";
import { Link } from "react-router-dom";

import PublicShell from "@/components/PublicLayout/PublicShell";
import { MOCK_APPOINTMENTS } from "@/screens/PublicHome/publicMockData";

import AppointmentCard from "./components/AppointmentCard";
import AppointmentsTabs, { type AppointmentsTab } from "./components/AppointmentsTabs";

export default function MyAppointmentsPage() {
  const [tab, setTab] = useState<AppointmentsTab>("upcoming");
  const upcoming = MOCK_APPOINTMENTS.filter((a) => !a.past);
  const list = tab === "upcoming" ? upcoming : MOCK_APPOINTMENTS.filter((a) => a.past);

  return (
    <PublicShell authenticated userInitials="AG">
      <div className="pt-container">
        <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 28 }}>
          <div>
            <h1 style={{ fontSize: 28, fontWeight: 700, color: "var(--pt-navy)" }}>Mis turnos</h1>
            <div className="pt-text-muted">Iramos Estética</div>
          </div>
          <Link to="/reservar" className="pt-btn pt-btn-primary pt-btn-lg">+ Reservar nuevo turno</Link>
        </div>
        <AppointmentsTabs active={tab} upcomingCount={upcoming.length} onChange={setTab} />
        {list.map((appt) => (
          <AppointmentCard key={appt.id} appointment={appt} />
        ))}
        {list.length === 0 && (
          <div className="pt-card pt-text-center" style={{ color: "var(--pt-gray-500)" }}>
            No tenés turnos en esta sección.
          </div>
        )}
      </div>
    </PublicShell>
  );
}
