interface PublicEmployeeData {
  id: number | "any";
  name: string;
  role?: string;
}

interface EmployeeCardProps {
  employee: PublicEmployeeData;
  selected: boolean;
  onSelect: () => void;
}

function getInitials(name: string) {
  if (name === "Cualquier disponible") return "✨";
  
  const words = name.trim().split(/\s+/);
  if (words.length === 1) return words[0].substring(0, 2).toUpperCase();
  return (words[0][0] + words[words.length - 1][0]).toUpperCase();
}

export default function EmployeeCard({ employee, selected, onSelect }: EmployeeCardProps) {
  const initials = getInitials(employee.name);

  return (
    <div
      onClick={onSelect}
      className="d-flex align-items-center gap-3 p-3 rounded mb-2"
      style={{
        border: `1.5px solid ${selected ? "var(--pt-teal)" : "var(--pt-gray-200)"}`,
        background: selected ? "var(--pt-teal-light)" : "white",
        cursor: "pointer",
      }}
    >
      <div
        className="pt-avatar flex-shrink-0 d-flex align-items-center justify-content-center fw-bold"
        style={{
          width: 48,
          height: 48,
          fontSize: 16,
          background: "var(--pt-teal-light)",
          color: "var(--pt-teal-dark)",
          borderRadius: "50%"
        }}
      >
        {initials}
      </div>
      <div style={{ minWidth: 0 }}>
        <div className="fw-semibold">{employee.name}</div>
        <div className="text-muted small">{employee.role ?? "Especialista"}</div>
      </div>
    </div>
  );
}