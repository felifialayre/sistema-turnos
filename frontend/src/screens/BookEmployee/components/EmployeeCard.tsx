import { type PublicEmployee } from "@/screens/PublicHome/publicMockData";

interface EmployeeCardProps {
  employee: PublicEmployee;
  selected: boolean;
  onSelect: () => void;
}

export default function EmployeeCard({ employee, selected, onSelect }: EmployeeCardProps) {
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
        className="pt-avatar flex-shrink-0"
        style={{
          width: 48,
          height: 48,
          fontSize: 16,
          background: employee.avatarBg ?? "var(--pt-teal-light)",
          color: employee.avatarColor ?? "var(--pt-teal-dark)",
        }}
      >
        {employee.initials}
      </div>
      <div style={{ minWidth: 0 }}>
        <div className="fw-semibold">{employee.name}</div>
        <div className="text-muted small">{employee.description}</div>
      </div>
    </div>
  );
}
