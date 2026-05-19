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
      style={{
        display: "flex",
        alignItems: "center",
        gap: 16,
        padding: "18px 20px",
        border: `1.5px solid ${selected ? "var(--pt-teal)" : "var(--pt-gray-200)"}`,
        background: selected ? "var(--pt-teal-light)" : "white",
        borderRadius: "var(--pt-radius)",
        cursor: "pointer",
        marginBottom: 10,
      }}
    >
      <div
        className="pt-avatar"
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
      <div>
        <div style={{ fontWeight: 600, fontSize: 15 }}>{employee.name}</div>
        <div className="pt-text-muted" style={{ fontSize: 13 }}>{employee.description}</div>
      </div>
    </div>
  );
}
