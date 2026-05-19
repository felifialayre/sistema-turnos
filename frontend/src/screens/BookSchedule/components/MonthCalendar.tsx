interface MonthCalendarProps {
  selectedDay: number;
  onSelect: (day: number) => void;
  monthLabel: string;
  disabledDays?: number[];
}

const WEEK = ["L", "M", "M", "J", "V", "S", "D"];
const FIRST_OFFSET = 2;
const TOTAL_DAYS = 26;

export default function MonthCalendar({ selectedDay, onSelect, monthLabel, disabledDays = [1, 2, 3, 5, 12, 18, 19, 25, 26] }: MonthCalendarProps) {
  return (
    <div
      style={{
        background: "var(--pt-gray-50)",
        borderRadius: "var(--pt-radius)",
        padding: 20,
        marginBottom: 24,
        border: "1px solid var(--pt-gray-200)",
      }}
    >
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 16 }}>
        <button style={{ background: "none", border: "none", cursor: "pointer", fontSize: 20, color: "var(--pt-gray-500)", padding: "4px 8px" }}>‹</button>
        <div style={{ fontWeight: 600, fontSize: 16 }}>{monthLabel}</div>
        <button style={{ background: "none", border: "none", cursor: "pointer", fontSize: 20, color: "var(--pt-gray-500)", padding: "4px 8px" }}>›</button>
      </div>
      <div style={{ display: "grid", gridTemplateColumns: "repeat(7,1fr)", gap: 4, textAlign: "center" }}>
        {WEEK.map((w, i) => (
          <div key={i} style={{ fontSize: 11, color: "var(--pt-gray-400)", fontWeight: 600, padding: "6px 0" }}>{w}</div>
        ))}
        {Array.from({ length: FIRST_OFFSET }).map((_, i) => <div key={`o${i}`} />)}
        {Array.from({ length: TOTAL_DAYS }, (_, i) => i + 1).map((day) => {
          const isDisabled = disabledDays.includes(day);
          const isSelected = day === selectedDay;
          let bg = "transparent";
          let color = "inherit";
          let fontWeight: number | undefined;
          if (isSelected) { bg = "var(--pt-teal)"; color = "white"; fontWeight = 700; }
          else if (isDisabled) { color = "var(--pt-gray-300, #ced4da)"; }
          return (
            <div
              key={day}
              onClick={() => !isDisabled && onSelect(day)}
              style={{
                fontSize: 13,
                padding: "10px 4px",
                borderRadius: 8,
                cursor: isDisabled ? "default" : "pointer",
                background: bg,
                color,
                fontWeight,
              }}
            >
              {day}
            </div>
          );
        })}
      </div>
    </div>
  );
}
