export type AppointmentsTab = "upcoming" | "history";

interface AppointmentsTabsProps {
  active: AppointmentsTab;
  upcomingCount: number;
  onChange: (t: AppointmentsTab) => void;
}

export default function AppointmentsTabs({ active, upcomingCount, onChange }: AppointmentsTabsProps) {
  const tab = (id: AppointmentsTab, label: string) => {
    const isActive = active === id;
    return (
      <button
        onClick={() => onChange(id)}
        style={{
          padding: "12px 24px",
          background: "none",
          border: "none",
          borderBottom: `2px solid ${isActive ? "var(--pt-teal)" : "transparent"}`,
          marginBottom: -2,
          fontFamily: "inherit",
          fontSize: 14,
          fontWeight: 500,
          color: isActive ? "var(--pt-teal)" : "var(--pt-gray-500)",
          cursor: "pointer",
        }}
      >
        {label}
      </button>
    );
  };

  return (
    <div style={{ display: "flex", borderBottom: "2px solid var(--pt-gray-200)", marginBottom: 24 }}>
      {tab("upcoming", `Próximos (${upcomingCount})`)}
      {tab("history", "Historial")}
    </div>
  );
}
