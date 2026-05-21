const WEEKDAYS = ["L", "M", "X", "J", "V", "S", "D"];

interface MonthCalendarProps {
  year: number;
  month: number;
  monthLabel: string;
  daysInMonth: number;
  offset: number;
  selectedDate: Date;
  isDateDisabled: (day: number) => boolean;
  isDateActive: (day: number) => boolean;
  onSelect: (day: number) => void;
  onPrevMonth: () => void;
  onNextMonth: () => void;
}

export default function MonthCalendar({
  year, month, monthLabel, daysInMonth, offset,
  selectedDate, isDateDisabled, isDateActive,
  onSelect, onPrevMonth, onNextMonth,
}: MonthCalendarProps) {
  return (
    <div className="pt-card">
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 16 }}>
        <button className="pt-btn pt-btn-ghost pt-btn-sm" onClick={onPrevMonth}>‹</button>
        <div style={{ fontWeight: 600, color: "var(--pt-navy)" }}>{monthLabel}</div>
        <button className="pt-btn pt-btn-ghost pt-btn-sm" onClick={onNextMonth}>›</button>
      </div>
      <div className="pt-grid-calendar" style={{ marginBottom: 6, fontSize: 11, color: "var(--pt-gray-500)", fontWeight: 600 }}>
        {WEEKDAYS.map((d) => <div key={d} style={{ textAlign: "center" }}>{d}</div>)}
      </div>
      <div className="pt-grid-calendar">
        {Array.from({ length: offset }).map((_, i) => <div key={`empty-${i}`} />)}
        {Array.from({ length: daysInMonth }).map((_, i) => {
          const day = i + 1;
          const disabled = isDateDisabled(day);
          const active = !disabled && isDateActive(day);
          const isSelected =
            selectedDate.getFullYear() === year &&
            selectedDate.getMonth() === month &&
            selectedDate.getDate() === day;

          let bg = "transparent";
          let color = "var(--pt-gray-800)";
          let border = "none";
          let cursor = "not-allowed";

          if (isSelected) {
            bg = "var(--pt-teal)";
            color = "white";
            cursor = "pointer";
          } else if (!disabled && active) {
            bg = "var(--pt-teal-light)";
            color = "var(--pt-teal-dark)";
            border = "1px solid var(--pt-teal)";
            cursor = "pointer";
          } else if (!disabled && !active) {
            bg = "var(--pt-gray-100, #f3f4f6)";
            color = "var(--pt-gray-300)";
            border = "1px solid var(--pt-gray-200, #e5e7eb)";
            cursor = "default";
          } else {
            color = "var(--pt-gray-300)";
            cursor = "default";
          }

          return (
            <button
              key={day}
              onClick={() => !disabled && active && onSelect(day)}
              disabled={disabled || !active}
              style={{
                padding: "8px 0",
                background: bg,
                color,
                border,
                borderRadius: 6,
                fontFamily: "inherit",
                fontSize: 13,
                cursor,
                fontWeight: isSelected ? 600 : 400,
                textAlign: "center",
              }}
            >
              {day}
            </button>
          );
        })}
      </div>

      <div style={{ display: "flex", gap: 16, marginTop: 12, fontSize: 11, color: "var(--pt-gray-500)" }}>
        <div style={{ display: "flex", alignItems: "center", gap: 4 }}>
          <div style={{ width: 12, height: 12, borderRadius: 3, background: "var(--pt-teal-light)", border: "1px solid var(--pt-teal)" }} />
          Disponible
        </div>
        <div style={{ display: "flex", alignItems: "center", gap: 4 }}>
          <div style={{ width: 12, height: 12, borderRadius: 3, background: "var(--pt-gray-100, #f3f4f6)", border: "1px solid var(--pt-gray-200, #e5e7eb)" }} />
          Sin turnos disponibles
        </div>
      </div>
    </div>
  );
}