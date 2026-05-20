import { useState } from "react";
import { Link } from "react-router-dom";

import BookingSelectionSidebar from "@/components/PublicLayout/BookingSelectionSidebar";
import PublicShell from "@/components/PublicLayout/PublicShell";
import StepBar from "@/components/PublicLayout/StepBar";
import WizardHeader from "@/components/PublicLayout/WizardHeader";
import { readPublicBookingDraft, readPublicBookingProvider, savePublicBookingDraft } from "@/screens/PublicHome/publicBookingStorage";

import MonthCalendar from "./components/MonthCalendar";
import TimeSlots from "./components/TimeSlots";

const SLOTS = [
  "09:00", "09:30", "10:00", "10:30", "11:00",
  "11:30", "12:00", "14:00", "14:30", "15:00",
  "15:30", "16:00", "16:30", "17:00", "17:30",
].map((t) => ({ time: t, occupied: ["10:30", "11:30", "14:00", "17:00"].includes(t) }));

export default function BookSchedulePage() {
  const provider = readPublicBookingProvider();
  const draft = readPublicBookingDraft();
  const today = new Date();
  const selectedBaseDate = draft.date ? new Date(`${draft.date}T00:00:00`) : new Date(today.getFullYear(), today.getMonth(), today.getDate() + 1);
  const [day, setDay] = useState(selectedBaseDate.getDate());
  const [time, setTime] = useState(draft.time ?? "09:00");
  const currentYear = today.getFullYear();
  const currentMonth = today.getMonth();
  const monthLabel = new Intl.DateTimeFormat("es-AR", { month: "long", year: "numeric" }).format(new Date(currentYear, currentMonth, 1));
  const daysInMonth = new Date(currentYear, currentMonth + 1, 0).getDate();
  const selectedDate = new Date(currentYear, currentMonth, day);
  const selectedDateIso = selectedDate.toISOString().slice(0, 10);
  const selectedDateLabel = new Intl.DateTimeFormat("es-AR", { weekday: "short", day: "numeric", month: "short" }).format(selectedDate);
  const serviceName = draft.serviceName ?? provider?.services[0]?.name ?? "Servicio";
  const servicePrice = draft.servicePrice ?? (provider?.services[0] ? `$${provider.services[0].price}` : undefined);
  const employeeName = draft.employeeName ?? "Cualquier disponible";
  const onContinue = () => {
    savePublicBookingDraft({
      date: selectedDateIso,
      dateLabel: selectedDateLabel,
      time,
    });
  };

  return (
    <PublicShell>
      <div className="pt-container">
        <WizardHeader backTo="/reservar/empleado" breadcrumb={`${provider?.name ?? "Prestador"} › Reservar`} title="Elegí fecha y horario" />
        <StepBar total={4} current={3} />
        <div className="pt-grid-wizard">
          <div>
            <p className="pt-text-muted" style={{ marginBottom: 20 }}>
              Paso 3 de 4 · {serviceName} · {employeeName}
            </p>
            <MonthCalendar selectedDay={day} onSelect={setDay} monthLabel={monthLabel} daysInMonth={daysInMonth} />
            <div style={{ fontSize: 14, fontWeight: 600, color: "var(--pt-navy)", marginBottom: 12, marginTop: 20 }}>
              Horarios disponibles — {selectedDateLabel}
            </div>
            <TimeSlots slots={SLOTS} selected={time} onSelect={setTime} />
            <div style={{ fontSize: 12, color: "var(--pt-gray-400)", marginTop: 10 }}>Los grisados ya están ocupados</div>
            <Link to="/reservar/datos" onClick={onContinue} className="pt-btn pt-btn-primary pt-btn-lg" style={{ marginTop: 20, width: "100%" }}>
              Continuar →
            </Link>
          </div>
          <BookingSelectionSidebar
            selection={{
              serviceName,
              servicePrice,
              employeeName,
              dateLabel: selectedDateLabel,
              timeLabel: time,
            }}
          />
        </div>
      </div>
    </PublicShell>
  );
}
