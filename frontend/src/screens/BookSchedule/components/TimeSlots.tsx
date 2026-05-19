interface TimeSlotsProps {
  slots: { time: string; occupied?: boolean }[];
  selected: string;
  onSelect: (time: string) => void;
}

export default function TimeSlots({ slots, selected, onSelect }: TimeSlotsProps) {
  return (
    <div style={{ display: "grid", gridTemplateColumns: "repeat(5,1fr)", gap: 8 }}>
      {slots.map((s) => {
        const isSelected = s.time === selected;
        const style: React.CSSProperties = {
          padding: "11px 0",
          border: "1.5px solid var(--pt-gray-200)",
          borderRadius: 8,
          background: "white",
          fontFamily: "inherit",
          fontSize: 13,
          cursor: s.occupied ? "not-allowed" : "pointer",
        };
        if (s.occupied) {
          style.background = "var(--pt-gray-100)";
          style.color = "var(--pt-gray-400)";
          style.borderColor = "var(--pt-gray-100)";
        } else if (isSelected) {
          style.borderColor = "var(--pt-teal)";
          style.background = "var(--pt-teal)";
          style.color = "white";
          style.fontWeight = 700;
        }
        return (
          <button key={s.time} disabled={s.occupied} onClick={() => onSelect(s.time)} style={style}>
            {s.time}
          </button>
        );
      })}
    </div>
  );
}
