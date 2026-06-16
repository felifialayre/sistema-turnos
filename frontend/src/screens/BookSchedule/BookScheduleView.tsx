import BookingSelectionSidebar from "@/components/PublicLayout/BookingSelectionSidebar";
import PublicShell from "@/components/PublicLayout/PublicShell";
import StepBar from "@/components/PublicLayout/StepBar";
import WizardHeader from "@/components/PublicLayout/WizardHeader";

import MonthCalendar from "./components/MonthCalendar";
import TimeSlots from "./components/TimeSlots";
import type { UseBookSchedulePageReturn } from "./hooks/useBookSchedulePage";

export default function BookScheduleView({
  provider,
  year,
  month,
  selectedDate,
  selectedDateLabel,
  monthLabel,
  daysInMonth,
  offset,
  time,
  setTime,
  holding,
  holdError,
  loading,
  error,
  slotsForDisplay,
  serviceName,
  servicePrice,
  employeeName,
  isDateDisabled,
  isDateActive,
  handleDaySelect,
  goToPrevMonth,
  goToNextMonth,
  onContinue,
}: UseBookSchedulePageReturn) {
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
              onClick={() => void onContinue()}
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
