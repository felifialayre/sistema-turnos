type SlotItem = string | { time: string; occupied: boolean };

interface TimeSlotsProps {
  slots: SlotItem[];
  selected?: string;
  onSelect: (s: string) => void;
}

export default function TimeSlots({ slots, selected, onSelect }: TimeSlotsProps) {
  return (
    <div className="pt-grid-timeslots">
      {slots.map((slot) => {
        const time = typeof slot === "string" ? slot : slot.time;
        const occupied = typeof slot === "string" ? false : slot.occupied;
        const isActive = selected === time;
        return (
          <button
            key={time}
            onClick={() => !occupied && onSelect(time)}
            className="pt-btn"
            disabled={occupied}
            style={{
              background: isActive ? "var(--pt-teal)" : occupied ? "var(--pt-gray-100)" : "white",
              color: isActive ? "white" : occupied ? "var(--pt-gray-400)" : "var(--pt-gray-800)",
              border: `1.5px solid ${isActive ? "var(--pt-teal)" : "var(--pt-gray-200)"}`,
              padding: "10px 6px",
              fontSize: 13,
              cursor: occupied ? "not-allowed" : "pointer",
            }}
          >
            {time}
          </button>
        );
      })}
    </div>
  );
}
