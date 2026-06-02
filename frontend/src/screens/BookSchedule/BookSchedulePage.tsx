import { useState } from "react";
import { useNavigate } from "react-router-dom";

import BookingSelectionSidebar from "@/components/PublicLayout/BookingSelectionSidebar";
import PublicShell from "@/components/PublicLayout/PublicShell";
import StepBar from "@/components/PublicLayout/StepBar";
import WizardHeader from "@/components/PublicLayout/WizardHeader";
import { readPublicBookingDraft, readPublicBookingProvider, savePublicBookingDraft } from "@/screens/PublicHome/publicBookingStorage";
import { publicBookingApi } from "@/services/publicBookingApi";

import { usePublicAvailableSlots } from "./hooks/usePublicAvailableSlots";
import MonthCalendar from "./components/MonthCalendar";
import TimeSlots from "./components/TimeSlots";

function toLocalIso(date: Date): string {
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, "0");
  const d = String(date.getDate()).padStart(2, "0");
  return `${y}-${m}-${d}`;
}

export default function BookSchedulePage() {
  const navigate = useNavigate();
  const provider = readPublicBookingProvider();
  const draft = readPublicBookingDraft();

  const [holding, setHolding] = useState(false);
  const [holdError, setHoldError] = useState("");

  const today = new Date();
  today.setHours(0, 0, 0, 0);

  const initialDate = draft.date
    ? new Date(`${draft.date}T00:00:00`)
    : new Date(today.getFullYear(), today.getMonth(), today.getDate() + 1);

  const [selectedDate, setSelectedDate] = useState<Date>(initialDate);
  const [time, setTime] = useState(draft.time ?? "");
  const [year, setYear] = useState(initialDate.getFullYear());
  const [month, setMonth] = useState(initialDate.getMonth());

  const selectedDateIso = toLocalIso(selectedDate);
  const selectedDateLabel = new Intl.DateTimeFormat("es-AR", {
    weekday: "short", day: "numeric", month: "short",
  }).format(selectedDate);

  const monthLabel = new Intl.DateTimeFormat("es-AR", {
    month: "long", year: "numeric",
  }).format(new Date(year, month, 1));

  const daysInMonth = new Date(year, month + 1, 0).getDate();
  const firstDayOfMonth = new Date(year, month, 1).getDay();
  const offset = (firstDayOfMonth + 6) % 7;

  const goToPrevMonth = () => {
    if (month === 0) { setMonth(11); setYear(y => y - 1); }
    else setMonth(m => m - 1);
  };
  const goToNextMonth = () => {
    if (month === 11) { setMonth(0); setYear(y => y + 1); }
    else setMonth(m => m + 1);
  };

  const isDateDisabled = (day: number): boolean => {
    const d = new Date(year, month, day);
    return d < today;
  };

  const { slots, activeDays, loading, error } = usePublicAvailableSlots({
    slug: provider?.slug ?? "",
    serviceId: draft.serviceId,
    date: selectedDateIso,
    employeeId: draft.employeeId,
    holdToken: draft.holdToken,
  });

  const isDateActive = (day: number): boolean => {
    if (isDateDisabled(day)) return false;
    const d = new Date(year, month, day);
    return activeDays.includes(d.getDay()); // getDay() returns 0=dom...6=sab
  };

  const handleDaySelect = (day: number) => {
    if (isDateDisabled(day) || !isDateActive(day)) return;
    const d = new Date(year, month, day);
    setSelectedDate(d);
    setTime("");
  };

  const slotsForDisplay = slots.map((t) => ({ time: t, occupied: false }));
  const serviceName = draft.serviceName ?? provider?.services[0]?.name ?? "Servicio";
  const servicePrice = draft.servicePrice ?? (provider?.services[0] ? `$${provider.services[0].price}` : undefined);
  const employeeName = draft.employeeName ?? "Cualquier disponible";

  const onContinue = async () => {
    if (!time || !provider?.slug || !draft.serviceId || holding) return;

    setHolding(true);
    setHoldError("");
    try {
      if (draft.holdToken) {
        await publicBookingApi.releaseHold(provider.slug, draft.holdToken).catch(() => {});
      }

      const hold = await publicBookingApi.createHold(provider.slug, {
        catalogServiceId: draft.serviceId,
        employeeId: draft.employeeId ?? null,
        date: selectedDateIso,
        startTime: time,
      });

      const holdExpiresAt = new Date(Date.now() + hold.expiresInSeconds * 1000).toISOString();
      savePublicBookingDraft({
        date: selectedDateIso,
        dateLabel: selectedDateLabel,
        time,
        employeeId: hold.employeeId ?? draft.employeeId ?? null,
        holdToken: hold.token,
        holdExpiresAt,
      });
      navigate("/reservar/datos");
    } catch (err) {
      setTime("");
      setHoldError(err instanceof Error ? err.message : "Ese horario ya no está disponible. Elegí otro.");
    } finally {
      setHolding(false);
    }
  };

  return (
    <PublicShell>
      <div className="pt-container">
        <WizardHeader
          backTo="/reservar/empleado"
          breadcrumb={`${provider?.name ?? "Prestador"} › Reservar`}
          title="Elegí fecha y horario"
        />
        <StepBar total={4} current={3} />
        <div className="pt-grid-wizard">
          <div>
            <p className="pt-text-muted" style={{ marginBottom: 20 }}>
              Paso 3 de 4 · {serviceName} · {employeeName}
            </p>

            <MonthCalendar
              year={year}
              month={month}
              monthLabel={monthLabel}
              daysInMonth={daysInMonth}
              offset={offset}
              selectedDate={selectedDate}
              isDateDisabled={isDateDisabled}
              isDateActive={isDateActive}
              onSelect={handleDaySelect}
              onPrevMonth={goToPrevMonth}
              onNextMonth={goToNextMonth}
            />

            <div style={{ fontSize: 14, fontWeight: 600, color: "var(--pt-navy)", marginBottom: 12, marginTop: 20 }}>
              Horarios disponibles — {selectedDateLabel}
            </div>

            {loading && <p className="pt-text-muted" style={{ fontSize: 13 }}>Cargando horarios...</p>}
            {error && <p style={{ fontSize: 13, color: "#dc3545" }}>{error}</p>}
            {!loading && !error && slotsForDisplay.length === 0 && (
              <p className="pt-text-muted" style={{ fontSize: 13 }}>No hay horarios disponibles para este día.</p>
            )}
            {!loading && slotsForDisplay.length > 0 && (
              <TimeSlots slots={slotsForDisplay} selected={time} onSelect={setTime} />
            )}

            {holdError && (
              <div className="alert alert-danger py-2" role="alert" style={{ fontSize: 13, marginTop: 16 }}>
                {holdError}
              </div>
            )}

            <button
              type="button"
              onClick={onContinue}
              disabled={!time || holding}
              className="pt-btn pt-btn-primary pt-btn-lg"
              style={{ marginTop: 20, width: "100%", opacity: time && !holding ? 1 : 0.5 }}
            >
              {holding ? "Reservando horario..." : "Continuar →"}
            </button>
          </div>

          <BookingSelectionSidebar
            selection={{ serviceName, servicePrice, employeeName, dateLabel: selectedDateLabel, timeLabel: time }}
          />
        </div>
      </div>
    </PublicShell>
  );
}
