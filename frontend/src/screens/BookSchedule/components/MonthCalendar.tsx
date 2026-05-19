interface MonthCalendarProps {
  monthLabel: string;
  daysInMonth?: number;
  selectedDay?: number;
  onSelect: (d: number) => void;
}

const WEEKDAYS = ["L", "M", "X", "J", "V", "S", "D"];

export default function MonthCalendar({ monthLabel, daysInMonth = 31, selectedDay, onSelect }: MonthCalendarProps) {
  return (
    <div className="pt-card">
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 16 }}>
        <button className="pt-btn pt-btn-ghost pt-btn-sm">‹</button>
        <div style={{ fontWeight: 600, color: "var(--pt-navy)" }}>{monthLabel}</div>
        <button className="pt-btn pt-btn-ghost pt-btn-sm">›</button>
      </div>
      <div className="pt-grid-calendar" style={{ marginBottom: 6, fontSize: 11, color: "var(--pt-gray-500)", fontWeight: 600 }}>
        {WEEKDAYS.map((d) => <div key={d}>{d}</div>)}
      </div>
      <div className="pt-grid-calendar">
        {Array.from({ length: daysInMonth }).map((_, i) => {
          const day = i + 1;
          const isActive = day === selectedDay;
          return (
            <button
              key={day}
              onClick={() => onSelect(day)}
              style={{
                padding: "10px 0",
                background: isActive ? "var(--pt-teal)" : "transparent",
                color: isActive ? "white" : "var(--pt-gray-800)",
                border: "none",
                borderRadius: 6,
                fontFamily: "inherit",
                fontSize: 13,
                cursor: "pointer",
                fontWeight: isActive ? 600 : 400,
              }}
            >
              {day}
            </button>
          );
        })}
      </div>
    </div>
  );
}
