import { useState } from "react";
import { Link } from "react-router-dom";

import BookingSelectionSidebar from "@/components/PublicLayout/BookingSelectionSidebar";
import PublicShell from "@/components/PublicLayout/PublicShell";
import StepBar from "@/components/PublicLayout/StepBar";
import WizardHeader from "@/components/PublicLayout/WizardHeader";
import { readPublicBookingProvider } from "@/screens/PublicHome/publicBookingStorage";

import MonthCalendar from "./components/MonthCalendar";
import TimeSlots from "./components/TimeSlots";

const SLOTS = [
  "09:00", "09:30", "10:00", "10:30", "11:00",
  "11:30", "12:00", "14:00", "14:30", "15:00",
  "15:30", "16:00", "16:30", "17:00", "17:30",
].map((t) => ({ time: t, occupied: ["10:30", "11:30", "14:00", "17:00"].includes(t) }));

export default function BookSchedulePage() {
  const provider = readPublicBookingProvider();
  const [day, setDay] = useState(13);
  const [time, setTime] = useState("09:00");

  return (
    <PublicShell>
      <div className="pt-container">
        <WizardHeader backTo="/reservar/empleado" breadcrumb={`${provider?.name ?? "Prestador"} › Reservar`} title="Elegí fecha y horario" />
        <StepBar total={4} current={3} />
        <div className="pt-grid-wizard">
          <div>
            <p className="pt-text-muted" style={{ marginBottom: 20 }}>
              Paso 3 de 4 · {provider?.services[0]?.name ?? "Servicio"} · Cualquier empleado
            </p>
            <MonthCalendar selectedDay={day} onSelect={setDay} monthLabel="Mayo 2026" />
            <div style={{ fontSize: 14, fontWeight: 600, color: "var(--pt-navy)", marginBottom: 12, marginTop: 20 }}>
              Horarios disponibles — Martes {day} de mayo
            </div>
            <TimeSlots slots={SLOTS} selected={time} onSelect={setTime} />
            <div style={{ fontSize: 12, color: "var(--pt-gray-400)", marginTop: 10 }}>Los grisados ya están ocupados</div>
            <Link to="/reservar/datos" className="pt-btn pt-btn-primary pt-btn-lg" style={{ marginTop: 20, width: "100%" }}>
              Continuar →
            </Link>
          </div>
          <BookingSelectionSidebar
            selection={{
              serviceName: provider?.services[0]?.name ?? "Servicio",
              servicePrice: provider?.services[0] ? `$${provider.services[0].price}` : undefined,
              employeeName: "Cualquier disponible",
              dateLabel: `Mar ${day} mayo`,
              timeLabel: time,
            }}
          />
        </div>
      </div>
    </PublicShell>
  );
}
